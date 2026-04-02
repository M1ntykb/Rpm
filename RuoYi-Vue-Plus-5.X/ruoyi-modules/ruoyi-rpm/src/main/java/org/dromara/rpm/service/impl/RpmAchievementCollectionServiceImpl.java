package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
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
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 成果归集（委托成果登记领域逻辑，统一在研/完结可读校验）
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmAchievementCollectionServiceImpl implements IRpmAchievementCollectionService {

    private final IRpmAchievementService achievementService;
    private final RpmAchievementMapper achievementMapper;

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
    public List<RpmAchievementCollectionExportVo> buildCollectionExport(Long projectId) {
        return achievementService.buildCollectionExport(projectId);
    }
}
