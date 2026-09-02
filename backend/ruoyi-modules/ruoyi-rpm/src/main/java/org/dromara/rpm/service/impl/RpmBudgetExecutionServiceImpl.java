package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.bo.RpmBudgetExecutionBo;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmBudgetExecutionService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmBizChangeAuditSupport;
import org.dromara.rpm.service.support.RpmBudgetErrorMessages;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 预算执行服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmBudgetExecutionServiceImpl implements IRpmBudgetExecutionService {

    private final RpmBudgetExecutionMapper executionMapper;
    private final RpmProjectBudgetItemMapper budgetItemMapper;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;
    private final RpmBizChangeAuditSupport bizChangeAuditSupport;

    @Override
    public TableDataInfo<RpmBudgetExecutionVo> queryPageList(RpmBudgetExecutionBo bo, PageQuery pageQuery) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        } else {
            scopeIds = projectService.listProjectIdsForInResearchModuleRead();
        }
        LambdaQueryWrapper<RpmBudgetExecution> lqw = Wrappers.<RpmBudgetExecution>lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmBudgetExecution::getProjectId, bo.getProjectId());
        } else if (scopeIds != null) {
            if (scopeIds.isEmpty()) {
                lqw.apply("1 = 0");
            } else {
                lqw.in(RpmBudgetExecution::getProjectId, scopeIds);
            }
        }
        if (bo.getBudgetItemId() != null) {
            lqw.eq(RpmBudgetExecution::getBudgetItemId, bo.getBudgetItemId());
        }
        lqw.orderByDesc(RpmBudgetExecution::getOccurDate).orderByDesc(RpmBudgetExecution::getExecutionId);
        Page<RpmBudgetExecutionVo> page = executionMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    private void fillProjectInfo(List<RpmBudgetExecutionVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmBudgetExecutionVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmBudgetExecutionVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    @Override
    public RpmBudgetExecutionVo queryById(Long executionId) {
        RpmBudgetExecution entity = mustGet(executionId);
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        RpmBudgetExecutionVo vo = budgetExecutionToVo(entity);
        fillProjectInfo(List.of(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmBudgetExecutionBo bo) {
        RpmBudgetExecution add = budgetExecutionFromBo(bo);
        validateAmountAndOccurDate(add);
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmProject project = projectMapper.selectById(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProjectDataScopeSync.fromProject(project, add);
        validBeforeSave(add);
        boolean ok = executionMapper.insert(add) > 0;
        if (ok) {
            bo.setExecutionId(add.getExecutionId());
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmBudgetExecutionBo bo) {
        RpmBudgetExecution exist = mustGetForUpdate(bo.getExecutionId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureNotCompleted(exist.getProjectId());
        RpmProject project = projectMapper.selectById(exist.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmBudgetExecution update = budgetExecutionFromBo(bo);
        update.setProjectId(exist.getProjectId());
        validateAmountAndOccurDate(update);
        RpmProjectDataScopeSync.fromProject(project, update);
        validBeforeSave(update);
        boolean ok = executionMapper.updateById(update) > 0;
        if (ok) {
            RpmBudgetExecution fresh = executionMapper.selectById(exist.getExecutionId());
            bizChangeAuditSupport.logBudgetExecutionUpdate(project, exist, fresh,
                StringUtils.blankToDefault(bo.getChangeReason(), "修改预算执行"));
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            if (ids.stream().anyMatch(java.util.Objects::isNull)) {
                throw RpmBudgetErrorMessages.executionDeletePartialMissing();
            }
            java.util.Map<Long, RpmBudgetExecution> lockedById = new java.util.HashMap<>();
            ids.stream().distinct().sorted().forEach(id -> lockedById.put(id, mustGetForUpdate(id)));
            List<RpmBudgetExecution> list = ids.stream().map(lockedById::get).toList();
            if (list.stream().anyMatch(java.util.Objects::isNull)) {
                throw RpmBudgetErrorMessages.executionDeletePartialMissing();
            }
            for (RpmBudgetExecution entity : list) {
                projectService.ensureInProgressOrCompleted(entity.getProjectId());
                projectService.ensureNotCompleted(entity.getProjectId());
            }
        }
        return executionMapper.deleteByIds(ids) > 0;
    }

    private RpmBudgetExecution mustGet(Long executionId) {
        RpmBudgetExecution entity = executionMapper.selectById(executionId);
        if (entity == null) {
            throw RpmBudgetErrorMessages.executionNotFound();
        }
        return entity;
    }

    private RpmBudgetExecution mustGetForUpdate(Long executionId) {
        RpmBudgetExecution entity = executionMapper.selectByIdForUpdate(executionId);
        if (entity == null) {
            throw RpmBudgetErrorMessages.executionNotFound();
        }
        return entity;
    }

    private static RpmBudgetExecution budgetExecutionFromBo(RpmBudgetExecutionBo bo) {
        RpmBudgetExecution e = new RpmBudgetExecution();
        e.setExecutionId(bo.getExecutionId());
        e.setProjectId(bo.getProjectId());
        e.setBudgetItemId(bo.getBudgetItemId());
        e.setAmount(bo.getAmount());
        e.setOccurDate(bo.getOccurDate());
        e.setVoucherNo(bo.getVoucherNo());
        e.setSummary(bo.getSummary());
        e.setExecutionType(bo.getExecutionType());
        e.setInvoiceRecordId(bo.getInvoiceRecordId());
        e.setInvoiceOssId(bo.getInvoiceOssId());
        e.setRemark(bo.getRemark());
        e.setCreateDept(bo.getCreateDept());
        e.setCreateBy(bo.getCreateBy());
        e.setCreateTime(bo.getCreateTime());
        e.setUpdateBy(bo.getUpdateBy());
        e.setUpdateTime(bo.getUpdateTime());
        return e;
    }

    private static RpmBudgetExecutionVo budgetExecutionToVo(RpmBudgetExecution entity) {
        RpmBudgetExecutionVo vo = new RpmBudgetExecutionVo();
        vo.setExecutionId(entity.getExecutionId());
        vo.setProjectId(entity.getProjectId());
        vo.setBudgetItemId(entity.getBudgetItemId());
        vo.setAmount(entity.getAmount());
        vo.setOccurDate(entity.getOccurDate());
        vo.setVoucherNo(entity.getVoucherNo());
        vo.setSummary(entity.getSummary());
        vo.setExecutionType(entity.getExecutionType());
        vo.setInvoiceRecordId(entity.getInvoiceRecordId());
        vo.setInvoiceOssId(entity.getInvoiceOssId());
        vo.setRemark(entity.getRemark());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }

    private static void validateAmountAndOccurDate(RpmBudgetExecution entity) {
        if (entity.getAmount() == null || entity.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw RpmBudgetErrorMessages.executionAmountInvalid();
        }
        if (entity.getOccurDate() == null) {
            throw RpmBudgetErrorMessages.executionOccurDateRequired();
        }
    }

    private void validBeforeSave(RpmBudgetExecution entity) {
        validateAmountAndOccurDate(entity);
        if (org.dromara.common.core.utils.StringUtils.isBlank(entity.getExecutionType())) {
            entity.setExecutionType("DAILY");
        }
        if (entity.getBudgetItemId() != null) {
            RpmProjectBudgetItem item = budgetItemMapper.selectByIdForUpdate(entity.getBudgetItemId());
            if (item == null) {
                throw RpmBudgetErrorMessages.executionBudgetItemNotFound();
            }
            RpmProjectBudget budget = budgetMapper.selectByIdForUpdate(item.getBudgetId());
            if (budget == null) {
                throw RpmBudgetErrorMessages.budgetNotFound();
            }
            if (!budget.getProjectId().equals(entity.getProjectId())) {
                throw RpmBudgetErrorMessages.executionItemProjectMismatch();
            }
            // 预算执行总额不得超过预算明细金额（更新时排除当前记录自身金额）
            List<Object> sumResult = executionMapper.selectObjs(
                Wrappers.<RpmBudgetExecution>query()
                    .select("COALESCE(SUM(amount), 0)")
                    .eq("budget_item_id", entity.getBudgetItemId()));
            BigDecimal currentSum = BigDecimal.ZERO;
            if (sumResult != null && !sumResult.isEmpty() && sumResult.get(0) != null) {
                currentSum = new BigDecimal(String.valueOf(sumResult.get(0)));
            }

            if (entity.getExecutionId() != null) {
                RpmBudgetExecution old = executionMapper.selectByIdForUpdate(entity.getExecutionId());
                if (old != null && old.getAmount() != null) {
                    currentSum = currentSum.subtract(old.getAmount());
                }
            }

            // 账单入账允许超预算（用于记录超出部分）；手工登记仍校验余额
            if (entity.getInvoiceRecordId() != null) {
                return;
            }
            BigDecimal itemAmount = item.getAmount() == null ? BigDecimal.ZERO : item.getAmount();
            BigDecimal afterSum = currentSum.add(entity.getAmount());
            if (afterSum.compareTo(itemAmount) > 0) {
                throw RpmBudgetErrorMessages.executionItemBalanceExceeded();
            }
        }
    }
}
