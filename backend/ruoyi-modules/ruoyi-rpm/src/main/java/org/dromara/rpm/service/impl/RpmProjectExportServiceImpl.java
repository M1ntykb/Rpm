package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import jakarta.servlet.http.HttpServletResponse;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectExportVo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceExportVo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogExportVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.service.IRpmProjectExportService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectTraceService;
import org.dromara.rpm.service.support.RpmProjectLifecycleErrorMessages;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;

/**
 * 项目 Excel 导出（从 {@code RpmProjectServiceImpl} 绞杀抽出，接口仍由项目服务门面转发）。
 */
@Service
@DS("slave")
public class RpmProjectExportServiceImpl implements IRpmProjectExportService {

    private final IRpmProjectTraceService projectTraceService;
    private final IRpmProjectService projectService;

    public RpmProjectExportServiceImpl(IRpmProjectTraceService projectTraceService,
                                       @Lazy IRpmProjectService projectService) {
        this.projectTraceService = projectTraceService;
        this.projectService = projectService;
    }

    @Override
    public void exportProjectStatusLogs(RpmProjectTraceQueryBo bo, HttpServletResponse response) {
        List<RpmProjectStatusLogVo> list = projectTraceService.listProjectStatusLogs(bo);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        List<RpmProjectStatusLogExportVo> rows = new ArrayList<>(list.size());
        for (RpmProjectStatusLogVo e : list) {
            RpmProjectStatusLogExportVo r = new RpmProjectStatusLogExportVo();
            r.setProjectId(e.getProjectId());
            r.setChangeType(e.getChangeType());
            r.setFieldCode(e.getFieldCode());
            r.setBeforeValue(e.getBeforeValue());
            r.setAfterValue(e.getAfterValue());
            r.setChangeReason(e.getChangeReason());
            r.setOperatorId(e.getOperatorId());
            r.setOperateTimeStr(e.getOperateTime() == null ? "" : sdf.format(e.getOperateTime()));
            rows.add(r);
        }
        ExcelUtil.exportExcel(rows, "项目变更履历", RpmProjectStatusLogExportVo.class, response);
    }

    @Override
    public void exportProcessTrace(RpmProjectTraceQueryBo bo, HttpServletResponse response) {
        // 导出强制封顶：listProcessTrace 默认 maxRows=null 时不截断，跨年聚合可能数千行，直接落 Excel 易 OOM
        Integer userMax = bo.getMaxRows();
        if (userMax == null || userMax <= 0 || userMax > EXPORT_PROCESS_TRACE_MAX_ROWS) {
            bo.setMaxRows(EXPORT_PROCESS_TRACE_MAX_ROWS);
        }
        List<RpmProjectProcessTraceVo> traces = projectTraceService.listProcessTrace(bo);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        List<RpmProjectProcessTraceExportVo> rows = new ArrayList<>(traces.size());
        for (RpmProjectProcessTraceVo trace : traces) {
            RpmProjectProcessTraceExportVo row = new RpmProjectProcessTraceExportVo();
            row.setProjectNo(trace.getProjectNo());
            row.setProjectName(trace.getProjectName());
            row.setTraceType(traceTypeExportLabel(trace.getTraceType()));
            row.setRefId(trace.getRefId());
            row.setOccurTimeStr(trace.getOccurTime() == null ? "" : sdf.format(trace.getOccurTime()));
            row.setTitle(trace.getTitle());
            row.setSummary(trace.getSummary());
            row.setOperatorUserId(trace.getOperatorUserId());
            row.setOperatorNickName(trace.getOperatorNickName());
            rows.add(row);
        }
        ExcelUtil.exportExcel(rows, "项目过程记录", RpmProjectProcessTraceExportVo.class, response);
    }

