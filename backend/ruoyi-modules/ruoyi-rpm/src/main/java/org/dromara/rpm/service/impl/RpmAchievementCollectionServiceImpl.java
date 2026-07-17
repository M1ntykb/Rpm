package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.bo.RpmAchievementBo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionSummaryVo;
import org.dromara.rpm.domain.vo.RpmAchievementStatsVo;
import org.dromara.rpm.domain.vo.RpmAchievementVo;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.service.IRpmAchievementCollectionService;
import org.dromara.rpm.service.IRpmAchievementService;
import org.dromara.rpm.service.IRpmProjectService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 成果归集（委托成果登记领域逻辑，统一在研/完结可读校验）
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmAchievementCollectionServiceImpl implements IRpmAchievementCollectionService {

    private final IRpmAchievementService achievementService;
    private final RpmAchievementMapper achievementMapper;
    private final IRpmProjectService projectService;

    @Override
    public RpmAchievementCollectionSummaryVo queryPortfolioSummary() {
        List<Long> scopeIds = projectService.listProjectIdsForInResearchModuleRead();
        RpmAchievementCollectionSummaryVo vo = new RpmAchievementCollectionSummaryVo();
        vo.setProjectId(null);
        RpmAchievementStatsVo stats = new RpmAchievementStatsVo();
        stats.setProjectId(null);
        if (scopeIds.isEmpty()) {
            stats.setTotalCount(0L);
            stats.setByType(List.of());
            vo.setStats(stats);
            vo.setLastPublishDate(null);
            return vo;
        }
        long total = achievementMapper.selectCount(
            Wrappers.<RpmAchievement>lambdaQuery().in(RpmAchievement::getProjectId, scopeIds));
        stats.setTotalCount(total);
        QueryWrapper<RpmAchievement> qw = Wrappers.query();
        qw.select("achv_type", "count(1) as cnt");
        qw.in("project_id", scopeIds);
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
        stats.setByType(list);
        vo.setStats(stats);
        RpmAchievement latest = achievementMapper.selectOne(
            Wrappers.<RpmAchievement>lambdaQuery()
                .in(RpmAchievement::getProjectId, scopeIds)
                .isNotNull(RpmAchievement::getPublishDate)
                .orderByDesc(RpmAchievement::getPublishDate)
                .last("limit 1"));
        vo.setLastPublishDate(latest != null ? latest.getPublishDate() : null);
        return vo;
    }

    @Override
    public RpmAchievementCollectionSummaryVo querySummary(Long projectId) {
        RpmAchievementStatsVo stats = achievementService.queryStatsByProjectId(projectId);

        RpmAchievement latest = achievementMapper.selectOne(
            Wrappers.<RpmAchievement>lambdaQuery()
                .eq(RpmAchievement::getProjectId, projectId)
                .isNotNull(RpmAchievement::getPublishDate)
                .orderByDesc(RpmAchievement::getPublishDate)
                .last("limit 1"));
        Date lastPublish = latest != null ? latest.getPublishDate() : null;

        RpmAchievementCollectionSummaryVo vo = new RpmAchievementCollectionSummaryVo();
        vo.setProjectId(projectId);
        vo.setStats(stats);
        vo.setLastPublishDate(lastPublish);
        return vo;
    }

    @Override
    public TableDataInfo<RpmAchievementVo> queryPageList(RpmAchievementBo bo, PageQuery pageQuery) {
        return achievementService.queryPageList(bo, pageQuery);
    }

    @Override
    public List<RpmAchievementCollectionExportVo> buildCollectionExport(RpmAchievementBo bo) {
        return achievementService.buildCollectionExport(bo);
    }
}
