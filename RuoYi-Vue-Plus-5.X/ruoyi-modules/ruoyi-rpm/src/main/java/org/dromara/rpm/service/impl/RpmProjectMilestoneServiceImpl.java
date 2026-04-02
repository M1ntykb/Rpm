package org.dromara.rpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.bo.RpmProjectMilestoneBo;
import org.dromara.rpm.domain.vo.RpmProjectMilestoneSummaryVo;
import org.dromara.rpm.domain.vo.RpmProjectMilestoneVo;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.service.IRpmProjectMilestoneService;
import org.dromara.rpm.service.IRpmProjectService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 项目里程碑服务实现
 */
@RequiredArgsConstructor
@Service
public class RpmProjectMilestoneServiceImpl implements IRpmProjectMilestoneService {

    private final RpmProjectMilestoneMapper milestoneMapper;
    private final IRpmProjectService projectService;

    @Override
    public TableDataInfo<RpmProjectMilestoneVo> queryPageList(RpmProjectMilestoneBo bo, PageQuery pageQuery) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        LambdaQueryWrapper<RpmProjectMilestone> lqw = buildQueryWrapper(bo);
        Page<RpmProjectMilestoneVo> page = milestoneMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectMilestoneVo queryById(Long milestoneId) {
        RpmProjectMilestone milestone = mustGet(milestoneId);
        projectService.ensureInProgressOrCompleted(milestone.getProjectId());
        return MapstructUtils.convert(milestone, RpmProjectMilestoneVo.class);
    }

    @Override
    public RpmProjectMilestoneSummaryVo querySummaryByProjectId(Long projectId) {
        projectService.ensureInProgressOrCompleted(projectId);
        RpmProjectMilestoneSummaryVo vo = new RpmProjectMilestoneSummaryVo();
        vo.setProjectId(projectId);
        Date today = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
        vo.setTotalCount(milestoneMapper.selectCount(Wrappers.<RpmProjectMilestone>lambdaQuery()
            .eq(RpmProjectMilestone::getProjectId, projectId)));
        vo.setNotStartedCount(milestoneMapper.selectCount(Wrappers.<RpmProjectMilestone>lambdaQuery()
            .eq(RpmProjectMilestone::getProjectId, projectId).eq(RpmProjectMilestone::getMilestoneStatus, "0")));
        vo.setInProgressCount(milestoneMapper.selectCount(Wrappers.<RpmProjectMilestone>lambdaQuery()
            .eq(RpmProjectMilestone::getProjectId, projectId).eq(RpmProjectMilestone::getMilestoneStatus, "1")));
        vo.setCompletedCount(milestoneMapper.selectCount(Wrappers.<RpmProjectMilestone>lambdaQuery()
            .eq(RpmProjectMilestone::getProjectId, projectId).eq(RpmProjectMilestone::getMilestoneStatus, "2")));
        vo.setDeferredCount(milestoneMapper.selectCount(Wrappers.<RpmProjectMilestone>lambdaQuery()
            .eq(RpmProjectMilestone::getProjectId, projectId).eq(RpmProjectMilestone::getMilestoneStatus, "3")));
        vo.setOverdueCount(milestoneMapper.selectCount(Wrappers.<RpmProjectMilestone>lambdaQuery()
            .eq(RpmProjectMilestone::getProjectId, projectId)
            .isNotNull(RpmProjectMilestone::getPlanDate)
            .lt(RpmProjectMilestone::getPlanDate, today)
            .ne(RpmProjectMilestone::getMilestoneStatus, "2")));
        long closureDone = milestoneMapper.selectCount(Wrappers.<RpmProjectMilestone>lambdaQuery()
            .eq(RpmProjectMilestone::getProjectId, projectId)
            .eq(RpmProjectMilestone::getMilestoneType, "FINAL_CLOSURE")
            .eq(RpmProjectMilestone::getMilestoneStatus, "2"));
        vo.setFinalClosureCompleted(closureDone > 0);
        Map<String, Long> byType = new HashMap<>();
        // 仅用 select 单列时 selectList 可能产生空元素，改用 selectObjs 避免 NPE
        List<Object> typeValues = milestoneMapper.selectObjs(Wrappers.<RpmProjectMilestone>lambdaQuery()
            .eq(RpmProjectMilestone::getProjectId, projectId)
            .select(RpmProjectMilestone::getMilestoneType));
        for (Object o : typeValues) {
            String raw = o == null ? null : String.valueOf(o);
            String k = StringUtils.isBlank(raw) ? "_NONE_" : raw;
            byType.merge(k, 1L, Long::sum);
        }
        vo.setCountByMilestoneType(byType);
        return vo;
    }

