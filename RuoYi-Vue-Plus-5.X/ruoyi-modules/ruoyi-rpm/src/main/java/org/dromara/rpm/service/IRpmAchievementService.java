package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmAchievementBo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmAchievementStatsVo;
import org.dromara.rpm.domain.vo.RpmAchievementVo;

import java.util.Collection;
import java.util.List;

/**
 * 项目成果服务
 */
public interface IRpmAchievementService {

    TableDataInfo<RpmAchievementVo> queryPageList(RpmAchievementBo bo, PageQuery pageQuery);

    RpmAchievementVo queryById(Long achievementId);

    /**
     * 成果归集：按类型统计条目数
     */
    RpmAchievementStatsVo queryStatsByProjectId(Long projectId);

    /**
     * 成果归集导出数据（与 {@link #queryStatsByProjectId(Long)} 同一口径）
     */
    List<RpmAchievementCollectionExportVo> buildCollectionExport(RpmAchievementBo bo);

    Boolean insertByBo(RpmAchievementBo bo);

    Boolean updateByBo(RpmAchievementBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);

    Boolean publishAchievement(Long achievementId);

    TableDataInfo<RpmAchievementVo> queryPublishedPageList(RpmAchievementBo bo, PageQuery pageQuery);
}
