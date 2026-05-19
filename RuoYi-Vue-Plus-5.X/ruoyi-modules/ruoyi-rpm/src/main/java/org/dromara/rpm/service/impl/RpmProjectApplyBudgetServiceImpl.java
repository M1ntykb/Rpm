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
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 申报阶段经费预算：写入 rpm_project_budget（名称固定）+ rpm_project_budget_item，立项后在研后与普通「项目预算」模块数据贯通
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectApplyBudgetServiceImpl implements IRpmProjectApplyBudgetService {

    private static final BigDecimal YUAN_PER_WAN = new BigDecimal("10000");

    /** 与申报 PDF「经费预算表」对应的一套固定科目；持久化时按此表维护一行主表+N 行明细 */
    public static final String APPLY_BUDGET_NAME = "申报阶段经费预算";

    /** 大类行 subjectCode → 小类编码；大类金额由小类相加，支出合计只计小类（避免父子重复加总） */
    private static final Map<String, List<String>> EXPENSE_PARENT_TO_CHILDREN;

    static {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("D01", List.of("D02", "D03", "D04", "D01_OTHER"));
        m.put("D05", List.of("D06", "D07", "D08", "D09", "D05_OTHER"));
        m.put("D10", List.of("D11", "D12", "D10_OTHER"));
        m.put("D13", List.of("D14", "D15", "D13_OTHER"));
        m.put("D16", List.of("D17", "D18", "D19", "D16_OTHER"));
        m.put("D21", List.of("D22", "D23", "D24", "D21_OTHER"));
        m.put("D25", List.of("D26", "D27", "D28", "D29", "D25_OTHER"));
        EXPENSE_PARENT_TO_CHILDREN = Collections.unmodifiableMap(m);
    }

    private static final Set<String> EXPENSE_PARENT_SUBJECT_CODES = EXPENSE_PARENT_TO_CHILDREN.keySet();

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
            if (isExpenseLineCode(line.getSubjectCode())) {
                if (!EXPENSE_PARENT_SUBJECT_CODES.contains(line.getSubjectCode())) {
                    sumExpense = sumExpense.add(amt);
                }
            } else {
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
            if (!RpmApplyBudgetSubjectRules.isTemplateSubjectCode(code)) {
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
        if (codeCount.size() != RpmApplyBudgetSubjectRules.TEMPLATE_SUBJECT_CODES.size()) {
            throw RpmBudgetErrorMessages.applyBudgetTemplateIncomplete();
        }
        for (String code : RpmApplyBudgetSubjectRules.TEMPLATE_SUBJECT_CODES) {
            if (!codeCount.containsKey(code)) {
                throw RpmBudgetErrorMessages.applyBudgetTemplateMissing(code);
            }
        }
    }

    /**
     * 与《科技研发项目申报表》附件「科研项目费用预算表」支出项口径一致；I 开头为专项拨款（不计入项目支出合计）。
     */
    private static boolean isExpenseLineCode(String subjectCode) {
        return subjectCode == null || !subjectCode.startsWith("I");
    }

    private static void recomputeParentAmountsForSaveBos(List<RpmProjectApplyBudgetLineSaveBo> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        Map<String, RpmProjectApplyBudgetLineSaveBo> byCode = new LinkedHashMap<>();
        for (RpmProjectApplyBudgetLineSaveBo line : items) {
            if (line.getSubjectCode() != null) {
                byCode.put(line.getSubjectCode(), line);
            }
        }
        for (Map.Entry<String, List<String>> e : EXPENSE_PARENT_TO_CHILDREN.entrySet()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (String c : e.getValue()) {
                RpmProjectApplyBudgetLineSaveBo child = byCode.get(c);
                if (child != null && child.getAmount() != null) {
                    sum = sum.add(child.getAmount());
                }
            }
            RpmProjectApplyBudgetLineSaveBo parent = byCode.get(e.getKey());
            if (parent != null) {
                parent.setAmount(sum);
            }
        }
    }

    private static void recomputeParentAmountsForVos(List<RpmProjectApplyBudgetLineVo> lines) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        Map<String, RpmProjectApplyBudgetLineVo> byCode = new LinkedHashMap<>();
        for (RpmProjectApplyBudgetLineVo line : lines) {
            if (line.getSubjectCode() != null) {
                byCode.put(line.getSubjectCode(), line);
            }
        }
        for (Map.Entry<String, List<String>> e : EXPENSE_PARENT_TO_CHILDREN.entrySet()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (String c : e.getValue()) {
                RpmProjectApplyBudgetLineVo child = byCode.get(c);
                if (child != null && child.getAmount() != null) {
                    sum = sum.add(child.getAmount());
                }
            }
            RpmProjectApplyBudgetLineVo parent = byCode.get(e.getKey());
            if (parent != null) {
                parent.setAmount(sum);
            }
        }
    }

    /**
     * 与当前默认模板对齐行集：库中缺省的新增科目（如 *_OTHER）补零行，避免旧数据仅 33 行时前后端口径不一致。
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
        return out;
    }

    private static List<RpmProjectApplyBudgetLineVo> defaultTemplateLines() {
        List<RpmProjectApplyBudgetLineVo> list = new ArrayList<>();
        int s = 1;
        addLine(list, "D01", "一、研发活动直接消耗的材料、燃料和动力费用", s++);
        addLine(list, "D02", "　1.材料", s++);
        addLine(list, "D03", "　2.燃料", s++);
        addLine(list, "D04", "　3.动力费用", s++);
        addLine(list, "D01_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "D05", "二、直接从事研发活动的本企业在职人员费用", s++);
        addLine(list, "D06", "　1.工资、薪金", s++);
        addLine(list, "D07", "　2.津贴、补贴", s++);
        addLine(list, "D08", "　3.奖金", s++);
        addLine(list, "D09", "　4.差旅", s++);
        addLine(list, "D05_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "D10", "三、专门用于研发活动的有关折旧费（按规定一次或分次摊入管理费的仪器和设备除外）", s++);
        addLine(list, "D11", "　1.仪器", s++);
        addLine(list, "D12", "　2.设备", s++);
        addLine(list, "D10_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "D13", "四、专门用于研发活动的有关租赁费", s++);
        addLine(list, "D14", "　1.仪器", s++);
        addLine(list, "D15", "　2.设备", s++);
        addLine(list, "D13_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "D16", "五、专门用于研发活动的有关无形资产摊销费", s++);
        addLine(list, "D17", "　1.软件", s++);
        addLine(list, "D18", "　2.专利权", s++);
        addLine(list, "D19", "　3.非专利技术", s++);
        addLine(list, "D16_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "D20", "六、专门用于中间试验和产品试制的模具、工艺装备开发及制造费", s++);
        addLine(list, "D20_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "D21", "七、研发成果论证、鉴定、评审、验收费用", s++);
        addLine(list, "D22", "　1.论文版面费", s++);
        addLine(list, "D23", "　2.查新费", s++);
        addLine(list, "D24", "　3.评审费", s++);
        addLine(list, "D21_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "D25", "八、与研发活动直接相关的其它费用", s++);
        addLine(list, "D26", "　1.新产品设计费", s++);
        addLine(list, "D27", "　2.新工艺规程制定费", s++);
        addLine(list, "D28", "　3.技术图书资料费", s++);
        addLine(list, "D29", "　4.资料翻译费", s++);
        addLine(list, "D25_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "D30", "九、外委费用", s++);
        addLine(list, "D30_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "D31", "十、劳务费用", s++);
        addLine(list, "D31_OTHER", "　·其他（可修改费用项目名称）", s++);
        addLine(list, "I01", "从有关部门（市场资金）取得的研究开发费专项拨款", s++);
        addLine(list, "I02", "院取得的研究开发费专项拨款", s++);
        addLine(list, "I03_OTHER", "其他专项拨款（可修改费用项目名称）", s++);
        return list;
    }

    private static void addLine(List<RpmProjectApplyBudgetLineVo> list, String code, String name, int sort) {
        RpmProjectApplyBudgetLineVo vo = new RpmProjectApplyBudgetLineVo();
        vo.setSubjectCode(code);
        vo.setSubjectName(name);
        vo.setAmount(BigDecimal.ZERO);
        vo.setSortOrder(sort);
        list.add(vo);
    }

    private static BigDecimal sumExpenseLines(List<RpmProjectApplyBudgetLineVo> lines) {
        BigDecimal s = BigDecimal.ZERO;
        for (RpmProjectApplyBudgetLineVo line : lines) {
            if (!isExpenseLineCode(line.getSubjectCode())) {
                continue;
            }
            if (EXPENSE_PARENT_SUBJECT_CODES.contains(line.getSubjectCode())) {
                continue;
            }
            if (line.getAmount() != null) {
                s = s.add(line.getAmount());
            }
        }
        return s;
    }
}
