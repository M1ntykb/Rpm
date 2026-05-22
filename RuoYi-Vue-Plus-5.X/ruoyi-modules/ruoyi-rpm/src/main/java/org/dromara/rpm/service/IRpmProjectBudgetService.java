package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.bo.RpmProjectBudgetBo;
import org.dromara.rpm.domain.vo.RpmBudgetCollectionExportVo;
import org.dromara.rpm.domain.vo.RpmBudgetOverviewVo;
import org.dromara.rpm.domain.vo.RpmProjectBudgetVo;

import java.util.Collection;
import java.util.List;

/**
 * 项目预算主表服务
 */
public interface IRpmProjectBudgetService {

    TableDataInfo<RpmProjectBudgetVo> queryPageList(RpmProjectBudgetBo bo, PageQuery pageQuery);

    RpmProjectBudgetVo queryById(Long budgetId);

    /**
     * 经费预算总览：优先已锁定版本，否则最新版本；对比明细合计与执行合计
     */
    RpmBudgetOverviewVo queryOverviewByProjectId(Long projectId);

    /**
     * 经费归集导出数据（与 {@link #queryOverviewByProjectId(Long)} 同一口径）
     */
    List<RpmBudgetCollectionExportVo> buildCollectionExport(Long projectId);

    Boolean insertByBo(RpmProjectBudgetBo bo);

    Boolean updateByBo(RpmProjectBudgetBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid);

    /** 草稿 → 已提交（须至少一条明细） */
    Boolean submitVersion(Long budgetId);

    /** 已提交 → 已锁定 */
    Boolean lockVersion(Long budgetId);

    /** 已锁定 → 作废旧版并复制出新草稿，返回新版本 ID */
    Long reviseVersion(Long budgetId);
}
