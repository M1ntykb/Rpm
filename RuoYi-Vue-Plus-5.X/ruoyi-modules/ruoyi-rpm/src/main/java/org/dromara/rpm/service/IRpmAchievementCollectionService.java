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

    /** 权限内在研模块可读项目范围：成果总量、按类型汇总、最近发布日 */
    RpmAchievementCollectionSummaryVo queryPortfolioSummary();

    RpmAchievementCollectionSummaryVo querySummary(Long projectId);

    TableDataInfo<RpmAchievementVo> queryPageList(RpmAchievementBo bo, PageQuery pageQuery);

    List<RpmAchievementCollectionExportVo> buildCollectionExport(RpmAchievementBo bo);
}
