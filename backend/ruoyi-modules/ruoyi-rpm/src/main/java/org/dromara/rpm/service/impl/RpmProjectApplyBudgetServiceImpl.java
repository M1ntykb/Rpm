package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.bo.RpmProjectApplyBudgetLineSaveBo;
import org.dromara.rpm.domain.bo.RpmProjectApplyBudgetSaveBo;
import org.dromara.rpm.domain.vo.RpmApplyBudgetExportVo;
import org.dromara.rpm.domain.vo.RpmProjectApplyBudgetLineVo;
import org.dromara.rpm.domain.vo.RpmProjectApplyBudgetVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectApplyBudgetService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApplyBudgetSubjectRules;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmBudgetErrorMessages;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpServletResponse;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 申报阶段经费预算：写入 rpm_project_budget（名称固定）+ rpm_project_budget_item，立项后在研后与普通「项目预算」模块数据贯通
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectApplyBudgetServiceImpl implements IRpmProjectApplyBudgetService {

    private static final BigDecimal YUAN_PER_WAN = new BigDecimal("10000");

    /** 历史占位文案：加载时若金额为 0 且名称仍含此片段则不展示 */
    private static final String LEGACY_OTHER_PLACEHOLDER_MARKER = "可修改费用项目名称";

    /** 与申报 PDF「经费预算表」对应的一套固定科目；持久化时按此表维护一行主表+N 行明细 */
    public static final String APPLY_BUDGET_NAME = "申报阶段经费预算";

    private final IRpmProjectService projectService;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmProjectBudgetItemMapper itemMapper;

    @Override
    public RpmProjectApplyBudgetVo getApplyBudget(Long projectId) {
        projectService.queryById(projectId);
        projectService.ensureApplyBudgetReadable(projectId);

        RpmProjectApplyBudgetVo vo = new RpmProjectApplyBudgetVo();
        vo.setProjectId(projectId);
        RpmProject project = projectMapper.selectById(projectId);
        boolean editable = project != null
            && !"2".equals(project.getApplyStatus())
            && ("PREPARING".equals(project.getProjectStatus()) || "APPROVING".equals(project.getProjectStatus()));
        vo.setEditable(editable);

        RpmProjectBudget budget = budgetMapper.selectOne(Wrappers.<RpmProjectBudget>lambdaQuery()
            .eq(RpmProjectBudget::getProjectId, projectId)
            .eq(RpmProjectBudget::getBudgetName, APPLY_BUDGET_NAME)
            .orderByDesc(RpmProjectBudget::getVersionNo)
            .orderByDesc(RpmProjectBudget::getBudgetId)
            .last("limit 1"));

        if (budget == null) {
            List<RpmProjectApplyBudgetLineVo> tmpl = defaultTemplateLines();
            vo.setItems(tmpl);
            vo.setTotalAmount(sumExpenseLines(tmpl));
            return vo;
        }

        vo.setBudgetId(budget.getBudgetId());
        vo.setBudgetName(budget.getBudgetName());
        vo.setVersionNo(budget.getVersionNo());
        vo.setBudgetStatus(budget.getBudgetStatus());
        vo.setTotalAmount(budget.getTotalAmount());

        List<RpmProjectBudgetItem> dbItems = itemMapper.selectList(
            Wrappers.<RpmProjectBudgetItem>lambdaQuery()
                .eq(RpmProjectBudgetItem::getBudgetId, budget.getBudgetId())
                .orderByAsc(RpmProjectBudgetItem::getSortOrder)
                .orderByDesc(RpmProjectBudgetItem::getItemId));
        List<RpmProjectApplyBudgetLineVo> dbLines = new ArrayList<>(dbItems.size());
        for (RpmProjectBudgetItem it : dbItems) {
            RpmProjectApplyBudgetLineVo line = new RpmProjectApplyBudgetLineVo();
            line.setItemId(it.getItemId());
            line.setSubjectCode(it.getSubjectCode());
            line.setSubjectName(it.getSubjectName());
            line.setAmount(it.getAmount() == null ? BigDecimal.ZERO : it.getAmount());
            line.setSortOrder(it.getSortOrder());
            line.setRemark(it.getRemark());
            dbLines.add(line);
        }
        List<RpmProjectApplyBudgetLineVo> lines = mergeApplyLinesWithTemplate(dbLines);
        recomputeParentAmountsForVos(lines);
        vo.setItems(lines);
        vo.setTotalAmount(sumExpenseLines(lines));
        return vo;
    }

    @Override
    public void exportApplyBudget(Long projectId, HttpServletResponse response) {
        RpmProjectVo project = projectService.queryById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProjectApplyBudgetVo budget = getApplyBudget(projectId);
        List<RpmApplyBudgetExportVo> rows = new ArrayList<>();
        int seq = 1;
        for (RpmProjectApplyBudgetLineVo line : budget.getItems()) {
            RpmApplyBudgetExportVo e = new RpmApplyBudgetExportVo();
            e.setProjectNo(project.getProjectNo());
            e.setProjectName(project.getProjectName());
            e.setRowNo(seq++);
            e.setSubjectCode(line.getSubjectCode());
            e.setSubjectName(line.getSubjectName());
            BigDecimal yuan = line.getAmount() == null ? BigDecimal.ZERO : line.getAmount();
            e.setAmountYuan(yuan);
            e.setAmountWan(yuan.divide(YUAN_PER_WAN, 4, RoundingMode.HALF_UP));
            e.setRemark(line.getRemark());
            rows.add(e);
        }
        String sheet = "申报经费预算表";
        ExcelUtil.exportExcel(rows, sheet, RpmApplyBudgetExportVo.class, response);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean saveApplyBudget(RpmProjectApplyBudgetSaveBo bo) {
        projectService.queryById(bo.getProjectId());
        projectService.ensureApplyBudgetWritable(bo.getProjectId());
        RpmProject lockedProject = projectMapper.selectByIdForUpdate(bo.getProjectId());
        if (lockedProject == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }

        validateApplyBudgetItems(bo.getItems());
        recomputeParentAmountsForSaveBos(bo.getItems());

        BigDecimal sumExpense = BigDecimal.ZERO;
        BigDecimal sumIncomeGrant = BigDecimal.ZERO;
        int order = 0;
        for (RpmProjectApplyBudgetLineSaveBo line : bo.getItems()) {
            BigDecimal amt = line.getAmount() == null ? BigDecimal.ZERO : line.getAmount();
            if (amt.compareTo(BigDecimal.ZERO) < 0) {
                throw RpmBudgetErrorMessages.itemNegativeAmount(line.getSubjectName());
            }
            if (RpmApplyBudgetSubjectRules.countsTowardExpenseTotal(line.getSubjectCode())) {
                sumExpense = sumExpense.add(amt);
            } else if (!RpmApplyBudgetSubjectRules.isExpenseLineCode(line.getSubjectCode())) {
                // I 开头：专项拨款（市场资金/院专项）；封面「申请经费」= 项目总经费(支出合计) + 专项拨款合计
                sumIncomeGrant = sumIncomeGrant.add(amt);
            }
            if (line.getSortOrder() == null) {
                line.setSortOrder(order++);
            }
        }

        RpmProjectBudget budget = budgetMapper.selectOne(Wrappers.<RpmProjectBudget>lambdaQuery()
            .eq(RpmProjectBudget::getProjectId, bo.getProjectId())
            .eq(RpmProjectBudget::getBudgetName, APPLY_BUDGET_NAME)
            .orderByDesc(RpmProjectBudget::getVersionNo)
            .orderByDesc(RpmProjectBudget::getBudgetId)
            .last("limit 1"));

        if (budget == null) {
            budget = new RpmProjectBudget();
            budget.setProjectId(bo.getProjectId());
            budget.setVersionNo(1);
            budget.setBudgetName(APPLY_BUDGET_NAME);
            budget.setTotalAmount(sumExpense);
            budget.setBudgetStatus("0");
            RpmProjectDataScopeSync.fromProject(lockedProject, budget);
            budgetMapper.insert(budget);
        } else {
            if ("2".equals(budget.getBudgetStatus())) {
                throw RpmBudgetErrorMessages.applyBudgetLocked();
            }
            itemMapper.delete(Wrappers.<RpmProjectBudgetItem>lambdaQuery().eq(RpmProjectBudgetItem::getBudgetId, budget.getBudgetId()));
            budget.setTotalAmount(sumExpense);
            RpmProjectDataScopeSync.fromProject(lockedProject, budget);
            budgetMapper.updateById(budget);
        }

        Long budgetId = budget.getBudgetId();
        for (RpmProjectApplyBudgetLineSaveBo line : bo.getItems()) {
            RpmProjectBudgetItem entity = new RpmProjectBudgetItem();
            entity.setBudgetId(budgetId);
            RpmProjectDataScopeSync.fromProject(lockedProject, entity);
            entity.setSubjectCode(line.getSubjectCode());
            entity.setSubjectName(line.getSubjectName());
            entity.setAmount(line.getAmount() == null ? BigDecimal.ZERO : line.getAmount());
            entity.setSortOrder(line.getSortOrder());
            entity.setRemark(line.getRemark());
            itemMapper.insert(entity);
        }

        projectMapper.update(null, Wrappers.<RpmProject>lambdaUpdate()
            .set(RpmProject::getTotalBudgetAmount, sumExpense)
            .set(RpmProject::getAppliedBudgetAmount, sumExpense.add(sumIncomeGrant))
            .eq(RpmProject::getProjectId, bo.getProjectId()));
        return true;
    }

    private static void validateApplyBudgetItems(List<RpmProjectApplyBudgetLineSaveBo> items) {
        if (items == null || items.isEmpty()) {
            throw RpmBudgetErrorMessages.applyBudgetItemsEmpty();
        }
        Map<String, Integer> codeCount = new LinkedHashMap<>();
        for (RpmProjectApplyBudgetLineSaveBo item : items) {
            String code = item.getSubjectCode();
            if (!RpmApplyBudgetSubjectRules.isKnownSubjectCode(code)) {
                throw RpmBudgetErrorMessages.itemIllegalSubjectCode(code);
            }
            codeCount.merge(code, 1, Integer::sum);
        }
        List<String> duplicated = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : codeCount.entrySet()) {
            if (entry.getValue() > 1) {
                duplicated.add(entry.getKey());
            }
        }
        if (!duplicated.isEmpty()) {
            throw RpmBudgetErrorMessages.applyBudgetDuplicateSubject(String.join(",", duplicated));
        }
        // 固定科目必须恰好出现一次；OTHER 族 0～N 条（重复已在上方拦截）
        for (String code : RpmApplyBudgetSubjectRules.FIXED_TEMPLATE_SUBJECT_CODES) {
            if (!codeCount.containsKey(code)) {
                throw RpmBudgetErrorMessages.applyBudgetTemplateMissing(code);
            }
        }
    }

    private static void recomputeParentAmountsForSaveBos(List<RpmProjectApplyBudgetLineSaveBo> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        List<RpmProjectBudgetItem> entities = new ArrayList<>(items.size());
        for (RpmProjectApplyBudgetLineSaveBo line : items) {
            RpmProjectBudgetItem entity = new RpmProjectBudgetItem();
            entity.setSubjectCode(line.getSubjectCode());
            entity.setAmount(line.getAmount());
            entities.add(entity);
        }
        RpmApplyBudgetSubjectRules.recomputeParentAmountsYuan(entities);
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setAmount(entities.get(i).getAmount());
        }
    }

    private static void recomputeParentAmountsForVos(List<RpmProjectApplyBudgetLineVo> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        List<RpmProjectBudgetItem> entities = new ArrayList<>(lines.size());
        for (RpmProjectApplyBudgetLineVo line : lines) {
            RpmProjectBudgetItem entity = new RpmProjectBudgetItem();
            entity.setSubjectCode(line.getSubjectCode());
            entity.setAmount(line.getAmount());
            entities.add(entity);
        }
        RpmApplyBudgetSubjectRules.recomputeParentAmountsYuan(entities);
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).setAmount(entities.get(i).getAmount());
        }
    }

    /**
     * 与当前默认模板对齐行集：先铺固定科目并回填 DB；再追加应保留的 OTHER 族动态行。
     */
    private static List<RpmProjectApplyBudgetLineVo> mergeApplyLinesWithTemplate(List<RpmProjectApplyBudgetLineVo> dbLines) {
        Map<String, RpmProjectApplyBudgetLineVo> by = new LinkedHashMap<>();
        for (RpmProjectApplyBudgetLineVo x : dbLines) {
            if (x.getSubjectCode() != null && !by.containsKey(x.getSubjectCode())) {
                by.put(x.getSubjectCode(), x);
            }
        }
        List<RpmProjectApplyBudgetLineVo> out = new ArrayList<>();
        for (RpmProjectApplyBudgetLineVo tmpl : defaultTemplateLines()) {
            RpmProjectApplyBudgetLineVo cur = by.get(tmpl.getSubjectCode());
            if (cur != null) {
                // 固定科目展示名以模板为准（总计 / 去序号），金额与备注保留库中值
                cur.setSubjectName(tmpl.getSubjectName());
                if (cur.getSortOrder() == null) {
                    cur.setSortOrder(tmpl.getSortOrder());
                }
                out.add(cur);
            } else {
                RpmProjectApplyBudgetLineVo row = new RpmProjectApplyBudgetLineVo();
                row.setSubjectCode(tmpl.getSubjectCode());
                row.setSubjectName(tmpl.getSubjectName());
                row.setAmount(BigDecimal.ZERO);
                row.setSortOrder(tmpl.getSortOrder());
                row.setRemark(null);
                out.add(row);
            }
        }
        List<RpmProjectApplyBudgetLineVo> otherRows = new ArrayList<>();
        for (RpmProjectApplyBudgetLineVo db : dbLines) {
            String code = db.getSubjectCode();
            if (!RpmApplyBudgetSubjectRules.isOtherFamilyCode(code)) {
                continue;
            }
            if (!shouldKeepOtherFamilyRow(db)) {
                continue;
            }
            otherRows.add(db);
        }
        otherRows.sort(Comparator
            .comparing((RpmProjectApplyBudgetLineVo r) -> r.getSortOrder() == null ? Integer.MAX_VALUE : r.getSortOrder())
            .thenComparing(r -> r.getItemId() == null ? Long.MAX_VALUE : r.getItemId(), Comparator.reverseOrder()));
        out.addAll(otherRows);
        return out;
    }

    /**
     * OTHER 族应保留：金额 > 0，或名称非空且不含旧占位「可修改费用项目名称」。
     */
    private static boolean shouldKeepOtherFamilyRow(RpmProjectApplyBudgetLineVo row) {
        BigDecimal amount = row.getAmount() == null ? BigDecimal.ZERO : row.getAmount();
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
            return true;
        }
        String name = row.getSubjectName();
        if (name == null || name.isBlank()) {
            return false;
        }
        return !name.contains(LEGACY_OTHER_PLACEHOLDER_MARKER);
    }

    private static List<RpmProjectApplyBudgetLineVo> defaultTemplateLines() {
        List<RpmProjectApplyBudgetLineVo> list = new ArrayList<>();
        for (RpmApplyBudgetSubjectRules.TemplateRow row : RpmApplyBudgetSubjectRules.defaultTemplateRows()) {
            RpmProjectApplyBudgetLineVo vo = new RpmProjectApplyBudgetLineVo();
            vo.setSubjectCode(row.code());
            vo.setSubjectName(row.name());
            vo.setAmount(BigDecimal.ZERO);
            vo.setSortOrder(row.sort());
            list.add(vo);
        }
        return list;
    }

    private static BigDecimal sumExpenseLines(List<RpmProjectApplyBudgetLineVo> lines) {
        BigDecimal s = BigDecimal.ZERO;
        for (RpmProjectApplyBudgetLineVo line : lines) {
            if (!RpmApplyBudgetSubjectRules.countsTowardExpenseTotal(line.getSubjectCode())) {
                continue;
            }
            if (line.getAmount() != null) {
                s = s.add(line.getAmount());
            }
        }
        return s;
    }
}
