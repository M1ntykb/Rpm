package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmAchievementBo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionSummaryVo;
import org.dromara.rpm.domain.vo.RpmAchievementVo;

import java.util.List;

/**
 * 成果归集（独立入口，权限与成果登记区分）
 */
public interface IRpmAchievementCollectionService {

    RpmAchievementCollectionSummaryVo querySummary(Long projectId);

    TableDataInfo<RpmAchievementVo> queryPageList(RpmAchievementBo bo, PageQuery pageQuery);

    List<RpmAchievementCollectionExportVo> buildCollectionExport(RpmAchievementBo bo);
}
