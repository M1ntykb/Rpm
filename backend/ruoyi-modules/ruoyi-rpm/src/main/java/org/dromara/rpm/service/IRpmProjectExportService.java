package org.dromara.rpm.service;

import jakarta.servlet.http.HttpServletResponse;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;

/**
 * 项目申报列表 / 履历 / 流痕导出（从 {@code IRpmProjectService} 绞杀抽出，接口仍由项目服务门面转发）。
 */
public interface IRpmProjectExportService {

    /** 过程流痕导出条数上限（导出走 listProcessTrace，不传 maxRows 时强制封顶）。 */
    int EXPORT_PROCESS_TRACE_MAX_ROWS = 2000;

    /** 项目申报列表导出上限。 */
    int EXPORT_PROJECT_LIST_MAX_ROWS = 2000;

    /**
     * 导出项目变更履历 Excel
     */
    void exportProjectStatusLogs(RpmProjectTraceQueryBo bo, HttpServletResponse response);

    /**
     * 导出项目流程与留痕时间线 Excel（与 listProcessTrace 筛选口径一致）
     */
    void exportProcessTrace(RpmProjectTraceQueryBo bo, HttpServletResponse response);

    /**
     * 导出项目申报列表（按查询条件全量，与列表筛选一致）
     */
    void exportProjectList(RpmProjectQueryBo bo, HttpServletResponse response);
}
