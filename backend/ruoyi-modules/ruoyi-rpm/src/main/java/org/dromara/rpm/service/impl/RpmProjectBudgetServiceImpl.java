package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.bo.RpmProjectBudgetBo;
import org.dromara.rpm.domain.vo.RpmBudgetCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmBudgetOverviewVo;
import org.dromara.rpm.domain.vo.RpmProjectBudgetVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectBudgetService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmApplyBudgetSubjectRules;
import org.dromara.rpm.service.support.RpmBudgetErrorMessages;
import org.dromara.rpm.service.support.RpmBudgetHrSyncService;
import org.dromara.rpm.service.support.RpmBudgetVersionRules;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 项目预算主表服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectBudgetServiceImpl implements IRpmProjectBudgetService {

    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmProjectBudgetItemMapper itemMapper;
    private final RpmBudgetExecutionMapper executionMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;
    private final RpmBudgetHrSyncService budgetHrSyncService;

    @Override
    public TableDataInfo<RpmProjectBudgetVo> queryPageList(RpmProjectBudgetBo bo, PageQuery pageQuery) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        } else {
            scopeIds = projectService.listProjectIdsForInResearchModuleRead();
        }
        LambdaQueryWrapper<RpmProjectBudget> lqw = Wrappers.<RpmProjectBudget>lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmProjectBudget::getProjectId, bo.getProjectId());
        } else if (scopeIds != null) {
            if (scopeIds.isEmpty()) {
                lqw.apply("1 = 0");
            } else {
                lqw.in(RpmProjectBudget::getProjectId, scopeIds);
            }
        }
        lqw.orderByDesc(RpmProjectBudget::getVersionNo).orderByDesc(RpmProjectBudget::getBudgetId);
        Page<RpmProjectBudgetVo> page = budgetMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    private void fillProjectInfo(List<RpmProjectBudgetVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectBudgetVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmProjectBudgetVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    @Override
    public RpmProjectBudgetVo queryById(Long budgetId) {
        RpmProjectBudget budget = mustGet(budgetId);
        projectService.ensureInProgressOrCompleted(budget.getProjectId());
        return projectBudgetToVo(budget);
    }

    @Override
    public RpmBudgetOverviewVo queryOverviewByProjectId(Long projectId) {
        projectService.ensureInProgressOrCompleted(projectId);
        RpmBudgetOverviewVo vo = new RpmBudgetOverviewVo();
        vo.setProjectId(projectId);
        RpmProjectBudget locked = budgetMapper.selectOne(Wrappers.<RpmProjectBudget>lambdaQuery()
            .eq(RpmProjectBudget::getProjectId, projectId)
            .eq(RpmProjectBudget::getBudgetStatus, "2")
            .orderByDesc(RpmProjectBudget::getVersionNo)
            .orderByDesc(RpmProjectBudget::getBudgetId)
            .last("limit 1"));
        RpmProjectBudget target = locked;
        if (target == null) {
            target = budgetMapper.selectOne(Wrappers.<RpmProjectBudget>lambdaQuery()
                .eq(RpmProjectBudget::getProjectId, projectId)
                .orderByDesc(RpmProjectBudget::getVersionNo)
                .orderByDesc(RpmProjectBudget::getBudgetId)
                .last("limit 1"));
        }
        List<Object> execSum = executionMapper.selectObjs(
            Wrappers.<RpmBudgetExecution>query()
                .select("COALESCE(SUM(amount),0)")
                .eq("project_id", projectId));
        BigDecimal executed = BigDecimal.ZERO;
        if (execSum != null && !execSum.isEmpty() && execSum.get(0) != null) {
            executed = new BigDecimal(execSum.get(0).toString());
        }
        vo.setExecutedAmount(executed);
        if (target == null) {
            vo.setBudgetTotalAmount(BigDecimal.ZERO);
            vo.setItemAmountSum(BigDecimal.ZERO);
            vo.setExecutionRatePercent(BigDecimal.ZERO);
            return vo;
        }
        vo.setBudgetId(target.getBudgetId());
        vo.setBudgetName(target.getBudgetName());
        vo.setVersionNo(target.getVersionNo());
        vo.setBudgetStatus(target.getBudgetStatus());
        BigDecimal total = target.getTotalAmount() == null ? BigDecimal.ZERO : target.getTotalAmount();
        vo.setBudgetTotalAmount(total);
        List<RpmProjectBudgetItem> items = itemMapper.selectList(
            Wrappers.<RpmProjectBudgetItem>lambdaQuery().eq(RpmProjectBudgetItem::getBudgetId, target.getBudgetId()));
        BigDecimal itemSum = RpmApplyBudgetSubjectRules.sumExpenseTotalYuan(items);
        vo.setItemAmountSum(itemSum);
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            vo.setExecutionRatePercent(BigDecimal.ZERO);
        } else {
            vo.setExecutionRatePercent(executed.multiply(new BigDecimal("100")).divide(total, 2, RoundingMode.HALF_UP));
        }
        return vo;
    }

    @Override
    public List<RpmBudgetCollectionExportVo> buildCollectionExport(Long projectId) {
        RpmBudgetOverviewVo overview = queryOverviewByProjectId(projectId);
        RpmBudgetCollectionExportVo row = new RpmBudgetCollectionExportVo();
        row.setProjectId(overview.getProjectId());
        row.setBudgetId(overview.getBudgetId());
        row.setBudgetName(overview.getBudgetName());
        row.setVersionNo(overview.getVersionNo());
        row.setBudgetStatus(overview.getBudgetStatus());
        row.setBudgetTotalAmount(overview.getBudgetTotalAmount());
        row.setItemAmountSum(overview.getItemAmountSum());
        row.setExecutedAmount(overview.getExecutedAmount());
        row.setExecutionRatePercent(overview.getExecutionRatePercent());
        return Collections.singletonList(row);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmProjectBudgetBo bo) {
        projectService.ensureInProgress(bo.getProjectId());
        ensureNoDraftExists(bo.getProjectId());
        RpmProject project = projectMapper.selectById(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProjectBudget add = projectBudgetFromBo(bo);
        RpmProjectDataScopeSync.fromProject(project, add);
        add.setBudgetStatus(RpmBudgetVersionRules.STATUS_DRAFT);
        validBeforeSave(add);
        add.setVersionNo(nextVersionNo(add.getProjectId()));
        if (add.getTotalAmount() == null) {
            add.setTotalAmount(BigDecimal.ZERO);
        }
        boolean ok = budgetMapper.insert(add) > 0;
        if (ok) {
            copyApplyBudgetItemsIfFirstExecutionVersion(project, add);
        }
        return ok;
    }

    /**
     * 立项后首次创建执行预算版本时，从申报阶段经费预算复制明细，避免空白重填。
     */
    private void copyApplyBudgetItemsIfFirstExecutionVersion(RpmProject project, RpmProjectBudget target) {
        if (project == null || target == null || target.getProjectId() == null || target.getBudgetId() == null) {
            return;
        }
        if (RpmProjectApplyBudgetServiceImpl.APPLY_BUDGET_NAME.equals(target.getBudgetName())) {
            return;
        }
        List<RpmProjectBudget> existing = budgetMapper.selectList(
            Wrappers.<RpmProjectBudget>lambdaQuery().eq(RpmProjectBudget::getProjectId, target.getProjectId()));
        boolean hasOtherExecutionVersion = existing.stream().anyMatch(b ->
            b.getBudgetId() != null
                && !b.getBudgetId().equals(target.getBudgetId())
                && !RpmProjectApplyBudgetServiceImpl.APPLY_BUDGET_NAME.equals(b.getBudgetName()));
        if (hasOtherExecutionVersion) {
            return;
        }
        RpmProjectBudget applyBudget = existing.stream()
            .filter(b -> RpmProjectApplyBudgetServiceImpl.APPLY_BUDGET_NAME.equals(b.getBudgetName()))
            .findFirst()
            .orElse(null);
        if (applyBudget == null || applyBudget.getBudgetId() == null) {
            return;
        }
        List<RpmProjectBudgetItem> sourceItems = itemMapper.selectList(
            Wrappers.<RpmProjectBudgetItem>lambdaQuery()
                .eq(RpmProjectBudgetItem::getBudgetId, applyBudget.getBudgetId())
                .orderByAsc(RpmProjectBudgetItem::getSortOrder)
                .orderByDesc(RpmProjectBudgetItem::getItemId));
        if (sourceItems == null || sourceItems.isEmpty()) {
            return;
        }
        for (RpmProjectBudgetItem src : sourceItems) {
            RpmProjectBudgetItem copy = new RpmProjectBudgetItem();
            copy.setBudgetId(target.getBudgetId());
            copy.setSubjectCode(src.getSubjectCode());
            copy.setSubjectName(src.getSubjectName());
            copy.setAmount(src.getAmount());
            copy.setRatioPercent(src.getRatioPercent());
            copy.setSortOrder(src.getSortOrder());
            copy.setRemark(src.getRemark());
            RpmProjectDataScopeSync.fromProject(project, copy);
            itemMapper.insert(copy);
        }
        BigDecimal itemSum = RpmApplyBudgetSubjectRules.sumExpenseTotalYuan(sourceItems);
        target.setTotalAmount(itemSum == null ? BigDecimal.ZERO : itemSum);
        budgetMapper.updateById(target);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmProjectBudgetBo bo) {
        RpmProjectBudget exist = mustGetForUpdate(bo.getBudgetId());
        RpmBudgetVersionRules.ensureDraft(exist);
        projectService.ensureInProgress(exist.getProjectId());
        RpmProject project = projectMapper.selectById(exist.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProjectBudget update = projectBudgetFromBo(bo);
        update.setProjectId(exist.getProjectId());
        RpmProjectDataScopeSync.fromProject(project, update);
        update.setVersionNo(exist.getVersionNo());
        update.setTotalAmount(exist.getTotalAmount());
        update.setBudgetStatus(exist.getBudgetStatus());
        update.setLockTime(exist.getLockTime());
        validBeforeSave(update);
        return budgetMapper.updateById(update) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            if (ids.stream().anyMatch(java.util.Objects::isNull)) {
                throw RpmBudgetErrorMessages.budgetDeletePartialMissing();
            }
            java.util.Map<Long, RpmProjectBudget> lockedById = new java.util.HashMap<>();
            ids.stream().distinct().sorted().forEach(id -> lockedById.put(id, mustGetForUpdate(id)));
            List<RpmProjectBudget> list = ids.stream().map(lockedById::get).toList();
            if (list.stream().anyMatch(java.util.Objects::isNull)) {
                throw RpmBudgetErrorMessages.budgetDeletePartialMissing();
            }
            for (RpmProjectBudget budget : list) {
                projectService.ensureInProgress(budget.getProjectId());
                RpmBudgetVersionRules.ensureDraftForDelete(budget);
            }
        }
        boolean ok = budgetMapper.deleteByIds(ids) > 0;
        if (ok) {
            for (Long budgetId : ids) {
                itemMapper.delete(Wrappers.<RpmProjectBudgetItem>lambdaQuery().eq(RpmProjectBudgetItem::getBudgetId, budgetId));
            }
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitVersion(Long budgetId) {
        RpmProjectBudget budget = mustGetForUpdate(budgetId);
        projectService.ensureInProgress(budget.getProjectId());
        RpmBudgetVersionRules.ensureDraft(budget);
        long itemCount = itemMapper.selectCount(
            Wrappers.<RpmProjectBudgetItem>lambdaQuery().eq(RpmProjectBudgetItem::getBudgetId, budgetId));
        if (itemCount < 1) {
            throw RpmBudgetErrorMessages.budgetSubmitItemsEmpty();
        }
        budget.setBudgetStatus(RpmBudgetVersionRules.STATUS_SUBMITTED);
        return budgetMapper.updateById(budget) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean lockVersion(Long budgetId) {
        RpmProjectBudget budget = mustGetForUpdate(budgetId);
        projectService.ensureInProgress(budget.getProjectId());
        RpmBudgetVersionRules.ensureSubmitted(budget);
        budgetHrSyncService.syncLeaderOnLockIfEnabled(budget.getProjectId());
        RpmProject project = projectMapper.selectById(budget.getProjectId());
        if (project != null) {
            RpmProjectDataScopeSync.fromProject(project, budget);
        }
        budget.setBudgetStatus(RpmBudgetVersionRules.STATUS_LOCKED);
        budget.setLockTime(new Date());
        return budgetMapper.updateById(budget) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long reviseVersion(Long budgetId) {
        RpmProjectBudget source = mustGetForUpdate(budgetId);
        projectService.ensureInProgress(source.getProjectId());
        RpmBudgetVersionRules.ensureLocked(source);
        ensureNoDraftExists(source.getProjectId());

        RpmProject project = projectMapper.selectById(source.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }

        RpmProjectBudget draft = new RpmProjectBudget();
        draft.setProjectId(source.getProjectId());
        draft.setVersionNo(nextVersionNo(source.getProjectId()));
        draft.setBudgetName(source.getBudgetName());
        draft.setTotalAmount(source.getTotalAmount() == null ? BigDecimal.ZERO : source.getTotalAmount());
        draft.setBudgetStatus(RpmBudgetVersionRules.STATUS_DRAFT);
        draft.setRemark(source.getRemark());
        RpmProjectDataScopeSync.fromProject(project, draft);
        budgetMapper.insert(draft);

        List<RpmProjectBudgetItem> sourceItems = itemMapper.selectList(
            Wrappers.<RpmProjectBudgetItem>lambdaQuery()
                .eq(RpmProjectBudgetItem::getBudgetId, budgetId)
                .orderByAsc(RpmProjectBudgetItem::getSortOrder)
                .orderByDesc(RpmProjectBudgetItem::getItemId));
        for (RpmProjectBudgetItem src : sourceItems) {
            RpmProjectBudgetItem copy = new RpmProjectBudgetItem();
            copy.setBudgetId(draft.getBudgetId());
            copy.setSubjectCode(src.getSubjectCode());
            copy.setSubjectName(src.getSubjectName());
            copy.setAmount(src.getAmount());
            copy.setRatioPercent(src.getRatioPercent());
            copy.setSortOrder(src.getSortOrder());
            copy.setRemark(src.getRemark());
            RpmProjectDataScopeSync.fromProject(project, copy);
            itemMapper.insert(copy);
        }

        source.setBudgetStatus(RpmBudgetVersionRules.STATUS_OBSOLETE);
        budgetMapper.updateById(source);
        return draft.getBudgetId();
    }

    private void ensureNoDraftExists(Long projectId) {
        if (projectId == null) {
            return;
        }
        Long draftCount = budgetMapper.selectCount(Wrappers.<RpmProjectBudget>lambdaQuery()
            .eq(RpmProjectBudget::getProjectId, projectId)
            .eq(RpmProjectBudget::getBudgetStatus, RpmBudgetVersionRules.STATUS_DRAFT));
        if (draftCount != null && draftCount > 0) {
            throw RpmBudgetErrorMessages.budgetDraftAlreadyExists();
        }
    }

    private static RpmProjectBudget projectBudgetFromBo(RpmProjectBudgetBo bo) {
        RpmProjectBudget e = new RpmProjectBudget();
        e.setBudgetId(bo.getBudgetId());
        e.setProjectId(bo.getProjectId());
        e.setVersionNo(bo.getVersionNo());
        e.setBudgetName(bo.getBudgetName());
        e.setBudgetStatus(bo.getBudgetStatus());
        e.setLockTime(bo.getLockTime());
        e.setRemark(bo.getRemark());
        e.setCreateDept(bo.getCreateDept());
        e.setCreateBy(bo.getCreateBy());
        e.setCreateTime(bo.getCreateTime());
        e.setUpdateBy(bo.getUpdateBy());
        e.setUpdateTime(bo.getUpdateTime());
        return e;
    }

    private static RpmProjectBudgetVo projectBudgetToVo(RpmProjectBudget budget) {
        RpmProjectBudgetVo vo = new RpmProjectBudgetVo();
        vo.setBudgetId(budget.getBudgetId());
        vo.setProjectId(budget.getProjectId());
        vo.setVersionNo(budget.getVersionNo());
        vo.setBudgetName(budget.getBudgetName());
        vo.setTotalAmount(budget.getTotalAmount());
        vo.setBudgetStatus(budget.getBudgetStatus());
        vo.setLockTime(budget.getLockTime());
        vo.setRemark(budget.getRemark());
        vo.setCreateTime(budget.getCreateTime());
        vo.setUpdateTime(budget.getUpdateTime());
        return vo;
    }

    private void validBeforeSave(RpmProjectBudget entity) {
        String status = entity.getBudgetStatus();
        if (status != null && !"0".equals(status) && !"1".equals(status) && !"2".equals(status) && !"3".equals(status)) {
            throw RpmBudgetErrorMessages.budgetStatusInvalid();
        }
    }

    private RpmProjectBudget mustGet(Long budgetId) {
        RpmProjectBudget budget = budgetMapper.selectById(budgetId);
        if (budget == null) {
            throw RpmBudgetErrorMessages.budgetNotFound();
        }
        return budget;
    }

    private RpmProjectBudget mustGetForUpdate(Long budgetId) {
        RpmProjectBudget budget = budgetMapper.selectByIdForUpdate(budgetId);
        if (budget == null) {
            throw RpmBudgetErrorMessages.budgetNotFound();
        }
        return budget;
    }

    private Integer nextVersionNo(Long projectId) {
        RpmProjectBudget latest = budgetMapper.selectOne(Wrappers.<RpmProjectBudget>lambdaQuery()
            .eq(RpmProjectBudget::getProjectId, projectId)
            .orderByDesc(RpmProjectBudget::getVersionNo)
            .last("limit 1"));
        return latest == null || latest.getVersionNo() == null ? 1 : latest.getVersionNo() + 1;
    }
}
