package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBatchSaveBo;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemBo;
import org.dromara.rpm.domain.bo.RpmProjectBudgetItemLineBatchBo;
import org.dromara.rpm.domain.vo.RpmProjectBudgetItemVo;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectBudgetItemService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApplyBudgetSubjectRules;
import org.dromara.rpm.service.support.RpmBudgetErrorMessages;
import org.dromara.rpm.service.support.RpmBudgetVersionRules;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 项目预算明细服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectBudgetItemServiceImpl implements IRpmProjectBudgetItemService {

    private final RpmProjectBudgetItemMapper itemMapper;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;

    @Override
    public TableDataInfo<RpmProjectBudgetItemVo> queryPageList(RpmProjectBudgetItemBo bo, PageQuery pageQuery) {
        RpmProjectBudget budget = mustGetBudget(bo.getBudgetId());
        projectService.ensureInProgressOrCompleted(budget.getProjectId());
        LambdaQueryWrapper<RpmProjectBudgetItem> lqw = Wrappers.<RpmProjectBudgetItem>lambdaQuery()
            .eq(RpmProjectBudgetItem::getBudgetId, bo.getBudgetId())
            .orderByAsc(RpmProjectBudgetItem::getSortOrder)
            .orderByDesc(RpmProjectBudgetItem::getItemId);
        Page<RpmProjectBudgetItemVo> page = itemMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectBudgetItemVo queryById(Long itemId) {
        RpmProjectBudgetItem item = mustGet(itemId);
        RpmProjectBudget budget = mustGetBudget(item.getBudgetId());
        projectService.ensureInProgressOrCompleted(budget.getProjectId());
        return budgetItemToVo(item);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmProjectBudgetItemBo bo) {
        RpmProjectBudget budget = mustGetBudgetForUpdate(bo.getBudgetId());
        projectService.ensureInProgress(budget.getProjectId());
        RpmProjectBudgetItem add = budgetItemFromBo(bo);
        RpmProject project = projectMapper.selectById(budget.getProjectId());
        if (project != null) {
            RpmProjectDataScopeSync.fromProject(project, add);
        }
        rejectParentLineMutation(add.getSubjectCode(), true);
        validBeforeSave(add);
        if (add.getSortOrder() == null) {
            add.setSortOrder(0);
        }
        boolean ok = itemMapper.insert(add) > 0;
        if (ok) {
            recalcBudgetTotal(bo.getBudgetId());
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmProjectBudgetItemBo bo) {
        RpmProjectBudgetItem exist = mustGetForUpdate(bo.getItemId());
        RpmProjectBudget budget = mustGetBudgetForUpdate(exist.getBudgetId());
        projectService.ensureInProgress(budget.getProjectId());
        RpmProject project = projectMapper.selectById(budget.getProjectId());
        RpmProjectBudgetItem update = budgetItemFromBo(bo);
        update.setBudgetId(exist.getBudgetId());
        if (project != null) {
            RpmProjectDataScopeSync.fromProject(project, update);
        }
        String mergedCode = update.getSubjectCode() != null ? update.getSubjectCode() : exist.getSubjectCode();
        rejectParentLineMutation(mergedCode, true);
        validBeforeSave(update);
        boolean ok = itemMapper.updateById(update) > 0;
        if (ok) {
            recalcBudgetTotal(exist.getBudgetId());
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        Long budgetId = null;
        if (isValid) {
            List<RpmProjectBudgetItem> list = itemMapper.selectByIds(ids);
            if (list.size() != ids.size()) {
                throw RpmBudgetErrorMessages.itemDeletePartialMissing();
            }
            for (RpmProjectBudgetItem item : list) {
                if (RpmApplyBudgetSubjectRules.isTemplateSubjectCode(item.getSubjectCode())) {
                    throw RpmBudgetErrorMessages.itemTemplateRowDeleteForbidden(item.getSubjectName());
                }
                RpmProjectBudget budget = mustGetBudgetForUpdate(item.getBudgetId());
                projectService.ensureInProgress(budget.getProjectId());
                budgetId = budget.getBudgetId();
            }
        }
        boolean ok = itemMapper.deleteByIds(ids) > 0;
        if (ok && budgetId != null) {
            recalcBudgetTotal(budgetId);
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean saveApplyBudgetTable(RpmProjectBudgetItemBatchSaveBo bo) {
        RpmProjectBudget budget = mustGetBudgetForUpdate(bo.getBudgetId());
        projectService.ensureInProgress(budget.getProjectId());
        RpmProject project = projectMapper.selectById(budget.getProjectId());

        Map<String, RpmProjectBudgetItemLineBatchBo> incomingByCode = new LinkedHashMap<>();
        for (RpmProjectBudgetItemLineBatchBo line : bo.getItems()) {
            if (!RpmApplyBudgetSubjectRules.isTemplateSubjectCode(line.getSubjectCode())) {
                throw RpmBudgetErrorMessages.itemIllegalSubjectCode(line.getSubjectCode());
            }
            incomingByCode.put(line.getSubjectCode(), line);
        }

        List<RpmProjectBudgetItem> existing = itemMapper.selectList(
            Wrappers.<RpmProjectBudgetItem>lambdaQuery().eq(RpmProjectBudgetItem::getBudgetId, bo.getBudgetId()));
        Map<String, RpmProjectBudgetItem> existingByCode = new LinkedHashMap<>();
        for (RpmProjectBudgetItem e : existing) {
            if (e.getSubjectCode() != null && !existingByCode.containsKey(e.getSubjectCode())) {
                existingByCode.put(e.getSubjectCode(), e);
            }
        }

        List<RpmProjectBudgetItem> merged = new ArrayList<>();
        for (RpmApplyBudgetSubjectRules.TemplateRow tr : RpmApplyBudgetSubjectRules.defaultTemplateRows()) {
            String code = tr.code();
            RpmProjectBudgetItemLineBatchBo inc = incomingByCode.get(code);
            RpmProjectBudgetItem old = existingByCode.get(code);
            RpmProjectBudgetItem row = new RpmProjectBudgetItem();
            if (old != null) {
                row.setItemId(old.getItemId());
            }
            row.setBudgetId(bo.getBudgetId());
            row.setSubjectCode(code);
            String displayName = tr.name();
            if (inc != null && StringUtils.isNotBlank(inc.getSubjectName())) {
                displayName = inc.getSubjectName().trim();
            }
            row.setSubjectName(displayName);
            BigDecimal amt = inc != null && inc.getAmount() != null ? inc.getAmount() : BigDecimal.ZERO;
            if (amt.compareTo(BigDecimal.ZERO) < 0) {
                throw RpmBudgetErrorMessages.itemNegativeAmount(tr.name());
            }
            if (RpmApplyBudgetSubjectRules.isExpenseParent(code)) {
                row.setAmount(BigDecimal.ZERO);
            } else {
                row.setAmount(amt);
            }
            row.setSortOrder(tr.sort());
            row.setRemark(inc != null ? inc.getRemark() : null);
            if (project != null) {
                RpmProjectDataScopeSync.fromProject(project, row);
            }
            merged.add(row);
        }

        RpmApplyBudgetSubjectRules.recomputeParentAmountsYuan(merged);

        for (RpmProjectBudgetItem row : merged) {
            if (row.getItemId() != null) {
                RpmProjectBudgetItem db = itemMapper.selectByIdForUpdate(row.getItemId());
                if (db == null || !bo.getBudgetId().equals(db.getBudgetId())) {
                    throw RpmBudgetErrorMessages.itemStaleOrMissing();
                }
                db.setSubjectCode(row.getSubjectCode());
                db.setSubjectName(row.getSubjectName());
                db.setAmount(row.getAmount());
                db.setSortOrder(row.getSortOrder());
                db.setRemark(row.getRemark());
                if (project != null) {
                    RpmProjectDataScopeSync.fromProject(project, db);
                }
                itemMapper.updateById(db);
            } else {
                itemMapper.insert(row);
            }
        }

        recalcBudgetTotal(bo.getBudgetId());
        return true;
    }

    private void rejectParentLineMutation(String subjectCode, boolean throwOnParent) {
        if (throwOnParent && RpmApplyBudgetSubjectRules.isExpenseParent(subjectCode)) {
            throw RpmBudgetErrorMessages.itemParentLineMutation();
        }
    }

    private static RpmProjectBudgetItem budgetItemFromBo(RpmProjectBudgetItemBo bo) {
        RpmProjectBudgetItem e = new RpmProjectBudgetItem();
        e.setItemId(bo.getItemId());
        e.setBudgetId(bo.getBudgetId());
        e.setSubjectCode(bo.getSubjectCode());
        e.setSubjectName(bo.getSubjectName());
        e.setAmount(bo.getAmount());
        e.setRatioPercent(bo.getRatioPercent());
        e.setSortOrder(bo.getSortOrder());
        e.setRemark(bo.getRemark());
        e.setCreateDept(bo.getCreateDept());
        e.setCreateBy(bo.getCreateBy());
        e.setCreateTime(bo.getCreateTime());
        e.setUpdateBy(bo.getUpdateBy());
        e.setUpdateTime(bo.getUpdateTime());
        return e;
    }

    private static RpmProjectBudgetItemVo budgetItemToVo(RpmProjectBudgetItem item) {
        RpmProjectBudgetItemVo vo = new RpmProjectBudgetItemVo();
        vo.setItemId(item.getItemId());
        vo.setBudgetId(item.getBudgetId());
        vo.setSubjectCode(item.getSubjectCode());
        vo.setSubjectName(item.getSubjectName());
        vo.setAmount(item.getAmount());
        vo.setRatioPercent(item.getRatioPercent());
        vo.setSortOrder(item.getSortOrder());
        vo.setRemark(item.getRemark());
        vo.setCreateTime(item.getCreateTime());
        vo.setUpdateTime(item.getUpdateTime());
        return vo;
    }

    private void validBeforeSave(RpmProjectBudgetItem entity) {
        if (entity.getAmount() == null || entity.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw RpmBudgetErrorMessages.itemAmountInvalid();
        }
    }

    private RpmProjectBudgetItem mustGet(Long itemId) {
        RpmProjectBudgetItem item = itemMapper.selectById(itemId);
        if (item == null) {
            throw RpmBudgetErrorMessages.itemNotFound();
        }
        return item;
    }

    private RpmProjectBudgetItem mustGetForUpdate(Long itemId) {
        RpmProjectBudgetItem item = itemMapper.selectByIdForUpdate(itemId);
        if (item == null) {
            throw RpmBudgetErrorMessages.itemNotFound();
        }
        return item;
    }

    private RpmProjectBudget mustGetBudget(Long budgetId) {
        RpmProjectBudget budget = budgetMapper.selectById(budgetId);
        if (budget == null) {
            throw RpmBudgetErrorMessages.budgetNotFound();
        }
        return budget;
    }

    private RpmProjectBudget mustGetBudgetForUpdate(Long budgetId) {
        RpmProjectBudget budget = budgetMapper.selectByIdForUpdate(budgetId);
        if (budget == null) {
            throw RpmBudgetErrorMessages.budgetNotFound();
        }
        RpmBudgetVersionRules.ensureDraft(budget);
        return budget;
    }

    private void recalcBudgetTotal(Long budgetId) {
        List<RpmProjectBudgetItem> items = itemMapper.selectList(
            Wrappers.<RpmProjectBudgetItem>lambdaQuery().eq(RpmProjectBudgetItem::getBudgetId, budgetId));
        BigDecimal total = RpmApplyBudgetSubjectRules.sumExpenseTotalYuan(items);
        RpmProjectBudget budget = mustGetBudgetForUpdate(budgetId);
        budget.setTotalAmount(total);
        budgetMapper.updateById(budget);
        syncProjectAmountIfApplyBudget(budget, items, total);
    }

    private void syncProjectAmountIfApplyBudget(RpmProjectBudget budget, List<RpmProjectBudgetItem> items, BigDecimal expenseTotal) {
        if (!"申报阶段经费预算".equals(budget.getBudgetName())) {
            return;
        }
        BigDecimal grantTotal = BigDecimal.ZERO;
        for (RpmProjectBudgetItem item : items) {
            if (!RpmApplyBudgetSubjectRules.isExpenseLineCode(item.getSubjectCode()) && item.getAmount() != null) {
                grantTotal = grantTotal.add(item.getAmount());
            }
        }
        projectMapper.update(null, Wrappers.<RpmProject>lambdaUpdate()
            .set(RpmProject::getTotalBudgetAmount, expenseTotal)
            .set(RpmProject::getAppliedBudgetAmount, expenseTotal.add(grantTotal))
            .eq(RpmProject::getProjectId, budget.getProjectId()));
    }
}
