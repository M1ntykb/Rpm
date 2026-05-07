package org.dromara.rpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.bo.RpmBudgetExecutionBo;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionVo;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmBudgetExecutionService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

/**
 * 预算执行服务实现
 */
@RequiredArgsConstructor
@Service
public class RpmBudgetExecutionServiceImpl implements IRpmBudgetExecutionService {

    private final RpmBudgetExecutionMapper executionMapper;
    private final RpmProjectBudgetItemMapper budgetItemMapper;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;

    @Override
    public TableDataInfo<RpmBudgetExecutionVo> queryPageList(RpmBudgetExecutionBo bo, PageQuery pageQuery) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        LambdaQueryWrapper<RpmBudgetExecution> lqw = Wrappers.<RpmBudgetExecution>lambdaQuery()
            .eq(RpmBudgetExecution::getProjectId, bo.getProjectId())
            .orderByDesc(RpmBudgetExecution::getOccurDate)
            .orderByDesc(RpmBudgetExecution::getExecutionId);
        Page<RpmBudgetExecutionVo> page = executionMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public RpmBudgetExecutionVo queryById(Long executionId) {
        RpmBudgetExecution entity = mustGet(executionId);
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        return MapstructUtils.convert(entity, RpmBudgetExecutionVo.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmBudgetExecutionBo bo) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmProject project = projectMapper.selectById(bo.getProjectId());
        if (project == null) {
            throw new ServiceException("项目不存在");
        }
        RpmBudgetExecution add = MapstructUtils.convert(bo, RpmBudgetExecution.class);
        RpmProjectDataScopeSync.fromProject(project, add);
        validBeforeSave(add);
        return executionMapper.insert(add) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmBudgetExecutionBo bo) {
        RpmBudgetExecution exist = mustGetForUpdate(bo.getExecutionId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureNotCompleted(exist.getProjectId());
        RpmProject project = projectMapper.selectById(exist.getProjectId());
        if (project == null) {
            throw new ServiceException("项目不存在");
        }
        RpmBudgetExecution update = MapstructUtils.convert(bo, RpmBudgetExecution.class);
        update.setProjectId(exist.getProjectId());
        RpmProjectDataScopeSync.fromProject(project, update);
        validBeforeSave(update);
        return executionMapper.updateById(update) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            if (ids.stream().anyMatch(java.util.Objects::isNull)) {
                throw new ServiceException("预算执行记录不存在或已删除");
            }
            java.util.Map<Long, RpmBudgetExecution> lockedById = new java.util.HashMap<>();
            ids.stream().distinct().sorted().forEach(id -> lockedById.put(id, mustGetForUpdate(id)));
            List<RpmBudgetExecution> list = ids.stream().map(lockedById::get).toList();
            if (list.stream().anyMatch(java.util.Objects::isNull)) {
                throw new ServiceException("预算执行记录不存在或已删除");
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
            throw new ServiceException("预算执行记录不存在");
        }
        return entity;
    }

    private RpmBudgetExecution mustGetForUpdate(Long executionId) {
        RpmBudgetExecution entity = executionMapper.selectByIdForUpdate(executionId);
        if (entity == null) {
            throw new ServiceException("预算执行记录不存在");
        }
        return entity;
    }

    private void validBeforeSave(RpmBudgetExecution entity) {
        if (entity.getAmount() == null || entity.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException("发生金额必须大于0");
        }
        if (entity.getOccurDate() == null) {
            throw new ServiceException("发生日期不能为空");
        }
        if (entity.getBudgetItemId() != null) {
            RpmProjectBudgetItem item = budgetItemMapper.selectByIdForUpdate(entity.getBudgetItemId());
            if (item == null) {
                throw new ServiceException("关联预算明细不存在");
            }
            RpmProjectBudget budget = budgetMapper.selectByIdForUpdate(item.getBudgetId());
            if (budget == null) {
                throw new ServiceException("关联预算主表不存在");
            }
            if (!budget.getProjectId().equals(entity.getProjectId())) {
                throw new ServiceException("预算执行关联的预算明细不属于当前项目");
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

            BigDecimal itemAmount = item.getAmount() == null ? BigDecimal.ZERO : item.getAmount();
            BigDecimal afterSum = currentSum.add(entity.getAmount());
            if (afterSum.compareTo(itemAmount) > 0) {
                throw new ServiceException("预算执行累计金额超出预算明细额度，当前明细可执行余额不足");
            }
        }
    }
}