    @Override
    public void exportProjectList(RpmProjectQueryBo bo, HttpServletResponse response) {
        long count = projectService.countQueryList(bo);
        if (count > EXPORT_PROJECT_LIST_MAX_ROWS) {
            throw RpmProjectLifecycleErrorMessages.exportListLimit(EXPORT_PROJECT_LIST_MAX_ROWS);
        }
        List<RpmProjectVo> list = projectService.queryList(bo);
        List<RpmProjectExportVo> rows = new ArrayList<>(list.size());
        for (RpmProjectVo v : list) {
            RpmProjectExportVo e = new RpmProjectExportVo();
            e.setProjectId(v.getProjectId());
            e.setProjectNo(v.getProjectNo());
            e.setProjectName(v.getProjectName());
            e.setProjectCategory(v.getProjectCategory());
            e.setSubjectAttribute(v.getSubjectAttribute());
            e.setApplyStatus(v.getApplyStatus());
            e.setProjectStatus(v.getProjectStatus());
            e.setLeaderNickName(v.getLeaderNickName());
            e.setApplicantName(v.getApplicantName());
            e.setUndertakingDeptName(v.getUndertakingDeptName());
            e.setReportingUnit(v.getReportingUnit());
            e.setPlanStartDate(v.getPlanStartDate());
            e.setPlanEndDate(v.getPlanEndDate());
            e.setApplyFillDate(v.getApplyFillDate());
            e.setTotalBudgetAmount(v.getTotalBudgetAmount());
            e.setAppliedBudgetAmount(v.getAppliedBudgetAmount());
            e.setPreApplyTime(v.getPreApplyTime());
            e.setFormalApplyTime(v.getFormalApplyTime());
            e.setApprovePassTime(v.getApprovePassTime());
            e.setCreateTime(v.getCreateTime());
            rows.add(e);
        }
        ExcelUtil.exportExcel(rows, "科研项目申报", RpmProjectExportVo.class, response);
    }

    static String traceTypeExportLabel(String traceType) {
        if (StringUtils.isBlank(traceType)) {
            return "";
        }
        return switch (traceType) {
            case IRpmProjectTraceService.TRACE_TYPE_STATUS_LOG -> "变更履历";
            case IRpmProjectTraceService.TRACE_TYPE_APPROVAL -> "审批留痕";
            case IRpmProjectTraceService.TRACE_TYPE_WORKFLOW_TASK -> "流程节点";
            case IRpmProjectTraceService.TRACE_TYPE_PERIOD_RECORD -> "阶段/月度填报";
            case IRpmProjectTraceService.TRACE_TYPE_PROJECT_FILE -> "项目材料";
            case IRpmProjectTraceService.TRACE_TYPE_ACHIEVEMENT -> "成果登记";
            case IRpmProjectTraceService.TRACE_TYPE_BUDGET_EXEC -> "预算执行";
            case IRpmProjectTraceService.TRACE_TYPE_MILESTONE -> "里程碑";
            case IRpmProjectTraceService.TRACE_TYPE_STATUS_REQUEST -> "状态变更申请";
            case IRpmProjectTraceService.TRACE_TYPE_CHANGE_REQUEST -> "变动/归集申请";
            case IRpmProjectTraceService.TRACE_TYPE_TERMINATE_REQUEST -> "项目终止";
            case IRpmProjectTraceService.TRACE_TYPE_ACCEPTANCE_REVIEW -> "验收评审";
            case IRpmProjectTraceService.TRACE_TYPE_BUDGET_REVISION -> "预算变更修订";
            case IRpmProjectTraceService.TRACE_TYPE_ARCHIVE -> "归档/补全";
            case IRpmProjectTraceService.TRACE_TYPE_CLOSURE_APPLY -> "结题完结";
            case IRpmProjectTraceService.TRACE_TYPE_TERMINATE_RESTORE -> "终止恢复在研";
            case IRpmProjectTraceService.TRACE_TYPE_TERMINATE_EFFECT -> "终止生效";
            default -> traceType;
        };
    }
}
