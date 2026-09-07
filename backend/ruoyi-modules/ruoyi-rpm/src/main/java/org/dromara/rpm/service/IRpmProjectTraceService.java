package org.dromara.rpm.service;

import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;

import java.util.List;

/**
 * 项目履历 / 过程流痕查询（从 {@code IRpmProjectService} 绞杀抽出，接口仍由项目服务门面转发）。
 */
public interface IRpmProjectTraceService {

    String TRACE_TYPE_STATUS_LOG = "STATUS_LOG";
    String TRACE_TYPE_APPROVAL = "APPROVAL";
    String TRACE_TYPE_PERIOD_RECORD = "PERIOD_RECORD";
    String TRACE_TYPE_PROJECT_FILE = "PROJECT_FILE";
    String TRACE_TYPE_ACHIEVEMENT = "ACHIEVEMENT";
    String TRACE_TYPE_BUDGET_EXEC = "BUDGET_EXEC";
    String TRACE_TYPE_MILESTONE = "MILESTONE";
    String TRACE_TYPE_STATUS_REQUEST = "STATUS_REQUEST";
    String TRACE_TYPE_CHANGE_REQUEST = "CHANGE_REQUEST";
    String TRACE_TYPE_TERMINATE_REQUEST = "TERMINATE_REQUEST";
    String TRACE_TYPE_ACCEPTANCE_REVIEW = "ACCEPTANCE_REVIEW";
    String TRACE_TYPE_BUDGET_REVISION = "BUDGET_REVISION";
    String TRACE_TYPE_ARCHIVE = "ARCHIVE";
    String TRACE_TYPE_CLOSURE_APPLY = "CLOSURE_APPLY";
    String TRACE_TYPE_TERMINATE_RESTORE = "TERMINATE_RESTORE";
    String TRACE_TYPE_TERMINATE_EFFECT = "TERMINATE_EFFECT";
    String TRACE_TYPE_WORKFLOW_TASK = "WORKFLOW_TASK";

    /**
     * 项目结构化变更履历（申报/审批/状态等写入 {@code rpm_project_status_log} 的记录）
     */
    List<RpmProjectStatusLogVo> listProjectStatusLogs(RpmProjectTraceQueryBo bo);

    /**
     * 项目流程与留痕时间线（结构化履历 + 预/正式申报审批留痕，按时间倒序）
     */
    List<RpmProjectProcessTraceVo> listProcessTrace(RpmProjectTraceQueryBo bo);
}
