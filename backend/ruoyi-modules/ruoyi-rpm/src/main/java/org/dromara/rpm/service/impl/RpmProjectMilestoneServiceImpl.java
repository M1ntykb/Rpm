package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.bo.RpmProjectMilestoneBo;
import org.dromara.rpm.domain.vo.RpmProjectMilestoneSummaryVo;
import org.dromara.rpm.domain.vo.RpmProjectMilestoneVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.service.IRpmProjectMilestoneService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmMilestoneErrorMessages;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 项目里程碑服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectMilestoneServiceImpl implements IRpmProjectMilestoneService {

    private final RpmProjectMilestoneMapper milestoneMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;

    @Override
    public TableDataInfo<RpmProjectMilestoneVo> queryPageList(RpmProjectMilestoneBo bo, PageQuery pageQuery) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        } else {
            scopeIds = projectService.listProjectIdsForInResearchModuleRead();
        }
        LambdaQueryWrapper<RpmProjectMilestone> lqw = buildQueryWrapper(bo, bo.getProjectId() == null ? scopeIds : null);
        Page<RpmProjectMilestoneVo> page = milestoneMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectMilestoneVo queryById(Long milestoneId) {
        RpmProjectMilestone milestone = mustGet(milestoneId);
        projectService.ensureInProgressOrCompleted(milestone.getProjectId());
        RpmProjectMilestoneVo vo = milestoneToVo(milestone);
        fillProjectInfo(List.of(vo));
        return vo;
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
        projectService.ensureInProgress(bo.getProjectId());
        RpmProjectMilestone add = milestoneFromBo(bo);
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
        projectService.ensureInProgress(exist.getProjectId());
        RpmProjectMilestone update = milestoneFromBo(bo);
        update.setProjectId(exist.getProjectId());
        validBeforeSave(update);
        return milestoneMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            List<RpmProjectMilestone> list = milestoneMapper.selectByIds(ids);
            if (list.size() != ids.size()) {
                throw RpmMilestoneErrorMessages.deletePartialMissing();
            }
            for (RpmProjectMilestone ms : list) {
                projectService.ensureInProgress(ms.getProjectId());
            }
        }
        return milestoneMapper.deleteByIds(ids) > 0;
    }

    private void fillProjectInfo(List<RpmProjectMilestoneVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectMilestoneVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmProjectMilestoneVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    private LambdaQueryWrapper<RpmProjectMilestone> buildQueryWrapper(RpmProjectMilestoneBo bo, List<Long> scopedProjectIds) {
        LambdaQueryWrapper<RpmProjectMilestone> lqw = Wrappers.lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmProjectMilestone::getProjectId, bo.getProjectId());
        } else if (scopedProjectIds != null) {
            if (scopedProjectIds.isEmpty()) {
                lqw.apply("1 = 0");
            } else {
                lqw.in(RpmProjectMilestone::getProjectId, scopedProjectIds);
            }
        }
        lqw.like(StringUtils.isNotBlank(bo.getMilestoneName()), RpmProjectMilestone::getMilestoneName, bo.getMilestoneName());
        lqw.eq(StringUtils.isNotBlank(bo.getMilestoneStatus()), RpmProjectMilestone::getMilestoneStatus, bo.getMilestoneStatus());
        lqw.eq(StringUtils.isNotBlank(bo.getMilestoneType()), RpmProjectMilestone::getMilestoneType, bo.getMilestoneType());
        lqw.like(StringUtils.isNotBlank(bo.getReportPeriod()), RpmProjectMilestone::getReportPeriod, bo.getReportPeriod());
        lqw.orderByAsc(RpmProjectMilestone::getSortOrder)
            .orderByDesc(RpmProjectMilestone::getPlanDate)
            .orderByDesc(RpmProjectMilestone::getCreateTime);
        return lqw;
    }

    private static RpmProjectMilestone milestoneFromBo(RpmProjectMilestoneBo bo) {
        RpmProjectMilestone e = new RpmProjectMilestone();
        e.setMilestoneId(bo.getMilestoneId());
        e.setProjectId(bo.getProjectId());
        e.setMilestoneName(bo.getMilestoneName());
        e.setMilestoneDesc(bo.getMilestoneDesc());
        e.setMilestoneType(bo.getMilestoneType());
        e.setReportPeriod(bo.getReportPeriod());
        e.setPlanDate(bo.getPlanDate());
        e.setActualDate(bo.getActualDate());
        e.setMilestoneStatus(bo.getMilestoneStatus());
        e.setCompletionNote(bo.getCompletionNote());
        e.setDocumentUrl(bo.getDocumentUrl());
        e.setAttachmentOssIds(bo.getAttachmentOssIds());
        e.setSortOrder(bo.getSortOrder());
        e.setRemark(bo.getRemark());
        e.setCreateDept(bo.getCreateDept());
        e.setCreateBy(bo.getCreateBy());
        e.setCreateTime(bo.getCreateTime());
        e.setUpdateBy(bo.getUpdateBy());
        e.setUpdateTime(bo.getUpdateTime());
        return e;
    }

    private static RpmProjectMilestoneVo milestoneToVo(RpmProjectMilestone milestone) {
        RpmProjectMilestoneVo vo = new RpmProjectMilestoneVo();
        vo.setMilestoneId(milestone.getMilestoneId());
        vo.setProjectId(milestone.getProjectId());
        vo.setMilestoneName(milestone.getMilestoneName());
        vo.setMilestoneDesc(milestone.getMilestoneDesc());
        vo.setMilestoneType(milestone.getMilestoneType());
        vo.setReportPeriod(milestone.getReportPeriod());
        vo.setPlanDate(milestone.getPlanDate());
        vo.setActualDate(milestone.getActualDate());
        vo.setMilestoneStatus(milestone.getMilestoneStatus());
        vo.setCompletionNote(milestone.getCompletionNote());
        vo.setDocumentUrl(milestone.getDocumentUrl());
        vo.setAttachmentOssIds(milestone.getAttachmentOssIds());
        vo.setSortOrder(milestone.getSortOrder());
        vo.setRemark(milestone.getRemark());
        vo.setCreateTime(milestone.getCreateTime());
        vo.setUpdateTime(milestone.getUpdateTime());
        return vo;
    }

    private RpmProjectMilestone mustGet(Long milestoneId) {
        RpmProjectMilestone milestone = milestoneMapper.selectById(milestoneId);
        if (milestone == null) {
            throw RpmMilestoneErrorMessages.notFound();
        }
        return milestone;
    }

    private void validBeforeSave(RpmProjectMilestone entity) {
        if (entity.getPlanDate() != null && entity.getActualDate() != null && entity.getActualDate().before(entity.getPlanDate())) {
            throw RpmMilestoneErrorMessages.actualBeforePlan();
        }
        if (StringUtils.isNotBlank(entity.getMilestoneStatus())) {
            String status = entity.getMilestoneStatus();
            if (!"0".equals(status) && !"1".equals(status) && !"2".equals(status) && !"3".equals(status)) {
                throw RpmMilestoneErrorMessages.statusInvalid();
            }
            if ("2".equals(status) && entity.getActualDate() == null) {
                throw RpmMilestoneErrorMessages.completedRequiresActualDate();
            }
            if (!"2".equals(status) && entity.getActualDate() != null) {
                throw RpmMilestoneErrorMessages.actualDateOnlyWhenCompleted();
            }
        }
    }
}
