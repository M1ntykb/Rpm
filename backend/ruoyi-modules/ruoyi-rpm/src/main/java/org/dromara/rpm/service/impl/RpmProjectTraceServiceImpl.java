package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.domain.RpmProjectStatusLog;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.RpmProjectTerminate;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.constant.RpmProjectAcceptanceStatus;
import org.dromara.rpm.domain.constant.RpmProjectChangeKind;
import org.dromara.rpm.domain.constant.RpmProjectChangeStatus;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.domain.constant.RpmProjectStatusRequestStatus;
import org.dromara.rpm.domain.constant.RpmProjectTerminateStatus;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceExportVo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogExportVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.mapper.RpmProjectTerminateMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectTraceService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmBudgetVersionRules;
import org.dromara.rpm.service.support.RpmHistoricalArchiveConstants;
import org.dromara.rpm.service.support.RpmProcessTraceWorkflowSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.LongFunction;
import java.util.stream.Collectors;

/**
 * 项目流痕 / 变更履历查询与导出（从 {@code RpmProjectServiceImpl} 绞杀抽出，接口仍由项目服务门面转发）。
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectTraceServiceImpl implements IRpmProjectTraceService {

    private static final String TRACE_TYPE_STATUS_LOG = "STATUS_LOG";
    private static final String TRACE_TYPE_APPROVAL = "APPROVAL";
    private static final String TRACE_TYPE_PERIOD_RECORD = "PERIOD_RECORD";
    private static final String TRACE_TYPE_PROJECT_FILE = "PROJECT_FILE";
    private static final String TRACE_TYPE_ACHIEVEMENT = "ACHIEVEMENT";
    private static final String TRACE_TYPE_BUDGET_EXEC = "BUDGET_EXEC";
    private static final String TRACE_TYPE_MILESTONE = "MILESTONE";
    private static final String TRACE_TYPE_STATUS_REQUEST = "STATUS_REQUEST";
    private static final String TRACE_TYPE_CHANGE_REQUEST = "CHANGE_REQUEST";
    private static final String TRACE_TYPE_TERMINATE_REQUEST = "TERMINATE_REQUEST";
    private static final String TRACE_TYPE_ACCEPTANCE_REVIEW = "ACCEPTANCE_REVIEW";
    private static final String TRACE_TYPE_BUDGET_REVISION = "BUDGET_REVISION";
    private static final String TRACE_TYPE_ARCHIVE = "ARCHIVE";
    private static final String TRACE_TYPE_CLOSURE_APPLY = "CLOSURE_APPLY";
    private static final String TRACE_TYPE_TERMINATE_RESTORE = "TERMINATE_RESTORE";
    private static final String TRACE_TYPE_TERMINATE_EFFECT = "TERMINATE_EFFECT";
    private static final String CHANGE_TYPE_PROJECT_STATUS = "PROJECT_STATUS";
    private static final String FIELD_PROJECT_STATUS = "project_status";
    private static final String APPROVAL_STAGE_PRE = "PRE_APPLY";
    private static final String APPROVAL_STAGE_FORMAL = "FORMAL_APPLY";
    private static final String APPROVAL_RESULT_PENDING = "0";
    private static final String APPROVAL_RESULT_PASS = "1";
    private static final String APPROVAL_RESULT_REJECT = "2";
    private static final int TRACE_MAX_ROWS_UPPER_BOUND = 5000;
    private static final int EXPORT_PROCESS_TRACE_MAX_ROWS = 2000;
    private static final int TRACE_SCOPE_IDS_BATCH_SIZE = 200;

    private final RpmProjectMapper projectMapper;
    private final RpmProjectStatusLogMapper statusLogMapper;
    private final RpmProjectApprovalMapper projectApprovalMapper;
    private final RpmBudgetExecutionMapper budgetExecutionMapper;
    private final RpmProjectBudgetMapper projectBudgetMapper;
    private final RpmProjectChangeMapper projectChangeMapper;
    private final RpmProjectStatusRequestMapper projectStatusRequestMapper;
    private final RpmProjectTerminateMapper projectTerminateMapper;
    private final RpmProjectAcceptanceMapper projectAcceptanceMapper;
    private final RpmAchievementMapper achievementMapper;
    private final RpmProjectMilestoneMapper milestoneMapper;
    private final RpmProjectFileMapper projectFileMapper;
    private final RpmProjectPeriodRecordMapper periodRecordMapper;
    private final RpmProjectDocTypeMapper projectDocTypeMapper;
    private final ObjectProvider<RpmProcessTraceWorkflowSupport> processTraceWorkflowSupportProvider;
    private final ObjectProvider<IRpmProjectService> projectQueryServiceProvider;

    private IRpmProjectService projectQuery() {
        return projectQueryServiceProvider.getObject();
    }

    @Override
    public List<RpmProjectStatusLogVo> listProjectStatusLogs(RpmProjectTraceQueryBo bo) {
        Long projectId = bo.getProjectId();
        ensureTraceReadable(projectId);
        List<RpmProjectStatusLog> list = statusLogMapper.selectList(
            Wrappers.<RpmProjectStatusLog>lambdaQuery()
                .eq(RpmProjectStatusLog::getProjectId, projectId)
                .eq(StringUtils.isNotBlank(bo.getChangeType()), RpmProjectStatusLog::getChangeType, bo.getChangeType())
                .eq(bo.getOperatorUserId() != null, RpmProjectStatusLog::getOperatorId, bo.getOperatorUserId())
                .ge(bo.getOperateTimeBegin() != null, RpmProjectStatusLog::getOperateTime, bo.getOperateTimeBegin())
                .le(bo.getOperateTimeEnd() != null, RpmProjectStatusLog::getOperateTime, bo.getOperateTimeEnd())
                .orderByDesc(RpmProjectStatusLog::getOperateTime));
        List<RpmProjectStatusLogVo> rows = list.stream().map(RpmProjectTraceServiceImpl::statusLogEntityToVo).toList();
        Integer maxRows = normalizeTraceMaxRows(bo.getMaxRows());
        if (maxRows != null && rows.size() > maxRows) {
            rows = rows.subList(0, maxRows);
        }
        return rows;
    }

    @Override
    public void exportProjectStatusLogs(RpmProjectTraceQueryBo bo, HttpServletResponse response) {
        Long projectId = bo.getProjectId();
        ensureTraceReadable(projectId);
        List<RpmProjectStatusLog> list = statusLogMapper.selectList(
            Wrappers.<RpmProjectStatusLog>lambdaQuery()
                .eq(RpmProjectStatusLog::getProjectId, projectId)
                .eq(StringUtils.isNotBlank(bo.getChangeType()), RpmProjectStatusLog::getChangeType, bo.getChangeType())
                .eq(bo.getOperatorUserId() != null, RpmProjectStatusLog::getOperatorId, bo.getOperatorUserId())
                .ge(bo.getOperateTimeBegin() != null, RpmProjectStatusLog::getOperateTime, bo.getOperateTimeBegin())
                .le(bo.getOperateTimeEnd() != null, RpmProjectStatusLog::getOperateTime, bo.getOperateTimeEnd())
                .orderByDesc(RpmProjectStatusLog::getOperateTime));
        Integer exportMaxRows = normalizeTraceMaxRows(bo.getMaxRows());
        if (exportMaxRows != null && list.size() > exportMaxRows) {
            list = new ArrayList<>(list.subList(0, exportMaxRows));
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        List<RpmProjectStatusLogExportVo> rows = new ArrayList<>(list.size());
        for (RpmProjectStatusLog e : list) {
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
    public List<RpmProjectProcessTraceVo> listProcessTrace(RpmProjectTraceQueryBo bo) {
        Long projectId = bo.getProjectId();
        List<Long> scopeIds = null;
        if (projectId != null) {
            ensureTraceReadable(projectId);
        } else {
            scopeIds = projectQuery().listProjectIdsForInResearchModuleRead();
            if (scopeIds.isEmpty()) {
                return List.of();
            }
        }
        List<RpmProjectStatusLog> logs = selectByProjectScope(projectId, scopeIds,
            pid -> statusLogMapper.selectList(buildStatusLogTraceQuery(bo).eq(RpmProjectStatusLog::getProjectId, pid)),
            ids -> statusLogMapper.selectList(buildStatusLogTraceQuery(bo).in(RpmProjectStatusLog::getProjectId, ids)));

        List<RpmProjectApproval> approvals = selectByProjectScope(projectId, scopeIds,
            pid -> projectApprovalMapper.selectList(buildApprovalTraceQuery().eq(RpmProjectApproval::getProjectId, pid)),
            ids -> projectApprovalMapper.selectList(buildApprovalTraceQuery().in(RpmProjectApproval::getProjectId, ids)));

        List<RpmProjectProcessTraceVo> merged = new ArrayList<>(logs.size() + approvals.size());
        for (RpmProjectStatusLog log : logs) {
            merged.add(toTraceFromStatusLog(log));
        }
        for (RpmProjectApproval approval : approvals) {
            merged.add(toApprovalTrace(approval));
        }
        merged.addAll(collectPeriodRecordTraces(projectId, scopeIds));
        merged.addAll(collectProjectFileTraces(projectId, scopeIds));
        merged.addAll(collectAchievementTraces(projectId, scopeIds));
        merged.addAll(collectBudgetExecutionTraces(projectId, scopeIds));
        merged.addAll(collectMilestoneTraces(projectId, scopeIds));
        merged.addAll(collectStatusRequestTraces(projectId, scopeIds));
        merged.addAll(collectChangeRequestTraces(projectId, scopeIds));
        merged.addAll(collectTerminateRequestTraces(projectId, scopeIds));
        merged.addAll(collectAcceptanceReviewTraces(projectId, scopeIds));
        merged.addAll(collectBudgetRevisionTraces(projectId, scopeIds));
        RpmProcessTraceWorkflowSupport workflowSupport = processTraceWorkflowSupportProvider.getIfAvailable();
        if (workflowSupport != null) {
            Map<Long, Long> instanceToProject = collectFlowInstanceIdsForTrace(projectId, scopeIds);
            merged.addAll(workflowSupport.listWorkflowTraces(instanceToProject));
        }
        merged.sort(Comparator
            .comparing(RpmProjectProcessTraceVo::getOccurTime, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(RpmProjectProcessTraceVo::getRefId, Comparator.nullsLast(Comparator.reverseOrder())));
        if (StringUtils.isNotBlank(bo.getTraceType())) {
            merged = merged.stream()
                .filter(item -> bo.getTraceType().equals(item.getTraceType()))
                .toList();
        }
        if (bo.getOperatorUserId() != null) {
            Long uid = bo.getOperatorUserId();
            merged = merged.stream()
                .filter(item -> Objects.equals(uid, item.getOperatorUserId()))
                .toList();
        }
        if (bo.getOperateTimeBegin() != null) {
            Date begin = bo.getOperateTimeBegin();
            merged = merged.stream()
                .filter(item -> item.getOccurTime() != null && !item.getOccurTime().before(begin))
                .toList();
        }
        if (bo.getOperateTimeEnd() != null) {
            Date end = bo.getOperateTimeEnd();
            merged = merged.stream()
                .filter(item -> item.getOccurTime() != null && !item.getOccurTime().after(end))
                .toList();
        }
        Integer maxRows = normalizeTraceMaxRows(bo.getMaxRows());
        if (maxRows != null && merged.size() > maxRows) {
            merged = merged.subList(0, maxRows);
        }
        fillProcessTraceProjectInfo(merged);
        return merged;
    }

    private Map<Long, Long> collectFlowInstanceIdsForTrace(Long projectId, List<Long> scopeIds) {
        Map<Long, Long> instanceToProject = new LinkedHashMap<>();
        if (projectId != null) {
            putFlowInstance(instanceToProject, projectMapper.selectById(projectId));
            projectStatusRequestMapper.selectList(
                    Wrappers.<RpmProjectStatusRequest>lambdaQuery()
                        .eq(RpmProjectStatusRequest::getProjectId, projectId)
                        .isNotNull(RpmProjectStatusRequest::getFlowInstanceId))
                .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), projectId));
            projectChangeMapper.selectList(
                    Wrappers.<RpmProjectChange>lambdaQuery()
                        .eq(RpmProjectChange::getProjectId, projectId)
                        .isNotNull(RpmProjectChange::getFlowInstanceId))
                .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), projectId));
            projectApprovalMapper.selectList(
                    Wrappers.<RpmProjectApproval>lambdaQuery()
                        .eq(RpmProjectApproval::getProjectId, projectId)
                        .isNotNull(RpmProjectApproval::getFlowInstanceId))
                .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), projectId));
            projectTerminateMapper.selectList(
                    Wrappers.<RpmProjectTerminate>lambdaQuery()
                        .eq(RpmProjectTerminate::getProjectId, projectId)
                        .isNotNull(RpmProjectTerminate::getFlowInstanceId))
                .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), projectId));
            projectAcceptanceMapper.selectList(
                    Wrappers.<RpmProjectAcceptance>lambdaQuery()
                        .eq(RpmProjectAcceptance::getProjectId, projectId)
                        .isNotNull(RpmProjectAcceptance::getFlowInstanceId))
                .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), projectId));
        } else if (scopeIds != null && !scopeIds.isEmpty()) {
            forEachScopeIdBatch(scopeIds, batch -> {
                projectMapper.selectList(
                        Wrappers.<RpmProject>lambdaQuery()
                            .in(RpmProject::getProjectId, batch)
                            .isNotNull(RpmProject::getFlowInstanceId))
                    .forEach(row -> putFlowInstance(instanceToProject, row));
                projectStatusRequestMapper.selectList(
                        Wrappers.<RpmProjectStatusRequest>lambdaQuery()
                            .in(RpmProjectStatusRequest::getProjectId, batch)
                            .isNotNull(RpmProjectStatusRequest::getFlowInstanceId))
                    .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), row.getProjectId()));
                projectChangeMapper.selectList(
                        Wrappers.<RpmProjectChange>lambdaQuery()
                            .in(RpmProjectChange::getProjectId, batch)
                            .isNotNull(RpmProjectChange::getFlowInstanceId))
                    .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), row.getProjectId()));
                projectApprovalMapper.selectList(
                        Wrappers.<RpmProjectApproval>lambdaQuery()
                            .in(RpmProjectApproval::getProjectId, batch)
                            .isNotNull(RpmProjectApproval::getFlowInstanceId))
                    .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), row.getProjectId()));
                projectTerminateMapper.selectList(
                        Wrappers.<RpmProjectTerminate>lambdaQuery()
                            .in(RpmProjectTerminate::getProjectId, batch)
                            .isNotNull(RpmProjectTerminate::getFlowInstanceId))
                    .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), row.getProjectId()));
                projectAcceptanceMapper.selectList(
                        Wrappers.<RpmProjectAcceptance>lambdaQuery()
                            .in(RpmProjectAcceptance::getProjectId, batch)
                            .isNotNull(RpmProjectAcceptance::getFlowInstanceId))
                    .forEach(row -> putFlowInstanceId(instanceToProject, row.getFlowInstanceId(), row.getProjectId()));
            });
        }
        return instanceToProject;
    }

    private static void putFlowInstance(Map<Long, Long> map, RpmProject project) {
        if (project == null) {
            return;
        }
        putFlowInstanceId(map, project.getFlowInstanceId(), project.getProjectId());
    }

    private static void putFlowInstanceId(Map<Long, Long> map, Long instanceId, Long projectId) {
        if (instanceId == null || projectId == null) {
            return;
        }
        map.putIfAbsent(instanceId, projectId);
    }

    private void fillProcessTraceProjectInfo(List<RpmProjectProcessTraceVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectProcessTraceVo::getProjectId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return;
        }
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = new HashMap<>(projects.size() * 2);
        for (RpmProjectVo p : projects) {
            if (p.getProjectId() != null) {
                map.put(p.getProjectId(), p);
            }
        }
        for (RpmProjectProcessTraceVo vo : rows) {
            if (vo.getProjectId() == null) {
                continue;
            }
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectNo(p.getProjectNo());
                vo.setProjectName(p.getProjectName());
            }
        }
    }

    private static Integer normalizeTraceMaxRows(Integer maxRows) {
        if (maxRows == null) {
            return null;
        }
        if (maxRows <= 0) {
            return null;
        }
        return Math.min(maxRows, TRACE_MAX_ROWS_UPPER_BOUND);
    }

    private LambdaQueryWrapper<RpmProjectStatusLog> buildStatusLogTraceQuery(RpmProjectTraceQueryBo bo) {
        return Wrappers.<RpmProjectStatusLog>lambdaQuery()
            .eq(StringUtils.isNotBlank(bo.getChangeType()), RpmProjectStatusLog::getChangeType, bo.getChangeType())
            .eq(bo.getOperatorUserId() != null, RpmProjectStatusLog::getOperatorId, bo.getOperatorUserId())
            .ge(bo.getOperateTimeBegin() != null, RpmProjectStatusLog::getOperateTime, bo.getOperateTimeBegin())
            .le(bo.getOperateTimeEnd() != null, RpmProjectStatusLog::getOperateTime, bo.getOperateTimeEnd());
    }

    private LambdaQueryWrapper<RpmProjectApproval> buildApprovalTraceQuery() {
        return Wrappers.<RpmProjectApproval>lambdaQuery()
            .in(RpmProjectApproval::getApprovalStage, APPROVAL_STAGE_PRE, APPROVAL_STAGE_FORMAL);
    }

    /**
     * 单项目或 scopeIds 范围查询；scopeIds 超过 {@link #TRACE_SCOPE_IDS_BATCH_SIZE} 时分批执行后合并。
     */
    private <T> List<T> selectByProjectScope(
        Long projectId,
        List<Long> scopeIds,
        LongFunction<List<T>> singleProjectQuery,
        Function<List<Long>, List<T>> scopeIdsQuery) {
        if (projectId != null) {
            return singleProjectQuery.apply(projectId);
        }
        if (scopeIds == null || scopeIds.isEmpty()) {
            return List.of();
        }
        if (scopeIds.size() <= TRACE_SCOPE_IDS_BATCH_SIZE) {
            return scopeIdsQuery.apply(scopeIds);
        }
        List<T> merged = new ArrayList<>();
        forEachScopeIdBatch(scopeIds, batch -> merged.addAll(scopeIdsQuery.apply(batch)));
        return merged;
    }

    private void forEachScopeIdBatch(List<Long> scopeIds, java.util.function.Consumer<List<Long>> batchConsumer) {
        if (scopeIds == null || scopeIds.isEmpty()) {
            return;
        }
        if (scopeIds.size() <= TRACE_SCOPE_IDS_BATCH_SIZE) {
            batchConsumer.accept(scopeIds);
            return;
        }
        for (int i = 0; i < scopeIds.size(); i += TRACE_SCOPE_IDS_BATCH_SIZE) {
            batchConsumer.accept(scopeIds.subList(i, Math.min(i + TRACE_SCOPE_IDS_BATCH_SIZE, scopeIds.size())));
        }
    }

    @Override
    public void exportProcessTrace(RpmProjectTraceQueryBo bo, HttpServletResponse response) {
        // 导出强制封顶：listProcessTrace 默认 maxRows=null 时不截断，跨年聚合可能数千行，直接落 Excel 易 OOM
        Integer userMax = bo.getMaxRows();
        if (userMax == null || userMax <= 0 || userMax > EXPORT_PROCESS_TRACE_MAX_ROWS) {
            bo.setMaxRows(EXPORT_PROCESS_TRACE_MAX_ROWS);
        }
        List<RpmProjectProcessTraceVo> traces = listProcessTrace(bo);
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

    private static String traceTypeExportLabel(String traceType) {
        if (StringUtils.isBlank(traceType)) {
            return "";
        }
        return switch (traceType) {
            case TRACE_TYPE_STATUS_LOG -> "变更履历";
            case TRACE_TYPE_APPROVAL -> "审批留痕";
            case "WORKFLOW_TASK" -> "流程节点";
            case TRACE_TYPE_PERIOD_RECORD -> "阶段/月度填报";
            case TRACE_TYPE_PROJECT_FILE -> "项目材料";
            case TRACE_TYPE_ACHIEVEMENT -> "成果登记";
            case TRACE_TYPE_BUDGET_EXEC -> "预算执行";
            case TRACE_TYPE_MILESTONE -> "里程碑";
            case TRACE_TYPE_STATUS_REQUEST -> "状态变更申请";
            case TRACE_TYPE_CHANGE_REQUEST -> "变动/归集申请";
            case TRACE_TYPE_TERMINATE_REQUEST -> "项目终止";
            case TRACE_TYPE_ACCEPTANCE_REVIEW -> "验收评审";
            case TRACE_TYPE_BUDGET_REVISION -> "预算变更修订";
            case TRACE_TYPE_ARCHIVE -> "归档/补全";
            case TRACE_TYPE_CLOSURE_APPLY -> "结题完结";
            case TRACE_TYPE_TERMINATE_RESTORE -> "终止恢复在研";
            case TRACE_TYPE_TERMINATE_EFFECT -> "终止生效";
            default -> traceType;
        };
    }

    private void ensureTraceReadable(Long projectId) {
        RpmProject project = projectMapper.selectById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        projectQuery().ensureInProgressOrCompleted(projectId);
    }

    private static RpmProjectProcessTraceVo toStatusLogTrace(RpmProjectStatusLog log) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_STATUS_LOG);
        vo.setProjectId(log.getProjectId());
        vo.setRefId(log.getLogId());
        vo.setOccurTime(log.getOperateTime());
        String type = StringUtils.blankToDefault(log.getChangeType(), "变更");
        vo.setTitle(StringUtils.isNotBlank(log.getFieldCode()) ? type + " · " + log.getFieldCode() : type);
        StringBuilder sb = new StringBuilder();
        if (StringUtils.isNotBlank(log.getBeforeValue()) || StringUtils.isNotBlank(log.getAfterValue())) {
            sb.append(StringUtils.blankToDefault(log.getBeforeValue(), "（空）"))
                .append(" → ")
                .append(StringUtils.blankToDefault(log.getAfterValue(), "（空）"));
        }
        if (StringUtils.isNotBlank(log.getChangeReason())) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(log.getChangeReason());
        }
        vo.setSummary(sb.length() > 0 ? sb.toString() : null);
        vo.setOperatorUserId(log.getOperatorId());
        return vo;
    }

    private static RpmProjectProcessTraceVo toApprovalTrace(RpmProjectApproval approval) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_APPROVAL);
        vo.setProjectId(approval.getProjectId());
        vo.setRefId(approval.getApprovalId());
        vo.setOccurTime(approval.getApprovalTime());
        String title = StringUtils.isNotBlank(approval.getApprovalTitle())
            ? approval.getApprovalTitle()
            : defaultApprovalTitle(approval.getApprovalStage());
        if (StringUtils.isNotBlank(approval.getNodeCode())) {
            title = title + " · " + approval.getNodeCode();
        }
        vo.setTitle(title);
        StringBuilder sb = new StringBuilder();
        sb.append("结果：").append(approvalResultLabel(approval.getApprovalResult()));
        if (StringUtils.isNotBlank(approval.getApprovalOpinion())) {
            sb.append("；意见：").append(approval.getApprovalOpinion());
        }
        vo.setSummary(sb.toString());
        vo.setOperatorUserId(approval.getApproverUserId());
        vo.setFlowInstanceId(approval.getFlowInstanceId());
        return vo;
    }

    private List<RpmProjectProcessTraceVo> collectPeriodRecordTraces(Long projectId, List<Long> scopeIds) {
        List<RpmProjectPeriodRecord> rows = selectByProjectScope(projectId, scopeIds,
            pid -> periodRecordMapper.selectList(Wrappers.<RpmProjectPeriodRecord>lambdaQuery().eq(RpmProjectPeriodRecord::getProjectId, pid)),
            ids -> periodRecordMapper.selectList(Wrappers.<RpmProjectPeriodRecord>lambdaQuery().in(RpmProjectPeriodRecord::getProjectId, ids)));
        return rows.stream().map(this::toPeriodRecordTrace).toList();
    }

    private List<RpmProjectProcessTraceVo> collectProjectFileTraces(Long projectId, List<Long> scopeIds) {
        List<RpmProjectFile> files = selectByProjectScope(projectId, scopeIds,
            pid -> projectFileMapper.selectList(Wrappers.<RpmProjectFile>lambdaQuery().eq(RpmProjectFile::getProjectId, pid)),
            ids -> projectFileMapper.selectList(Wrappers.<RpmProjectFile>lambdaQuery().in(RpmProjectFile::getProjectId, ids)));
        if (files.isEmpty()) {
            return List.of();
        }
        Map<Long, String> docTypeNames = resolveDocTypeNames(files);
        return files.stream().map(f -> toProjectFileTrace(f, docTypeNames)).toList();
    }

    private Map<Long, String> resolveDocTypeNames(List<RpmProjectFile> files) {
        List<Long> typeIds = files.stream().map(RpmProjectFile::getDocTypeId).filter(Objects::nonNull).distinct().toList();
        if (typeIds.isEmpty()) {
            return Map.of();
        }
        return projectDocTypeMapper.selectBatchIds(typeIds).stream()
            .filter(t -> t.getDocTypeId() != null)
            .collect(Collectors.toMap(RpmProjectDocType::getDocTypeId, t -> StringUtils.blankToDefault(t.getTypeName(), t.getTypeCode()), (a, b) -> a));
    }

    private List<RpmProjectProcessTraceVo> collectAchievementTraces(Long projectId, List<Long> scopeIds) {
        List<RpmAchievement> rows = selectByProjectScope(projectId, scopeIds,
            pid -> achievementMapper.selectList(Wrappers.<RpmAchievement>lambdaQuery().eq(RpmAchievement::getProjectId, pid)),
            ids -> achievementMapper.selectList(Wrappers.<RpmAchievement>lambdaQuery().in(RpmAchievement::getProjectId, ids)));
        return rows.stream().map(this::toAchievementTrace).toList();
    }

    private List<RpmProjectProcessTraceVo> collectBudgetExecutionTraces(Long projectId, List<Long> scopeIds) {
        List<RpmBudgetExecution> rows = selectByProjectScope(projectId, scopeIds,
            pid -> budgetExecutionMapper.selectList(Wrappers.<RpmBudgetExecution>lambdaQuery().eq(RpmBudgetExecution::getProjectId, pid)),
            ids -> budgetExecutionMapper.selectList(Wrappers.<RpmBudgetExecution>lambdaQuery().in(RpmBudgetExecution::getProjectId, ids)));
        return rows.stream().map(this::toBudgetExecutionTrace).toList();
    }

    private List<RpmProjectProcessTraceVo> collectMilestoneTraces(Long projectId, List<Long> scopeIds) {
        List<RpmProjectMilestone> rows = selectByProjectScope(projectId, scopeIds,
            pid -> milestoneMapper.selectList(Wrappers.<RpmProjectMilestone>lambdaQuery().eq(RpmProjectMilestone::getProjectId, pid)),
            ids -> milestoneMapper.selectList(Wrappers.<RpmProjectMilestone>lambdaQuery().in(RpmProjectMilestone::getProjectId, ids)));
        List<RpmProjectProcessTraceVo> traces = new ArrayList<>();
        for (RpmProjectMilestone row : rows) {
            if (row.getCreateTime() != null) {
                traces.add(toMilestoneCreateTrace(row));
            }
            if ("2".equals(row.getMilestoneStatus())) {
                traces.add(toMilestoneCompleteTrace(row));
            }
        }
        return traces;
    }

    private RpmProjectProcessTraceVo toPeriodRecordTrace(RpmProjectPeriodRecord row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_PERIOD_RECORD);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getRecordId());
        vo.setOccurTime(row.getCreateTime() != null ? row.getCreateTime() : row.getReportDate());
        vo.setOperatorUserId(row.getCreateBy());
        if ("PHASE".equalsIgnoreCase(row.getRecordMode())) {
            vo.setTitle("阶段填报 · " + StringUtils.blankToDefault(row.getPhaseName(), "未命名阶段"));
        } else {
            vo.setTitle("月度填报 · " + StringUtils.blankToDefault(row.getBizYearMonth(), "-"));
        }
        vo.setSummary(StringUtils.blankToDefault(row.getProgressSummary(), row.getRemark()));
        return vo;
    }

    private RpmProjectProcessTraceVo toProjectFileTrace(RpmProjectFile row, Map<Long, String> docTypeNames) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_PROJECT_FILE);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getFileId());
        vo.setOccurTime(row.getCreateTime());
        vo.setOperatorUserId(row.getCreateBy());
        String typeLabel = row.getDocTypeId() != null ? docTypeNames.getOrDefault(row.getDocTypeId(), "材料") : "材料";
        vo.setTitle("上传项目材料 · " + typeLabel);
        vo.setSummary(StringUtils.blankToDefault(row.getFileName(), row.getRemark()));
        return vo;
    }

    private RpmProjectProcessTraceVo toAchievementTrace(RpmAchievement row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_ACHIEVEMENT);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getAchievementId());
        vo.setOccurTime(row.getCreateTime() != null ? row.getCreateTime() : row.getPublishDate());
        vo.setOperatorUserId(row.getCreateBy());
        vo.setTitle("登记成果 · " + StringUtils.blankToDefault(row.getAchvTitle(), row.getAchvType()));
        StringBuilder sb = new StringBuilder();
        if (StringUtils.isNotBlank(row.getAchvType())) {
            sb.append("类型：").append(row.getAchvType());
        }
        if (StringUtils.isNotBlank(row.getAchvNo())) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append("编号：").append(row.getAchvNo());
        }
        vo.setSummary(sb.length() > 0 ? sb.toString() : row.getRemark());
        return vo;
    }

    private RpmProjectProcessTraceVo toBudgetExecutionTrace(RpmBudgetExecution row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_BUDGET_EXEC);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getExecutionId());
        vo.setOccurTime(row.getCreateTime() != null ? row.getCreateTime() : row.getOccurDate());
        vo.setOperatorUserId(row.getCreateBy());
        vo.setTitle("登记预算执行");
        StringBuilder sb = new StringBuilder();
        if (row.getAmount() != null) {
            sb.append("金额：").append(row.getAmount());
        }
        if (row.getOccurDate() != null) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append("发生日：").append(new java.text.SimpleDateFormat("yyyy-MM-dd").format(row.getOccurDate()));
        }
        if (StringUtils.isNotBlank(row.getSummary())) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(row.getSummary());
        }
        vo.setSummary(sb.length() > 0 ? sb.toString() : row.getVoucherNo());
        return vo;
    }

    private RpmProjectProcessTraceVo toMilestoneCreateTrace(RpmProjectMilestone row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_MILESTONE);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getMilestoneId());
        vo.setOccurTime(row.getCreateTime());
        vo.setOperatorUserId(row.getCreateBy());
        vo.setTitle("登记里程碑 · " + StringUtils.blankToDefault(row.getMilestoneName(), "未命名"));
        vo.setSummary(milestoneTraceSummary(row, false));
        return vo;
    }

    private RpmProjectProcessTraceVo toMilestoneCompleteTrace(RpmProjectMilestone row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_MILESTONE);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getMilestoneId());
        Date occur = row.getActualDate() != null ? row.getActualDate() : row.getUpdateTime();
        if (occur == null) {
            occur = row.getCreateTime();
        }
        vo.setOccurTime(occur);
        vo.setOperatorUserId(row.getUpdateBy() != null ? row.getUpdateBy() : row.getCreateBy());
        vo.setTitle("完成里程碑 · " + StringUtils.blankToDefault(row.getMilestoneName(), "未命名"));
        vo.setSummary(milestoneTraceSummary(row, true));
        return vo;
    }

    private static String milestoneTraceSummary(RpmProjectMilestone row, boolean completed) {
        StringBuilder sb = new StringBuilder();
        if (StringUtils.isNotBlank(row.getMilestoneType())) {
            sb.append("类型：").append(row.getMilestoneType());
        }
        if (StringUtils.isNotBlank(row.getReportPeriod())) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append("期次：").append(row.getReportPeriod());
        }
        if (completed && StringUtils.isNotBlank(row.getCompletionNote())) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(row.getCompletionNote());
        } else if (!completed && StringUtils.isNotBlank(row.getMilestoneDesc())) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(row.getMilestoneDesc());
        }
        return sb.length() > 0 ? sb.toString() : row.getRemark();
    }

    private List<RpmProjectProcessTraceVo> collectStatusRequestTraces(Long projectId, List<Long> scopeIds) {
        List<RpmProjectStatusRequest> rows = selectByProjectScope(projectId, scopeIds,
            pid -> projectStatusRequestMapper.selectList(Wrappers.<RpmProjectStatusRequest>lambdaQuery().eq(RpmProjectStatusRequest::getProjectId, pid)),
            ids -> projectStatusRequestMapper.selectList(Wrappers.<RpmProjectStatusRequest>lambdaQuery().in(RpmProjectStatusRequest::getProjectId, ids)));
        List<RpmProjectProcessTraceVo> traces = new ArrayList<>();
        for (RpmProjectStatusRequest row : rows) {
            if (row.getSubmitTime() != null) {
                traces.add(toStatusRequestSubmitTrace(row));
            }
            if (RpmProjectStatusRequestStatus.isFinished(row.getRequestStatus()) && row.getFinishTime() != null) {
                traces.add(toStatusRequestFinishTrace(row));
            }
        }
        return traces;
    }

    private List<RpmProjectProcessTraceVo> collectChangeRequestTraces(Long projectId, List<Long> scopeIds) {
        List<RpmProjectChange> rows = selectByProjectScope(projectId, scopeIds,
            pid -> projectChangeMapper.selectList(Wrappers.<RpmProjectChange>lambdaQuery()
                .eq(RpmProjectChange::getProjectId, pid)
                .ne(RpmProjectChange::getChangeStatus, RpmProjectChangeStatus.DRAFT)),
            ids -> projectChangeMapper.selectList(Wrappers.<RpmProjectChange>lambdaQuery()
                .in(RpmProjectChange::getProjectId, ids)
                .ne(RpmProjectChange::getChangeStatus, RpmProjectChangeStatus.DRAFT)));
        List<RpmProjectProcessTraceVo> traces = new ArrayList<>();
        for (RpmProjectChange row : rows) {
            if (row.getApplyTime() != null) {
                traces.add(toChangeRequestSubmitTrace(row));
            }
            if (RpmProjectChangeStatus.isFinished(row.getChangeStatus()) && row.getFinishTime() != null) {
                traces.add(toChangeRequestFinishTrace(row));
            }
        }
        return traces;
    }

    private List<RpmProjectProcessTraceVo> collectTerminateRequestTraces(Long projectId, List<Long> scopeIds) {
        List<RpmProjectTerminate> rows = selectByProjectScope(projectId, scopeIds,
            pid -> projectTerminateMapper.selectList(Wrappers.<RpmProjectTerminate>lambdaQuery().eq(RpmProjectTerminate::getProjectId, pid)),
            ids -> projectTerminateMapper.selectList(Wrappers.<RpmProjectTerminate>lambdaQuery().in(RpmProjectTerminate::getProjectId, ids)));
        List<RpmProjectProcessTraceVo> traces = new ArrayList<>();
        for (RpmProjectTerminate row : rows) {
            if (row.getSubmitTime() != null) {
                traces.add(toTerminateRequestSubmitTrace(row));
            }
            if ((RpmProjectTerminateStatus.APPROVED.equals(row.getTerminateStatus())
                || RpmProjectTerminateStatus.REJECTED.equals(row.getTerminateStatus()))
                && row.getFinishTime() != null) {
                traces.add(toTerminateRequestFinishTrace(row));
            }
        }
        return traces;
    }

    private List<RpmProjectProcessTraceVo> collectAcceptanceReviewTraces(Long projectId, List<Long> scopeIds) {
        List<RpmProjectAcceptance> rows = selectByProjectScope(projectId, scopeIds,
            pid -> projectAcceptanceMapper.selectList(Wrappers.<RpmProjectAcceptance>lambdaQuery().eq(RpmProjectAcceptance::getProjectId, pid)),
            ids -> projectAcceptanceMapper.selectList(Wrappers.<RpmProjectAcceptance>lambdaQuery().in(RpmProjectAcceptance::getProjectId, ids)));
        List<RpmProjectProcessTraceVo> traces = new ArrayList<>();
        for (RpmProjectAcceptance row : rows) {
            if (row.getSubmitTime() != null) {
                traces.add(toAcceptanceReviewSubmitTrace(row));
            }
            if (RpmProjectAcceptanceStatus.isFinished(row.getAcceptanceStatus()) && row.getFinishTime() != null) {
                traces.add(toAcceptanceReviewFinishTrace(row));
            }
        }
        return traces;
    }

    private List<RpmProjectProcessTraceVo> collectBudgetRevisionTraces(Long projectId, List<Long> scopeIds) {
        List<RpmProjectBudget> rows = selectByProjectScope(projectId, scopeIds,
            pid -> projectBudgetMapper.selectList(Wrappers.<RpmProjectBudget>lambdaQuery().eq(RpmProjectBudget::getProjectId, pid)),
            ids -> projectBudgetMapper.selectList(Wrappers.<RpmProjectBudget>lambdaQuery().in(RpmProjectBudget::getProjectId, ids)));
        List<RpmProjectProcessTraceVo> traces = new ArrayList<>();
        for (RpmProjectBudget row : rows) {
            if (row.getCreateTime() != null) {
                traces.add(toBudgetRevisionCreateTrace(row));
            }
            String status = row.getBudgetStatus();
            if (RpmBudgetVersionRules.STATUS_SUBMITTED.equals(status)
                || RpmBudgetVersionRules.STATUS_LOCKED.equals(status)
                || RpmBudgetVersionRules.STATUS_OBSOLETE.equals(status)) {
                traces.add(toBudgetRevisionSubmitTrace(row));
            }
            if (RpmBudgetVersionRules.STATUS_LOCKED.equals(status) && row.getLockTime() != null) {
                traces.add(toBudgetRevisionLockTrace(row));
            }
            if (RpmBudgetVersionRules.STATUS_OBSOLETE.equals(status) && row.getUpdateTime() != null) {
                traces.add(toBudgetRevisionObsoleteTrace(row));
            }
        }
        return traces;
    }

    private static RpmProjectProcessTraceVo toTraceFromStatusLog(RpmProjectStatusLog log) {
        if (isArchiveChangeType(log.getChangeType())) {
            return toArchiveTrace(log);
        }
        if (isClosureApplyLog(log)) {
            return toClosureApplyTrace(log);
        }
        if (isTerminateRestoreLog(log)) {
            return toTerminateRestoreTrace(log);
        }
        if (isTerminateEffectLog(log)) {
            return toTerminateEffectTrace(log);
        }
        return toStatusLogTrace(log);
    }

    private static boolean isClosureApplyLog(RpmProjectStatusLog log) {
        return CHANGE_TYPE_PROJECT_STATUS.equals(log.getChangeType())
            && FIELD_PROJECT_STATUS.equals(log.getFieldCode())
            && RpmProjectStatus.COMPLETED.equals(log.getAfterValue());
    }

    private static boolean isTerminateRestoreLog(RpmProjectStatusLog log) {
        if (!CHANGE_TYPE_PROJECT_STATUS.equals(log.getChangeType())
            || !FIELD_PROJECT_STATUS.equals(log.getFieldCode())) {
            return false;
        }
        return RpmProjectStatus.TERMINATED.equals(log.getBeforeValue()) && RpmProjectStatus.IN_PROGRESS.equals(log.getAfterValue());
    }

    private static boolean isTerminateEffectLog(RpmProjectStatusLog log) {
        if (!CHANGE_TYPE_PROJECT_STATUS.equals(log.getChangeType())
            || !FIELD_PROJECT_STATUS.equals(log.getFieldCode())) {
            return false;
        }
        return RpmProjectStatus.IN_PROGRESS.equals(log.getBeforeValue()) && RpmProjectStatus.TERMINATED.equals(log.getAfterValue());
    }

    private static RpmProjectProcessTraceVo toClosureApplyTrace(RpmProjectStatusLog log) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_CLOSURE_APPLY);
        vo.setProjectId(log.getProjectId());
        vo.setRefId(log.getLogId());
        vo.setOccurTime(log.getOperateTime());
        vo.setOperatorUserId(log.getOperatorId());
        vo.setTitle("在研项目结题完结");
        vo.setSummary(buildStatusTransitionSummary(log.getBeforeValue(), log.getAfterValue(), log.getChangeReason()));
        return vo;
    }

    private static RpmProjectProcessTraceVo toTerminateRestoreTrace(RpmProjectStatusLog log) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_TERMINATE_RESTORE);
        vo.setProjectId(log.getProjectId());
        vo.setRefId(log.getLogId());
        vo.setOccurTime(log.getOperateTime());
        vo.setOperatorUserId(log.getOperatorId());
        vo.setTitle("终止项目恢复在研");
        vo.setSummary(buildStatusTransitionSummary(log.getBeforeValue(), log.getAfterValue(), log.getChangeReason()));
        return vo;
    }

    private static RpmProjectProcessTraceVo toTerminateEffectTrace(RpmProjectStatusLog log) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_TERMINATE_EFFECT);
        vo.setProjectId(log.getProjectId());
        vo.setRefId(log.getLogId());
        vo.setOccurTime(log.getOperateTime());
        vo.setOperatorUserId(log.getOperatorId());
        vo.setTitle("项目终止生效");
        vo.setSummary(buildStatusTransitionSummary(log.getBeforeValue(), log.getAfterValue(), log.getChangeReason()));
        return vo;
    }

    private static boolean isArchiveChangeType(String changeType) {
        return RpmHistoricalArchiveConstants.CHANGE_TYPE_ARCHIVE_CONFIRM.equals(changeType)
            || RpmHistoricalArchiveConstants.CHANGE_TYPE_ARCHIVE_SUPPLEMENT.equals(changeType);
    }

    private static RpmProjectProcessTraceVo toArchiveTrace(RpmProjectStatusLog log) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_ARCHIVE);
        vo.setProjectId(log.getProjectId());
        vo.setRefId(log.getLogId());
        vo.setOccurTime(log.getOperateTime());
        vo.setOperatorUserId(log.getOperatorId());
        if (RpmHistoricalArchiveConstants.CHANGE_TYPE_ARCHIVE_CONFIRM.equals(log.getChangeType())) {
            vo.setTitle("历史项目确认归档");
        } else if (RpmHistoricalArchiveConstants.CHANGE_TYPE_ARCHIVE_SUPPLEMENT.equals(log.getChangeType())) {
            vo.setTitle("结题/归档资料补全确认");
        } else {
            vo.setTitle("归档操作");
        }
        StringBuilder sb = new StringBuilder();
        if (StringUtils.isNotBlank(log.getBeforeValue()) || StringUtils.isNotBlank(log.getAfterValue())) {
            sb.append(StringUtils.blankToDefault(log.getBeforeValue(), "（空）"))
                .append(" → ")
                .append(StringUtils.blankToDefault(log.getAfterValue(), "（空）"));
        }
        if (StringUtils.isNotBlank(log.getChangeReason())) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(log.getChangeReason());
        }
        vo.setSummary(sb.length() > 0 ? sb.toString() : null);
        return vo;
    }

    private RpmProjectProcessTraceVo toBudgetRevisionCreateTrace(RpmProjectBudget row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_BUDGET_REVISION);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getBudgetId());
        vo.setOccurTime(row.getCreateTime());
        vo.setOperatorUserId(row.getCreateBy());
        int version = row.getVersionNo() == null ? 1 : row.getVersionNo();
        if (version <= 1) {
            vo.setTitle("创建预算版本 v" + version);
        } else {
            vo.setTitle("发起预算变更修订 v" + version);
        }
        vo.setSummary(budgetRevisionSummary(row));
        return vo;
    }

    private RpmProjectProcessTraceVo toBudgetRevisionSubmitTrace(RpmProjectBudget row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_BUDGET_REVISION);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getBudgetId());
        vo.setOccurTime(row.getUpdateTime() != null ? row.getUpdateTime() : row.getCreateTime());
        vo.setOperatorUserId(row.getUpdateBy() != null ? row.getUpdateBy() : row.getCreateBy());
        vo.setTitle("提交预算版本 v" + budgetVersionLabel(row.getVersionNo()));
        vo.setSummary(budgetRevisionSummary(row));
        return vo;
    }

    private RpmProjectProcessTraceVo toBudgetRevisionLockTrace(RpmProjectBudget row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_BUDGET_REVISION);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getBudgetId());
        vo.setOccurTime(row.getLockTime());
        vo.setOperatorUserId(row.getUpdateBy() != null ? row.getUpdateBy() : row.getCreateBy());
        vo.setTitle("锁定预算版本 v" + budgetVersionLabel(row.getVersionNo()) + "（生效）");
        vo.setSummary(budgetRevisionSummary(row));
        return vo;
    }

    private RpmProjectProcessTraceVo toBudgetRevisionObsoleteTrace(RpmProjectBudget row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_BUDGET_REVISION);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getBudgetId());
        vo.setOccurTime(row.getUpdateTime());
        vo.setOperatorUserId(row.getUpdateBy() != null ? row.getUpdateBy() : row.getCreateBy());
        vo.setTitle("预算版本 v" + budgetVersionLabel(row.getVersionNo()) + " 已作废");
        vo.setSummary(budgetRevisionSummary(row));
        return vo;
    }

    private static String budgetVersionLabel(Integer versionNo) {
        return versionNo == null ? "1" : String.valueOf(versionNo);
    }

    private static String budgetRevisionSummary(RpmProjectBudget row) {
        StringBuilder sb = new StringBuilder();
        if (StringUtils.isNotBlank(row.getBudgetName())) {
            sb.append(row.getBudgetName());
        }
        if (row.getTotalAmount() != null) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append("总额：").append(row.getTotalAmount());
        }
        if (StringUtils.isNotBlank(row.getRemark())) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(row.getRemark());
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    private RpmProjectProcessTraceVo toStatusRequestSubmitTrace(RpmProjectStatusRequest row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_STATUS_REQUEST);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getRequestId());
        vo.setOccurTime(row.getSubmitTime());
        vo.setOperatorUserId(row.getSubmitUserId());
        vo.setTitle("提交状态变更申请");
        vo.setSummary(buildStatusTransitionSummary(row.getFromProjectStatus(), row.getToProjectStatus(), row.getApplyReason()));
        vo.setFlowInstanceId(row.getFlowInstanceId());
        return vo;
    }

    private RpmProjectProcessTraceVo toStatusRequestFinishTrace(RpmProjectStatusRequest row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_STATUS_REQUEST);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getRequestId());
        vo.setOccurTime(row.getFinishTime());
        vo.setOperatorUserId(row.getApproveUserId());
        vo.setTitle("状态变更审批 · " + requestFinishLabel(row.getRequestStatus()));
        vo.setSummary(appendRemark(buildStatusTransitionSummary(row.getFromProjectStatus(), row.getToProjectStatus(), null), row.getApproveRemark()));
        vo.setFlowInstanceId(row.getFlowInstanceId());
        return vo;
    }

    private RpmProjectProcessTraceVo toChangeRequestSubmitTrace(RpmProjectChange row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_CHANGE_REQUEST);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getChangeId());
        vo.setOccurTime(row.getApplyTime());
        vo.setOperatorUserId(row.getApplyUserId());
        vo.setTitle("提交" + changeKindLabel(row.getChangeKind()) + " · " + StringUtils.blankToDefault(row.getChangeTitle(), "未命名"));
        vo.setSummary(StringUtils.blankToDefault(row.getChangeContent(), row.getRemark()));
        vo.setFlowInstanceId(row.getFlowInstanceId());
        return vo;
    }

    private RpmProjectProcessTraceVo toChangeRequestFinishTrace(RpmProjectChange row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_CHANGE_REQUEST);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getChangeId());
        vo.setOccurTime(row.getFinishTime());
        vo.setOperatorUserId(row.getUpdateBy() != null ? row.getUpdateBy() : row.getApplyUserId());
        vo.setTitle(changeKindLabel(row.getChangeKind()) + "审批 · " + requestFinishLabel(row.getChangeStatus()));
        vo.setSummary(appendRemark(StringUtils.blankToDefault(row.getChangeTitle(), ""), row.getRemark()));
        vo.setFlowInstanceId(row.getFlowInstanceId());
        return vo;
    }

    private RpmProjectProcessTraceVo toTerminateRequestSubmitTrace(RpmProjectTerminate row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_TERMINATE_REQUEST);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getTerminateId());
        vo.setOccurTime(row.getSubmitTime());
        vo.setOperatorUserId(row.getSubmitUserId());
        vo.setTitle("提交项目终止申请");
        vo.setSummary(StringUtils.blankToDefault(row.getApplyReason(), row.getRemark()));
        vo.setFlowInstanceId(row.getFlowInstanceId());
        return vo;
    }

    private RpmProjectProcessTraceVo toTerminateRequestFinishTrace(RpmProjectTerminate row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_TERMINATE_REQUEST);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getTerminateId());
        vo.setOccurTime(row.getFinishTime());
        vo.setOperatorUserId(row.getApproveUserId());
        vo.setTitle("项目终止审批 · " + requestFinishLabel(row.getTerminateStatus()));
        vo.setSummary(appendRemark(null, row.getApproveRemark()));
        vo.setFlowInstanceId(row.getFlowInstanceId());
        return vo;
    }

    private RpmProjectProcessTraceVo toAcceptanceReviewSubmitTrace(RpmProjectAcceptance row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_ACCEPTANCE_REVIEW);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getAcceptanceId());
        vo.setOccurTime(row.getSubmitTime());
        vo.setOperatorUserId(row.getSubmitUserId());
        vo.setTitle("提交验收评审申请");
        vo.setSummary(StringUtils.blankToDefault(row.getApplyReason(), row.getRemark()));
        vo.setFlowInstanceId(row.getFlowInstanceId());
        return vo;
    }

    private RpmProjectProcessTraceVo toAcceptanceReviewFinishTrace(RpmProjectAcceptance row) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_ACCEPTANCE_REVIEW);
        vo.setProjectId(row.getProjectId());
        vo.setRefId(row.getAcceptanceId());
        vo.setOccurTime(row.getFinishTime());
        vo.setOperatorUserId(row.getApproveUserId());
        vo.setTitle("验收评审 · " + requestFinishLabel(row.getAcceptanceStatus()));
        vo.setSummary(appendRemark(null, row.getApproveRemark()));
        vo.setFlowInstanceId(row.getFlowInstanceId());
        return vo;
    }

    private static String buildStatusTransitionSummary(String fromStatus, String toStatus, String reason) {
        StringBuilder sb = new StringBuilder();
        if (StringUtils.isNotBlank(fromStatus) || StringUtils.isNotBlank(toStatus)) {
            sb.append(StringUtils.blankToDefault(fromStatus, "（空）"))
                .append(" → ")
                .append(StringUtils.blankToDefault(toStatus, "（空）"));
        }
        if (StringUtils.isNotBlank(reason)) {
            if (sb.length() > 0) {
                sb.append("；");
            }
            sb.append(reason);
        }
        return sb.length() > 0 ? sb.toString() : null;
    }

    private static String changeKindLabel(String changeKind) {
        if (RpmProjectChangeKind.isCollectionSubmit(changeKind)) {
            return "归集报批";
        }
        return "字段变更";
    }

    private static String requestFinishLabel(String status) {
        if (RpmProjectStatusRequestStatus.APPROVED.equals(status)
            || RpmProjectChangeStatus.APPROVED.equals(status)
            || RpmProjectTerminateStatus.APPROVED.equals(status)
            || RpmProjectAcceptanceStatus.APPROVED.equals(status)) {
            return "通过";
        }
        if (RpmProjectStatusRequestStatus.REJECTED.equals(status)
            || RpmProjectChangeStatus.REJECTED.equals(status)
            || RpmProjectTerminateStatus.REJECTED.equals(status)
            || RpmProjectAcceptanceStatus.REJECTED.equals(status)) {
            return "驳回";
        }
        return StringUtils.blankToDefault(status, "-");
    }

    private static String appendRemark(String base, String remark) {
        if (StringUtils.isBlank(remark)) {
            return base;
        }
        if (StringUtils.isBlank(base)) {
            return remark;
        }
        return base + "；审批意见：" + remark;
    }

    private static String defaultApprovalTitle(String stage) {
        if (APPROVAL_STAGE_PRE.equals(stage)) {
            return "预申报审批";
        }
        if (APPROVAL_STAGE_FORMAL.equals(stage)) {
            return "正式申报审批";
        }
        return "审批留痕";
    }

    private static String approvalResultLabel(String code) {
        if (APPROVAL_RESULT_PENDING.equals(code)) {
            return "待处理";
        }
        if (APPROVAL_RESULT_PASS.equals(code)) {
            return "通过";
        }
        if (APPROVAL_RESULT_REJECT.equals(code)) {
            return "驳回";
        }
        return StringUtils.blankToDefault(code, "-");
    }

    private static RpmProjectStatusLogVo statusLogEntityToVo(RpmProjectStatusLog e) {
        RpmProjectStatusLogVo vo = new RpmProjectStatusLogVo();
        vo.setLogId(e.getLogId());
        vo.setProjectId(e.getProjectId());
        vo.setChangeType(e.getChangeType());
        vo.setFieldCode(e.getFieldCode());
        vo.setBeforeValue(e.getBeforeValue());
        vo.setAfterValue(e.getAfterValue());
        vo.setChangeReason(e.getChangeReason());
        vo.setOperatorId(e.getOperatorId());
        vo.setOperateTime(e.getOperateTime());
        vo.setRemark(e.getRemark());
        return vo;
    }
}
