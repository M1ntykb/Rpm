package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.bo.RpmAchievementBo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmAchievementStatsVo;
import org.dromara.rpm.domain.vo.RpmAchievementVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmAchievementService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmActiveProjectQueries;
import org.dromara.rpm.service.support.RpmAchievementErrorMessages;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 项目成果服务实现
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmAchievementServiceImpl implements IRpmAchievementService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
        "PAPER", "PATENT", "SOFTWARE_COPYRIGHT", "BOOK", "AWARD", "STANDARD", "OTHER");

    private final RpmAchievementMapper achievementMapper;
    private final RpmProjectMapper projectMapper;
    private final IRpmProjectService projectService;

    @Override
    public TableDataInfo<RpmAchievementVo> queryPageList(RpmAchievementBo bo, PageQuery pageQuery) {
        List<Long> scopeIds = null;
        if (bo.getProjectId() != null) {
            projectService.ensureProjectAffiliated(bo.getProjectId());
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        } else {
            scopeIds = projectService.listProjectIdsForInResearchModuleRead();
        }
        LambdaQueryWrapper<RpmAchievement> lqw = buildQueryWrapper(bo, bo.getProjectId() == null ? scopeIds : null);
        Page<RpmAchievementVo> page = achievementMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmAchievementVo queryById(Long achievementId) {
        RpmAchievement entity = mustGet(achievementId);
        projectService.ensureProjectAffiliated(entity.getProjectId());
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        RpmAchievementVo vo = achievementToVo(entity);
        fillProjectInfo(List.of(vo));
        return vo;
    }

    private void fillProjectInfo(List<RpmAchievementVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmAchievementVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmAchievementVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    @Override
    public RpmAchievementStatsVo queryStatsByProjectId(Long projectId) {
        projectService.ensureProjectAffiliated(projectId);
        projectService.ensureInProgressOrCompleted(projectId);
        RpmAchievementStatsVo vo = new RpmAchievementStatsVo();
        vo.setProjectId(projectId);
        long total = achievementMapper.selectCount(Wrappers.<RpmAchievement>lambdaQuery()
            .eq(RpmAchievement::getProjectId, projectId));
        vo.setTotalCount(total);
        QueryWrapper<RpmAchievement> qw = Wrappers.query();
        qw.select("achv_type", "count(1) as cnt");
        qw.eq("project_id", projectId);
        qw.groupBy("achv_type");
        List<Map<String, Object>> maps = achievementMapper.selectMaps(qw);
        List<RpmAchievementStatsVo.TypeCount> list = new ArrayList<>();
        for (Map<String, Object> m : maps) {
            RpmAchievementStatsVo.TypeCount tc = new RpmAchievementStatsVo.TypeCount();
            Object type = m.get("achv_type");
            Object cnt = m.get("cnt");
            tc.setAchvType(type == null ? null : type.toString());
            tc.setCount(cnt == null ? 0L : Long.parseLong(cnt.toString()));
            list.add(tc);
        }
        vo.setByType(list);
        return vo;
    }

    @Override
    public List<RpmAchievementCollectionExportVo> buildCollectionExport(RpmAchievementBo bo) {
        if (bo == null || bo.getProjectId() == null) {
            throw RpmAchievementErrorMessages.projectIdRequired();
        }
        projectService.ensureProjectAffiliated(bo.getProjectId());
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        LambdaQueryWrapper<RpmAchievement> lqw = buildQueryWrapper(bo, null);
        List<RpmAchievement> achievements = achievementMapper.selectList(lqw);
        RpmAchievementStatsVo stats = buildStatsByList(bo.getProjectId(), achievements);
        List<RpmAchievementCollectionExportVo> rows = new ArrayList<>();
        RpmAchievementCollectionExportVo totalRow = new RpmAchievementCollectionExportVo();
        totalRow.setProjectId(stats.getProjectId());
        totalRow.setAchvType("合计");
        totalRow.setCount(stats.getTotalCount() == null ? 0L : stats.getTotalCount());
        rows.add(totalRow);
        for (RpmAchievementStatsVo.TypeCount tc : stats.getByType()) {
            RpmAchievementCollectionExportVo row = new RpmAchievementCollectionExportVo();
            row.setProjectId(stats.getProjectId());
            row.setAchvType(tc.getAchvType());
            row.setCount(tc.getCount());
            rows.add(row);
        }
        return rows;
    }

    private static RpmAchievementStatsVo buildStatsByList(Long projectId, List<RpmAchievement> achievements) {
        RpmAchievementStatsVo stats = new RpmAchievementStatsVo();
        stats.setProjectId(projectId);
        stats.setTotalCount((long) achievements.size());
        java.util.Map<String, Long> countByType = new java.util.LinkedHashMap<>();
        for (RpmAchievement achievement : achievements) {
            String key = StringUtils.blankToDefault(achievement.getAchvType(), "UNKNOWN");
            countByType.merge(key, 1L, Long::sum);
        }
        List<RpmAchievementStatsVo.TypeCount> byType = new ArrayList<>(countByType.size());
        for (java.util.Map.Entry<String, Long> entry : countByType.entrySet()) {
            RpmAchievementStatsVo.TypeCount tc = new RpmAchievementStatsVo.TypeCount();
            tc.setAchvType(entry.getKey());
            tc.setCount(entry.getValue());
            byType.add(tc);
        }
        stats.setByType(byType);
        return stats;
    }

    @Override
    public Boolean insertByBo(RpmAchievementBo bo) {
        projectService.ensureProjectWriteAffiliated(bo.getProjectId());
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmAchievement add = achievementFromBo(bo);
        add.setIsPublished("0");
        add.setPublishTime(null);
        validBeforeSave(add);
        return achievementMapper.insert(add) > 0;
    }

    @Override
    public Boolean updateByBo(RpmAchievementBo bo) {
        RpmAchievement exist = mustGet(bo.getAchievementId());
        projectService.ensureProjectWriteAffiliated(exist.getProjectId());
        projectService.ensureInProgressOrCompleted(exist.getProjectId());
        projectService.ensureNotCompleted(exist.getProjectId());
        RpmAchievement update = achievementFromBo(bo);
        update.setProjectId(exist.getProjectId());
        update.setIsPublished(exist.getIsPublished());
        update.setPublishTime(exist.getPublishTime());
        validBeforeSave(update);
        return achievementMapper.updateById(update) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean publishAchievement(Long achievementId) {
        RpmAchievement entity = mustGet(achievementId);
        projectService.ensureProjectWriteAffiliated(entity.getProjectId());
        projectService.ensureInProgressOrCompleted(entity.getProjectId());
        if ("1".equals(entity.getIsPublished())) {
            throw RpmAchievementErrorMessages.alreadyPublished();
        }
        RpmAchievement update = new RpmAchievement();
        update.setAchievementId(achievementId);
        update.setIsPublished("1");
        update.setPublishTime(new Date());
        return achievementMapper.updateById(update) > 0;
    }

    @Override
    public TableDataInfo<RpmAchievementVo> queryPublishedPageList(RpmAchievementBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<RpmAchievement> lqw = RpmActiveProjectQueries.lambdaQuery(RpmAchievement::getProjectId);
        lqw.eq(RpmAchievement::getIsPublished, "1");
        if (bo != null) {
            lqw.eq(bo.getProjectId() != null, RpmAchievement::getProjectId, bo.getProjectId());
            lqw.eq(StringUtils.isNotBlank(bo.getAchvType()), RpmAchievement::getAchvType, bo.getAchvType());
            lqw.like(StringUtils.isNotBlank(bo.getAchvTitle()), RpmAchievement::getAchvTitle, bo.getAchvTitle());
        }
        lqw.orderByDesc(RpmAchievement::getPublishTime)
            .orderByDesc(RpmAchievement::getAchievementId);
        Page<RpmAchievementVo> page = achievementMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            List<RpmAchievement> list = achievementMapper.selectByIds(ids);
            if (list.size() != ids.size()) {
                throw RpmAchievementErrorMessages.deletePartialMissing();
            }
            for (RpmAchievement entity : list) {
                projectService.ensureProjectWriteAffiliated(entity.getProjectId());
                projectService.ensureInProgressOrCompleted(entity.getProjectId());
                projectService.ensureNotCompleted(entity.getProjectId());
            }
        }
        return achievementMapper.deleteByIds(ids) > 0;
    }

    private LambdaQueryWrapper<RpmAchievement> buildQueryWrapper(RpmAchievementBo bo, List<Long> scopedProjectIds) {
        LambdaQueryWrapper<RpmAchievement> lqw = Wrappers.lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmAchievement::getProjectId, bo.getProjectId());
        } else if (scopedProjectIds != null) {
            if (scopedProjectIds.isEmpty()) {
                lqw.apply("1 = 0");
            } else {
                lqw.in(RpmAchievement::getProjectId, scopedProjectIds);
            }
        }
        lqw.eq(StringUtils.isNotBlank(bo.getAchvType()), RpmAchievement::getAchvType, bo.getAchvType());
        lqw.like(StringUtils.isNotBlank(bo.getAchvTitle()), RpmAchievement::getAchvTitle, bo.getAchvTitle());
        lqw.orderByDesc(RpmAchievement::getPublishDate)
            .orderByDesc(RpmAchievement::getAchievementId);
        return lqw;
    }

    private static RpmAchievement achievementFromBo(RpmAchievementBo bo) {
        RpmAchievement e = new RpmAchievement();
        e.setAchievementId(bo.getAchievementId());
        e.setProjectId(bo.getProjectId());
        e.setAchvType(bo.getAchvType());
        e.setAchvTitle(bo.getAchvTitle());
        e.setAchvNo(bo.getAchvNo());
        e.setAchvLevel(bo.getAchvLevel());
        e.setPublishOrg(bo.getPublishOrg());
        e.setPublishDate(bo.getPublishDate());
        e.setAuthors(bo.getAuthors());
        e.setMainOssId(bo.getMainOssId());
        e.setExtraOssIds(bo.getExtraOssIds());
        e.setRemark(bo.getRemark());
        return e;
    }

    private static RpmAchievementVo achievementToVo(RpmAchievement entity) {
        RpmAchievementVo vo = new RpmAchievementVo();
        vo.setAchievementId(entity.getAchievementId());
        vo.setProjectId(entity.getProjectId());
        vo.setAchvType(entity.getAchvType());
        vo.setAchvTitle(entity.getAchvTitle());
        vo.setAchvNo(entity.getAchvNo());
        vo.setAchvLevel(entity.getAchvLevel());
        vo.setPublishOrg(entity.getPublishOrg());
        vo.setPublishDate(entity.getPublishDate());
        vo.setAuthors(entity.getAuthors());
        vo.setMainOssId(entity.getMainOssId());
        vo.setExtraOssIds(entity.getExtraOssIds());
        vo.setRemark(entity.getRemark());
        vo.setIsPublished(entity.getIsPublished());
        vo.setPublishTime(entity.getPublishTime());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }

    private RpmAchievement mustGet(Long achievementId) {
        RpmAchievement entity = achievementMapper.selectById(achievementId);
        if (entity == null) {
            throw RpmAchievementErrorMessages.notFound();
        }
        return entity;
    }

    private void validBeforeSave(RpmAchievement entity) {
        if (StringUtils.isBlank(entity.getAchvType())) {
            throw RpmAchievementErrorMessages.typeRequired();
        }
        String type = entity.getAchvType().toUpperCase();
        if (!ALLOWED_TYPES.contains(type)) {
            throw RpmAchievementErrorMessages.typeInvalid();
        }
        entity.setAchvType(type);
        if (entity.getPublishDate() != null && entity.getPublishDate().after(new Date())) {
            throw RpmAchievementErrorMessages.publishDateFuture();
        }
    }
}