    @Override
    public Boolean insertByBo(RpmProjectMilestoneBo bo) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        // 允许已结题/归档项目补录里程碑，不在此处调用 ensureNotCompleted
        RpmProjectMilestone add = MapstructUtils.convert(bo, RpmProjectMilestone.class);
        validBeforeSave(add);
        if (StringUtils.isBlank(add.getMilestoneStatus())) {
            add.setMilestoneStatus("0");
        }
        if (add.getSortOrder() == null) {
            add.setSortOrder(0);
        }
        return milestoneMapper.insert(add) > 0;
    }

    @Override
    public Boolean updateByBo(RpmProjectMilestoneBo bo) {
        RpmProjectMilestone exist = mustGet(bo.getMilestoneId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        RpmProjectMilestone update = MapstructUtils.convert(bo, RpmProjectMilestone.class);
        update.setProjectId(exist.getProjectId());
        validBeforeSave(update);
        return milestoneMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            List<RpmProjectMilestone> list = milestoneMapper.selectByIds(ids);
            if (list.size() != ids.size()) {
                throw new ServiceException("里程碑不存在或已删除");
            }
            for (RpmProjectMilestone ms : list) {
                projectService.ensureInProgressOrCompleted(ms.getProjectId());
            }
        }
        return milestoneMapper.deleteByIds(ids) > 0;
    }

    private LambdaQueryWrapper<RpmProjectMilestone> buildQueryWrapper(RpmProjectMilestoneBo bo) {
        LambdaQueryWrapper<RpmProjectMilestone> lqw = Wrappers.lambdaQuery();
        lqw.eq(RpmProjectMilestone::getProjectId, bo.getProjectId());
        lqw.like(StringUtils.isNotBlank(bo.getMilestoneName()), RpmProjectMilestone::getMilestoneName, bo.getMilestoneName());
        lqw.eq(StringUtils.isNotBlank(bo.getMilestoneStatus()), RpmProjectMilestone::getMilestoneStatus, bo.getMilestoneStatus());
        lqw.eq(StringUtils.isNotBlank(bo.getMilestoneType()), RpmProjectMilestone::getMilestoneType, bo.getMilestoneType());
        lqw.like(StringUtils.isNotBlank(bo.getReportPeriod()), RpmProjectMilestone::getReportPeriod, bo.getReportPeriod());
        lqw.orderByAsc(RpmProjectMilestone::getSortOrder)
            .orderByDesc(RpmProjectMilestone::getPlanDate)
            .orderByDesc(RpmProjectMilestone::getCreateTime);
        return lqw;
    }

    private RpmProjectMilestone mustGet(Long milestoneId) {
        RpmProjectMilestone milestone = milestoneMapper.selectById(milestoneId);
        if (milestone == null) {
            throw new ServiceException("里程碑不存在");
        }
        return milestone;
    }

    private void validBeforeSave(RpmProjectMilestone entity) {
        if (entity.getPlanDate() != null && entity.getActualDate() != null && entity.getActualDate().before(entity.getPlanDate())) {
            throw new ServiceException("实际完成日期不能早于计划完成日期");
        }
        if (StringUtils.isNotBlank(entity.getMilestoneStatus())) {
            String status = entity.getMilestoneStatus();
            if (!"0".equals(status) && !"1".equals(status) && !"2".equals(status) && !"3".equals(status)) {
                throw new ServiceException("里程碑状态仅支持 0/1/2/3");
            }
            if ("2".equals(status) && entity.getActualDate() == null) {
                throw new ServiceException("里程碑状态为已完成时，实际完成日期不能为空");
            }
            if (!"2".equals(status) && entity.getActualDate() != null) {
                throw new ServiceException("仅里程碑状态为已完成时允许填写实际完成日期");
            }
        }
    }
}
