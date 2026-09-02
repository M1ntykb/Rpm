package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.domain.dto.StartProcessReturnDTO;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.RpmProjectClosure;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.RpmProjectTerminate;
import org.dromara.rpm.domain.constant.RpmProjectAcceptanceStatus;
import org.dromara.rpm.domain.constant.RpmProjectChangeKind;
import org.dromara.rpm.domain.constant.RpmProjectChangeStatus;
import org.dromara.rpm.domain.constant.RpmProjectClosureRequestStatus;
import org.dromara.rpm.domain.constant.RpmProjectStatusRequestStatus;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.domain.constant.RpmProjectTerminateStatus;
import org.dromara.rpm.handler.RpmProjectPreApplyWorkflowHandler;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.RpmProjectMember;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.domain.RpmProjectStatusLog;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectBo;
import org.dromara.rpm.domain.vo.RpmDashboardSummaryVo;
import org.dromara.rpm.domain.vo.RpmDashboardTodoVo;
import org.dromara.rpm.domain.vo.RpmDashboardTrendVo;
import org.dromara.rpm.domain.vo.RpmProjectManageOverviewVo;
import org.dromara.rpm.domain.vo.RpmProjectMemberVo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceExportVo;
import org.dromara.rpm.domain.vo.RpmProjectExportVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogExportVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectClosureMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.mapper.RpmProjectTerminateMapper;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmApprovalRoleSupport;
import org.dromara.rpm.service.support.RpmBudgetVersionRules;
import org.dromara.rpm.service.support.RpmHistoricalArchiveConstants;
import org.dromara.rpm.service.support.RpmHistoricalArchiveSupplementSessionStore;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmProjectGuardErrorMessages;
import org.dromara.rpm.service.support.RpmProjectCategoryPolicy;
import org.dromara.rpm.service.support.RpmProjectLifecycleErrorMessages;
import org.dromara.rpm.service.support.RpmProjectSpecialExtSupport;
import org.dromara.rpm.service.support.applyform.RpmApplyFormDataQualitySupport;
import org.dromara.rpm.service.support.RpmProjectNoGenerator;
import org.dromara.rpm.service.support.RpmProjectNoLocks;
import org.dromara.rpm.service.support.RpmProjectPartnerDeptIds;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmSysUserDeptMasterHelper;
import org.dromara.rpm.service.support.RpmProcessTraceWorkflowSupport;
import org.dromara.rpm.service.support.RpmProjectClosureWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowVariableSupport;
import org.springframework.beans.factory.ObjectProvider;
import org.dromara.rpm.service.support.RpmProjectStatusRequestTransitionRules;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpServletResponse;

import java.text.SimpleDateFormat;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.Objects;
import java.util.Set;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.Year;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;
import java.util.function.LongFunction;

/**
 * 科研项目（申报）服务实现
 */
@RequiredArgsConstructor
@Service
@Slf4j
@DS("slave")
public class RpmProjectServiceImpl implements IRpmProjectService {

    private static final String APPLY_DRAFT = "0";
    private static final String APPLY_PRE = "1";
    private static final String APPLY_FORMAL = "2";
    private static final String FLOW_CODE_PROJECT_APPROVAL = "rpm_project_approval";
    private static final String PROJECT_STATUS_CLOSING = "CLOSING";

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
    /**
     * 过程流痕导出条数上限：导出走 listProcessTrace（聚合 + 跨年累积），不传 maxRows 时强制封顶，避免大 Excel 内存溢出。
     */
    private static final int EXPORT_PROCESS_TRACE_MAX_ROWS = 2000;
    /** 过程流痕聚合视图 scopeIds 分批大小，避免单次 IN 列表过大导致 SQL 性能下降 */
    private static final int TRACE_SCOPE_IDS_BATCH_SIZE = 200;

    /**
     * 与 {@link #allowsInResearchBusinessRead(String)} 一致：可查在研业务读路径（里程碑列表等）的项目状态集合。
     */
    private static final Set<String> IN_RESEARCH_BUSINESS_READ_STATUSES = Set.of(
        "PREPARING", "APPROVING", "CHANGING", "IN_PROGRESS", "CLOSING", "COMPLETED", "CLOSED", "ARCHIVED",
        "SUSPENDED", "PENDING_ACCEPTANCE", "TERMINATED");

    /** 单机 project_no 生成串行锁，提取至 {@link RpmProjectNoLocks} 供多服务共用。 */
    private static final Object PROJECT_NO_GENERATE_LOCK = RpmProjectNoLocks.PROJECT_NO_GENERATE_LOCK;

    private static final String MEMBER_ROLE_DECL = "DECL";

    /**
     * 结题申请（submitComplete）前：项目材料中须至少各 1 份，与 {@code rpm_project_doc_type.type_code} 一致
     */
    private static final List<String> CLOSURE_REQUIRED_DOC_TYPE_CODES = List.of(
        "ACCEPT_MATERIAL_LIST",
        "TECH_NOVELTY_SEARCH"
    );

    /**
     * 正式申报（submitFormalApply）前材料：
     * <ul>
     *   <li>申报表：项目 {@code applyAttachmentOssIds} 非空</li>
     *   <li>项目材料：任务书、实施方案各至少 1 份（不再要求开题报告）</li>
     * </ul>
     * 历史数据可用 {@code APPLY_REPORT} 合并材料替代上述全部要求。
     */
    private static final List<String> FORMAL_APPLY_REQUIRED_DOC_TYPE_CODES = List.of(
        "TASK_BOOK",
        "IMPLEMENTATION_PLAN"
    );

    private static final String LEGACY_APPLY_REPORT_CODE = "APPLY_REPORT";

    private final RpmProjectMapper baseMapper;
    private final RpmApplyPlanMapper applyPlanMapper;
    private final RpmProjectStatusLogMapper statusLogMapper;
    private final RpmProjectStatusLogService projectStatusLogService;
    private final RpmProjectApprovalMapper projectApprovalMapper;
    private final RpmProjectApplyMapper projectApplyMapper;
    private final RpmBudgetExecutionMapper budgetExecutionMapper;
    private final RpmProjectBudgetMapper projectBudgetMapper;
    private final RpmProjectBudgetItemMapper projectBudgetItemMapper;
    private final RpmProjectClosureMapper projectClosureMapper;
    private final RpmProjectClosureRequestMapper projectClosureRequestMapper;
    private final RpmProjectClosureWorkflowSupport closureWorkflowSupport;
    private final RpmProjectChangeMapper projectChangeMapper;
    private final RpmProjectStatusRequestMapper projectStatusRequestMapper;
    private final RpmProjectTerminateMapper projectTerminateMapper;
    private final RpmProjectAcceptanceMapper projectAcceptanceMapper;
    private final RpmAchievementMapper achievementMapper;
    private final RpmProjectMilestoneMapper milestoneMapper;
    private final RpmProjectMemberMapper projectMemberMapper;
    private final RpmProjectFileMapper projectFileMapper;
    private final RpmProjectPeriodRecordMapper periodRecordMapper;
    private final RpmProjectDocTypeMapper projectDocTypeMapper;
    private final IRpmApplyValidationService applyValidationService;
    private final RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;
    private final RpmWorkflowVariableSupport workflowVariableSupport;
    private final RpmSlaveTransactionHelper slaveTransactionHelper;
    private final ObjectProvider<RpmProcessTraceWorkflowSupport> processTraceWorkflowSupportProvider;
    private final RpmHistoricalArchiveSupplementSessionStore supplementSessionStore;
    private final RpmSysUserDeptMasterHelper sysUserDeptMasterHelper;
    private final RpmProjectSpecialExtSupport specialExtSupport;
    private final RpmApplyFormDataQualitySupport applyFormDataQualitySupport;

    @Override
    public RpmProjectVo queryById(Long projectId) {
        RpmProjectVo vo = baseMapper.selectVoById(projectId);
        if (vo == null) {
            return null;
        }
        assertPersonalDraftAccessible(toProjectStub(vo));
        RpmProjectApply pa = projectApplyMapper.selectOne(
            Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getProjectId, projectId));
        if (pa != null) {
            vo.setPlanId(pa.getPlanId());
        }
        vo.setMemberList(loadMemberVos(projectId));
        vo.setEditable(isProjectOperatorEditable(toProjectStub(vo)));
        specialExtSupport.fillVo(vo);
        return vo;
    }

    @Override
    public RpmProjectManageOverviewVo getManageOverview(Long projectId) {
        RpmProject project = baseMapper.selectById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(project);
        RpmProjectManageOverviewVo vo = new RpmProjectManageOverviewVo();
        vo.setProjectId(projectId);

        long milestoneCount = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery().eq(RpmProjectMilestone::getProjectId, projectId));
        long milestoneCompletedCount = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery()
                .eq(RpmProjectMilestone::getProjectId, projectId)
                .eq(RpmProjectMilestone::getMilestoneStatus, "2"));
        vo.setMilestoneCount(milestoneCount);
        vo.setMilestoneCompletedCount(milestoneCompletedCount);

        List<RpmBudgetExecution> executions = budgetExecutionMapper.selectList(
            Wrappers.<RpmBudgetExecution>lambdaQuery().eq(RpmBudgetExecution::getProjectId, projectId));
        vo.setBudgetExecutionCount((long) executions.size());
        BigDecimal execTotal = BigDecimal.ZERO;
        for (RpmBudgetExecution execution : executions) {
            if (execution.getAmount() != null) {
                execTotal = execTotal.add(execution.getAmount());
            }
        }
        vo.setBudgetExecutionTotalAmount(execTotal);

        long achievementCount = achievementMapper.selectCount(
            Wrappers.<RpmAchievement>lambdaQuery().eq(RpmAchievement::getProjectId, projectId));
        vo.setAchievementCount(achievementCount);
        return vo;
    }

    @Override
    public Map<Long, RpmProjectManageOverviewVo> getManageOverviewBatch(Collection<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return Map.of();
        }
        List<RpmProject> projects = baseMapper.selectByIds(projectIds);
        if (projects == null || projects.isEmpty()) {
            return Map.of();
        }
        List<Long> validProjectIds = projects.stream()
            .filter(this::isPersonalDraftAccessible)
            .map(RpmProject::getProjectId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (validProjectIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, RpmProjectManageOverviewVo> result = new HashMap<>(validProjectIds.size());
        for (Long projectId : validProjectIds) {
            RpmProjectManageOverviewVo vo = new RpmProjectManageOverviewVo();
            vo.setProjectId(projectId);
            vo.setMilestoneCount(0L);
            vo.setMilestoneCompletedCount(0L);
            vo.setBudgetExecutionCount(0L);
            vo.setBudgetExecutionTotalAmount(BigDecimal.ZERO);
            vo.setAchievementCount(0L);
            result.put(projectId, vo);
        }

        List<RpmProjectMilestone> milestones = milestoneMapper.selectList(
            Wrappers.<RpmProjectMilestone>lambdaQuery().in(RpmProjectMilestone::getProjectId, validProjectIds));
        for (RpmProjectMilestone milestone : milestones) {
            RpmProjectManageOverviewVo vo = result.get(milestone.getProjectId());
            if (vo == null) {
                continue;
            }
            vo.setMilestoneCount((vo.getMilestoneCount() == null ? 0L : vo.getMilestoneCount()) + 1);
            if ("2".equals(milestone.getMilestoneStatus())) {
                vo.setMilestoneCompletedCount((vo.getMilestoneCompletedCount() == null ? 0L : vo.getMilestoneCompletedCount()) + 1);
            }
        }

        List<RpmBudgetExecution> executions = budgetExecutionMapper.selectList(
            Wrappers.<RpmBudgetExecution>lambdaQuery().in(RpmBudgetExecution::getProjectId, validProjectIds));
        for (RpmBudgetExecution execution : executions) {
            RpmProjectManageOverviewVo vo = result.get(execution.getProjectId());
            if (vo == null) {
                continue;
            }
            vo.setBudgetExecutionCount((vo.getBudgetExecutionCount() == null ? 0L : vo.getBudgetExecutionCount()) + 1);
            BigDecimal current = vo.getBudgetExecutionTotalAmount() == null ? BigDecimal.ZERO : vo.getBudgetExecutionTotalAmount();
            vo.setBudgetExecutionTotalAmount(current.add(execution.getAmount() == null ? BigDecimal.ZERO : execution.getAmount()));
        }

        List<RpmAchievement> achievements = achievementMapper.selectList(
            Wrappers.<RpmAchievement>lambdaQuery().in(RpmAchievement::getProjectId, validProjectIds));
        for (RpmAchievement achievement : achievements) {
            RpmProjectManageOverviewVo vo = result.get(achievement.getProjectId());
            if (vo == null) {
                continue;
            }
            vo.setAchievementCount((vo.getAchievementCount() == null ? 0L : vo.getAchievementCount()) + 1);
        }

        return result;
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
        List<RpmProjectStatusLogVo> rows = list.stream().map(RpmProjectServiceImpl::statusLogEntityToVo).toList();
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
            scopeIds = listProjectIdsForInResearchModuleRead();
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
            putFlowInstance(instanceToProject, baseMapper.selectById(projectId));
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
                baseMapper.selectList(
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
        List<RpmProjectVo> projects = baseMapper.selectVoByIds(ids);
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
        RpmProject project = baseMapper.selectById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        ensureInProgressOrCompleted(projectId);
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
            && "COMPLETED".equals(log.getAfterValue());
    }

    private static boolean isTerminateRestoreLog(RpmProjectStatusLog log) {
        if (!CHANGE_TYPE_PROJECT_STATUS.equals(log.getChangeType())
            || !FIELD_PROJECT_STATUS.equals(log.getFieldCode())) {
            return false;
        }
        return "TERMINATED".equals(log.getBeforeValue()) && "IN_PROGRESS".equals(log.getAfterValue());
    }

    private static boolean isTerminateEffectLog(RpmProjectStatusLog log) {
        if (!CHANGE_TYPE_PROJECT_STATUS.equals(log.getChangeType())
            || !FIELD_PROJECT_STATUS.equals(log.getFieldCode())) {
            return false;
        }
        return "IN_PROGRESS".equals(log.getBeforeValue()) && "TERMINATED".equals(log.getAfterValue());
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

    @Override
    public TableDataInfo<RpmProjectVo> queryPageList(RpmProjectBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<RpmProject> lqw = buildQueryWrapper(bo);
        Page<RpmProjectVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        List<RpmProjectVo> rows = page.getRecords();
        if (rows != null && !rows.isEmpty()) {
            for (RpmProjectVo vo : rows) {
                vo.setEditable(isProjectOperatorEditable(toProjectStub(vo)));
            }
        }
        return TableDataInfo.build(page);
    }

    @Override
    public List<RpmProjectVo> queryList(RpmProjectBo bo) {
        return baseMapper.selectVoList(buildQueryWrapper(bo));
    }

    @Override
    public void exportProjectList(RpmProjectBo bo, HttpServletResponse response) {
        List<RpmProjectVo> list = queryList(bo);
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

    /**
     * 与 {@link RpmProjectBo} 上 {@code @AutoMapper(target = RpmProject.class)} 对齐；无 {@code MapstructUtils} 静态依赖。
     */
    private static RpmProject projectFromBo(RpmProjectBo bo) {
        RpmProject p = new RpmProject();
        p.setProjectId(bo.getProjectId());
        p.setProjectNo(bo.getProjectNo());
        p.setProjectName(bo.getProjectName());
        p.setProjectCategory(bo.getProjectCategory());
        p.setProjectKind(bo.getProjectKind());
        p.setSubjectAttribute(bo.getSubjectAttribute());
        p.setApplyStatus(bo.getApplyStatus());
        p.setProjectStatus(bo.getProjectStatus());
        p.setLeaderUserId(bo.getLeaderUserId());
        p.setApplicantUserId(bo.getApplicantUserId());
        p.setApplicantName(bo.getApplicantName());
        p.setUndertakingDeptId(bo.getUndertakingDeptId());
        p.setReportingUnit(bo.getReportingUnit());
        p.setPlanStartDate(bo.getPlanStartDate());
        p.setPlanEndDate(bo.getPlanEndDate());
        p.setApplyFillDate(bo.getApplyFillDate());
        p.setActualStartDate(bo.getActualStartDate());
        p.setActualEndDate(bo.getActualEndDate());
        p.setResearchSummary(bo.getResearchSummary());
        p.setBackgroundNecessity(bo.getBackgroundNecessity());
        p.setResearchFoundation(bo.getResearchFoundation());
        p.setProgressPlan(bo.getProgressPlan());
        p.setExpectedTarget(bo.getExpectedTarget());
        p.setTechnicalRoute(bo.getTechnicalRoute());
        p.setInnovationPoints(bo.getInnovationPoints());
        p.setExpectedBenefits(bo.getExpectedBenefits());
        p.setKeywords(bo.getKeywords());
        p.setTotalBudgetAmount(bo.getTotalBudgetAmount());
        p.setAppliedBudgetAmount(bo.getAppliedBudgetAmount());
        p.setFlowInstanceId(bo.getFlowInstanceId());
        p.setPreApplyTime(bo.getPreApplyTime());
        p.setFormalApplyTime(bo.getFormalApplyTime());
        p.setApprovePassTime(bo.getApprovePassTime());
        p.setVersion(bo.getVersion());
        p.setRemark(bo.getRemark());
        p.setApplyAttachmentOssIds(bo.getApplyAttachmentOssIds());
        p.setEntrySource(bo.getEntrySource());
        p.setArchiveConfirmTime(bo.getArchiveConfirmTime());
        p.setArchiveConfirmBy(bo.getArchiveConfirmBy());
        p.setCreateDept(bo.getCreateDept());
        p.setCreateBy(bo.getCreateBy());
        p.setCreateTime(bo.getCreateTime());
        p.setUpdateBy(bo.getUpdateBy());
        p.setUpdateTime(bo.getUpdateTime());
        return p;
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

    private LambdaQueryWrapper<RpmProject> buildQueryWrapper(RpmProjectBo bo) {
        LambdaQueryWrapper<RpmProject> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getProjectNo()), RpmProject::getProjectNo, bo.getProjectNo());
        lqw.like(StringUtils.isNotBlank(bo.getProjectName()), RpmProject::getProjectName, bo.getProjectName());
        lqw.eq(StringUtils.isNotBlank(bo.getApplyStatusEq()), RpmProject::getApplyStatus, bo.getApplyStatusEq());
        lqw.ne(StringUtils.isNotBlank(bo.getApplyStatusNe()), RpmProject::getApplyStatus, bo.getApplyStatusNe());
        lqw.eq(StringUtils.isNotBlank(bo.getProjectCategory()), RpmProject::getProjectCategory, bo.getProjectCategory());
        if (StringUtils.isNotBlank(bo.getProjectKind())) {
            if (RpmProjectKind.STANDARD.equals(RpmProjectKind.normalize(bo.getProjectKind()))) {
                lqw.and(w -> w.eq(RpmProject::getProjectKind, RpmProjectKind.STANDARD)
                    .or().isNull(RpmProject::getProjectKind)
                    .or().eq(RpmProject::getProjectKind, ""));
            } else {
                lqw.eq(RpmProject::getProjectKind, RpmProjectKind.normalize(bo.getProjectKind()));
            }
        }
        lqw.eq(StringUtils.isNotBlank(bo.getSubjectAttribute()), RpmProject::getSubjectAttribute, bo.getSubjectAttribute());
        lqw.eq(bo.getUndertakingDeptId() != null, RpmProject::getUndertakingDeptId, bo.getUndertakingDeptId());
        lqw.eq(bo.getLeaderUserId() != null, RpmProject::getLeaderUserId, bo.getLeaderUserId());
        lqw.eq(StringUtils.isNotBlank(bo.getEntrySourceEq()), RpmProject::getEntrySource, bo.getEntrySourceEq());
        // 默认排除历史补录草稿（HISTORICAL_DRAFT），与列表/导出口径保持一致；
        // 调用方显式传 false 时才纳入。避免「列表看不到、导出却能看到」的数据分叉。
        if (bo.getExcludeHistoricalDraft() == null) {
            bo.setExcludeHistoricalDraft(true);
        }
        if (Boolean.TRUE.equals(bo.getExcludeHistoricalDraft())) {
            lqw.ne(RpmProject::getProjectStatus, RpmHistoricalArchiveConstants.STATUS_HISTORICAL_DRAFT);
        }
        // 个人申报草稿仅申报人（applicantUserId / createBy）可见；科研管理员/超管不受限
        appendPersonalDraftVisibilityFilter(lqw);
        lqw.ge(bo.getApprovePassTimeBegin() != null, RpmProject::getApprovePassTime, bo.getApprovePassTimeBegin());
        lqw.le(bo.getApprovePassTimeEnd() != null, RpmProject::getApprovePassTime, bo.getApprovePassTimeEnd());
        if (StringUtils.isNotBlank(bo.getProjectStatusIn())) {
            List<String> inList = java.util.Arrays.stream(bo.getProjectStatusIn().split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .toList();
            if (!inList.isEmpty()) {
                lqw.in(RpmProject::getProjectStatus, inList);
            }
            lqw.orderByDesc(RpmProject::getApprovePassTime);
            lqw.orderByDesc(RpmProject::getCreateTime);
        } else {
            lqw.eq(StringUtils.isNotBlank(bo.getProjectStatusEq()), RpmProject::getProjectStatus, bo.getProjectStatusEq());
            lqw.notIn(StringUtils.isBlank(bo.getProjectStatusEq()), RpmProject::getProjectStatus, "CLOSED", "ARCHIVED");
            lqw.orderByDesc(RpmProject::getCreateTime);
        }
        return lqw;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmProjectBo bo) {
        RpmProject add = projectFromBo(bo);
        normalizeDraftApplyFields(add);
        validEntityBeforeSave(add, true);
        // 安全：归属字段（数据权限过滤列）必须真实存在且一致，防伪造 leaderUserId/undertakingDeptId 污染归属与统计
        validateLeaderAndDept(add.getLeaderUserId(), add.getUndertakingDeptId());
        add.setApplyStatus(APPLY_DRAFT);
        if (StringUtils.isBlank(add.getProjectStatus())) {
            add.setProjectStatus("PREPARING");
        }
        if (add.getTotalBudgetAmount() == null) {
            add.setTotalBudgetAmount(java.math.BigDecimal.ZERO);
        }
        if (StringUtils.isBlank(add.getEntrySource())) {
            add.setEntrySource(RpmHistoricalArchiveConstants.ENTRY_SOURCE_SYSTEM);
        }
        // 禁止客户端伪造 createBy/createDept/申报人；交由 MetaObjectHandler 与当前登录人注入
        add.setCreateBy(null);
        add.setCreateDept(null);
        add.setCreateTime(null);
        add.setUpdateBy(null);
        add.setUpdateTime(null);
        add.setApplicantUserId(LoginHelper.getUserId());
        if (StringUtils.isBlank(add.getApplicantName())) {
            LoginUser loginUser = LoginHelper.getLoginUser();
            if (loginUser != null) {
                add.setApplicantName(loginUser.getNickname());
            }
        }
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setProjectId(add.getProjectId());
            saveOrUpdateProjectApply(bo.getProjectId(), bo.getPlanId());
            saveProjectMembers(bo.getProjectId(), bo.getMemberList());
            persistPartnerDeptIds(add.getProjectId(), add.getCreateDept(), add.getUndertakingDeptId(), bo.getMemberList());
            specialExtSupport.saveExt(add.getProjectId(), add.getProjectKind(), bo.getOpenExt(), bo.getCoopExt());
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmProjectBo bo) {
        RpmProject exist = baseMapper.selectByIdForUpdate(bo.getProjectId());
        if (exist == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(exist);
        assertEditable(exist);
        assertProjectOperator(exist);
        RpmProject update = projectFromBo(bo);
        if (APPLY_DRAFT.equals(exist.getApplyStatus())) {
            // 部分更新时前端可能不传负责人/部门；先回填再 normalize，避免被写成当前登录人
            if (update.getLeaderUserId() == null) {
                update.setLeaderUserId(exist.getLeaderUserId());
            }
            if (update.getUndertakingDeptId() == null) {
                update.setUndertakingDeptId(exist.getUndertakingDeptId());
            }
            if (StringUtils.isBlank(update.getProjectName())) {
                update.setProjectName(exist.getProjectName());
            }
            if (StringUtils.isBlank(update.getProjectCategory())) {
                update.setProjectCategory(exist.getProjectCategory());
            }
            if (StringUtils.isBlank(update.getProjectKind())) {
                update.setProjectKind(exist.getProjectKind());
            }
            normalizeDraftApplyFields(update);
        } else if (StringUtils.isBlank(update.getProjectKind())) {
            update.setProjectKind(exist.getProjectKind());
        }
        validEntityBeforeSave(update, false);
        validateLeaderAndDept(update.getLeaderUserId(), update.getUndertakingDeptId());
        update.setApplyStatus(exist.getApplyStatus());
        update.setProjectStatus(exist.getProjectStatus());
        update.setPreApplyTime(exist.getPreApplyTime());
        update.setFormalApplyTime(exist.getFormalApplyTime());
        update.setApprovePassTime(exist.getApprovePassTime());
        update.setFlowInstanceId(exist.getFlowInstanceId());
        update.setProjectNo(exist.getProjectNo());
        // 审计/归档字段不可由请求体回写（全局 updateStrategy=NOT_NULL 下非空即覆盖）
        update.setCreateBy(exist.getCreateBy());
        update.setCreateTime(exist.getCreateTime());
        update.setCreateDept(exist.getCreateDept());
        update.setApplicantUserId(exist.getApplicantUserId() != null ? exist.getApplicantUserId() : LoginHelper.getUserId());
        update.setApplicantName(StringUtils.blankToDefault(exist.getApplicantName(), update.getApplicantName()));
        update.setEntrySource(exist.getEntrySource());
        update.setArchiveConfirmTime(exist.getArchiveConfirmTime());
        update.setArchiveConfirmBy(exist.getArchiveConfirmBy());
        update.setProjectKind(exist.getProjectKind());
        boolean ok = baseMapper.updateById(update) > 0;
        if (ok) {
            if (bo.getPlanId() != null) {
                saveOrUpdateProjectApply(bo.getProjectId(), bo.getPlanId());
            }
            saveProjectMembers(bo.getProjectId(), bo.getMemberList());
            persistPartnerDeptIds(bo.getProjectId(), exist.getCreateDept(), update.getUndertakingDeptId(), bo.getMemberList());
            specialExtSupport.saveExt(bo.getProjectId(), exist.getProjectKind(), bo.getOpenExt(), bo.getCoopExt());
            RpmProject fresh = baseMapper.selectById(bo.getProjectId());
            if (fresh != null) {
                syncProjectLinkedDataScopeFields(fresh);
                applyFormDataQualitySupport.recordRevisions(fresh);
            }
        }
        return ok;
    }

    @Override
    public void refreshChildDataScopeForProject(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p != null) {
            syncProjectLinkedDataScopeFields(p);
        }
    }

    /**
     * 项目承担部门/负责人变更后，同步子表冗余字段，保证与 {@link RpmProjectMapper} 数据权限口径一致。
     */
    private void syncProjectLinkedDataScopeFields(RpmProject project) {
        if (project == null || project.getProjectId() == null) {
            return;
        }
        Long projectId = project.getProjectId();
        Long deptId = project.getUndertakingDeptId();
        Long leaderId = project.getLeaderUserId();
        projectBudgetMapper.update(null, Wrappers.<RpmProjectBudget>lambdaUpdate()
            .set(RpmProjectBudget::getUndertakingDeptId, deptId)
            .set(RpmProjectBudget::getLeaderUserId, leaderId)
            .eq(RpmProjectBudget::getProjectId, projectId));
        List<RpmProjectBudget> budgets = projectBudgetMapper.selectList(
            Wrappers.<RpmProjectBudget>lambdaQuery().eq(RpmProjectBudget::getProjectId, projectId));
        if (!budgets.isEmpty()) {
            List<Long> budgetIds = budgets.stream().map(RpmProjectBudget::getBudgetId).filter(java.util.Objects::nonNull).toList();
            if (!budgetIds.isEmpty()) {
                projectBudgetItemMapper.update(null, Wrappers.<RpmProjectBudgetItem>lambdaUpdate()
                    .set(RpmProjectBudgetItem::getUndertakingDeptId, deptId)
                    .set(RpmProjectBudgetItem::getLeaderUserId, leaderId)
                    .in(RpmProjectBudgetItem::getBudgetId, budgetIds));
            }
        }
        budgetExecutionMapper.update(null, Wrappers.<RpmBudgetExecution>lambdaUpdate()
            .set(RpmBudgetExecution::getUndertakingDeptId, deptId)
            .set(RpmBudgetExecution::getLeaderUserId, leaderId)
            .eq(RpmBudgetExecution::getProjectId, projectId));
        projectClosureMapper.update(null, Wrappers.<RpmProjectClosure>lambdaUpdate()
            .set(RpmProjectClosure::getUndertakingDeptId, deptId)
            .set(RpmProjectClosure::getLeaderUserId, leaderId)
            .eq(RpmProjectClosure::getProjectId, projectId));
        projectChangeMapper.update(null, Wrappers.<RpmProjectChange>lambdaUpdate()
            .set(RpmProjectChange::getUndertakingDeptId, deptId)
            .set(RpmProjectChange::getLeaderUserId, leaderId)
            .eq(RpmProjectChange::getProjectId, projectId));
        projectStatusRequestMapper.update(null, Wrappers.<RpmProjectStatusRequest>lambdaUpdate()
            .set(RpmProjectStatusRequest::getUndertakingDeptId, deptId)
            .set(RpmProjectStatusRequest::getLeaderUserId, leaderId)
            .eq(RpmProjectStatusRequest::getProjectId, projectId));
        projectApprovalMapper.update(null, Wrappers.<RpmProjectApproval>lambdaUpdate()
            .set(RpmProjectApproval::getUndertakingDeptId, deptId)
            .set(RpmProjectApproval::getLeaderUserId, leaderId)
            .eq(RpmProjectApproval::getProjectId, projectId));
    }

    private void saveProjectMembers(Long projectId, List<RpmProjectMemberBo> members) {
        projectMemberMapper.delete(Wrappers.<RpmProjectMember>lambdaQuery()
            .eq(RpmProjectMember::getProjectId, projectId)
            .eq(RpmProjectMember::getMemberRole, MEMBER_ROLE_DECL));
        if (members == null || members.isEmpty()) {
            return;
        }
        int sort = 0;
        for (RpmProjectMemberBo row : members) {
            if (isMemberRowEmpty(row)) {
                continue;
            }
            if (row.getDeptId() != null && !sysUserDeptMasterHelper.deptExists(row.getDeptId())) {
                throw RpmProjectLifecycleErrorMessages.memberDeptNotFound();
            }
            RpmProjectMember e = new RpmProjectMember();
            e.setProjectId(projectId);
            e.setMemberName(StringUtils.trim(row.getName()));
            e.setGender(StringUtils.trim(row.getGender()));
            e.setAge(row.getAge());
            e.setEducation(StringUtils.trim(row.getEducation()));
            e.setMajor(StringUtils.trim(row.getMajor()));
            e.setMemberTitle(StringUtils.trim(row.getTitle()));
            e.setMemberPosition(StringUtils.trim(row.getPosition()));
            e.setProjectRole(StringUtils.trim(row.getProjectRole()));
            e.setDeptId(row.getDeptId());
            e.setMemberRole(MEMBER_ROLE_DECL);
            e.setSortOrder(sort++);
            projectMemberMapper.insert(e);
        }
    }

    private void persistPartnerDeptIds(Long projectId, Long applicantDeptId, Long undertakingDeptId,
                                       List<RpmProjectMemberBo> members) {
        if (projectId == null) {
            return;
        }
        Long homeDept = applicantDeptId != null ? applicantDeptId : LoginHelper.getDeptId();
        String csv = RpmProjectPartnerDeptIds.join(homeDept, undertakingDeptId, members);
        baseMapper.update(null, Wrappers.<RpmProject>lambdaUpdate()
            .set(RpmProject::getPartnerDeptIds, csv)
            .eq(RpmProject::getProjectId, projectId));
    }

    private boolean isMemberRowEmpty(RpmProjectMemberBo row) {
        if (row == null) {
            return true;
        }
        if (row.getAge() != null || row.getDeptId() != null) {
            return false;
        }
        return StringUtils.isBlank(row.getName())
            && StringUtils.isBlank(row.getGender())
            && StringUtils.isBlank(row.getEducation())
            && StringUtils.isBlank(row.getMajor())
            && StringUtils.isBlank(row.getTitle())
            && StringUtils.isBlank(row.getPosition())
            && StringUtils.isBlank(row.getProjectRole());
    }

    private List<RpmProjectMemberVo> loadMemberVos(Long projectId) {
        List<RpmProjectMember> list = projectMemberMapper.selectList(
            Wrappers.<RpmProjectMember>lambdaQuery()
                .eq(RpmProjectMember::getProjectId, projectId)
                .eq(RpmProjectMember::getMemberRole, MEMBER_ROLE_DECL)
                .orderByAsc(RpmProjectMember::getSortOrder)
                .orderByAsc(RpmProjectMember::getMemberId));
        List<Long> deptIds = list.stream().map(RpmProjectMember::getDeptId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> deptNames = sysUserDeptMasterHelper.mapDeptNames(deptIds);
        List<RpmProjectMemberVo> vos = new ArrayList<>();
        for (RpmProjectMember m : list) {
            RpmProjectMemberVo v = new RpmProjectMemberVo();
            v.setMemberId(m.getMemberId());
            v.setName(m.getMemberName());
            v.setGender(m.getGender());
            v.setAge(m.getAge());
            v.setEducation(m.getEducation());
            v.setMajor(m.getMajor());
            v.setTitle(m.getMemberTitle());
            v.setPosition(m.getMemberPosition());
            v.setProjectRole(m.getProjectRole());
            v.setDeptId(m.getDeptId());
            v.setDeptName(m.getDeptId() == null ? null : deptNames.get(m.getDeptId()));
            vos.add(v);
        }
        return vos;
    }

    /**
     * 结题申请操作者校验：超管、科研管理员、部门负责人；或项目负责人/创建人（科研专员多为创建人）
     */
    private void assertClosureSubmitOperator(RpmProject p) {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && (roles.contains("rpm_admin") || roles.contains("rpm_manager"))) {
            return;
        }
        Long uid = loginUser.getUserId();
        if (Objects.equals(uid, p.getLeaderUserId()) || Objects.equals(uid, p.getCreateBy())) {
            return;
        }
        throw RpmProjectLifecycleErrorMessages.closureSubmitterForbidden();
    }

    /**
     * 正式申报前必传材料：申报表（申报附件）+ 任务书 + 实施方案；
     * 类型须在租户下已配置且各至少上传 1 个附件。历史 {@code APPLY_REPORT} 可整包替代。
     */
    private void assertFormalApplyRequiredProjectFiles(Long projectId, RpmProject p) {
        String tenantId = StringUtils.blankToDefault(p.getTenantId(), "000000");
        List<RpmProjectDocType> types = projectDocTypeMapper.selectList(
            Wrappers.<RpmProjectDocType>lambdaQuery()
                .eq(RpmProjectDocType::getTenantId, tenantId)
                .in(RpmProjectDocType::getTypeCode, concatFormalApplyDocCodes())
                .eq(RpmProjectDocType::getStatus, "0"));
        Map<String, RpmProjectDocType> byCode = new HashMap<>(types.size());
        for (RpmProjectDocType t : types) {
            byCode.putIfAbsent(t.getTypeCode(), t);
        }
        for (String code : FORMAL_APPLY_REQUIRED_DOC_TYPE_CODES) {
            if (!byCode.containsKey(code)) {
                throw RpmProjectLifecycleErrorMessages.formalApplyDocTypeMissing(code);
            }
        }
        long legacyCount = 0;
        RpmProjectDocType legacyType = byCode.get(LEGACY_APPLY_REPORT_CODE);
        if (legacyType != null) {
            legacyCount = projectFileMapper.selectCount(
                Wrappers.<RpmProjectFile>lambdaQuery()
                    .eq(RpmProjectFile::getProjectId, projectId)
                    .eq(RpmProjectFile::getDocTypeId, legacyType.getDocTypeId()));
        }
        if (legacyCount > 0) {
            return;
        }
        List<String> missing = new ArrayList<>(FORMAL_APPLY_REQUIRED_DOC_TYPE_CODES.size() + 1);
        if (StringUtils.isBlank(p.getApplyAttachmentOssIds())) {
            missing.add("申报表");
        }
        for (String code : FORMAL_APPLY_REQUIRED_DOC_TYPE_CODES) {
            RpmProjectDocType dt = byCode.get(code);
            long n = projectFileMapper.selectCount(
                Wrappers.<RpmProjectFile>lambdaQuery()
                    .eq(RpmProjectFile::getProjectId, projectId)
                    .eq(RpmProjectFile::getDocTypeId, dt.getDocTypeId()));
            if (n == 0) {
                // 任务书须带项目编号：提示文案与材料类型名区分
                if ("TASK_BOOK".equals(code)) {
                    missing.add("带项目编号的任务书");
                } else {
                    missing.add(StringUtils.blankToDefault(dt.getTypeName(), code));
                }
            }
        }
        if (!missing.isEmpty()) {
            throw RpmProjectLifecycleErrorMessages.formalApplyFilesMissing(String.join("、", missing));
        }
    }

    private static List<String> concatFormalApplyDocCodes() {
        List<String> codes = new ArrayList<>(FORMAL_APPLY_REQUIRED_DOC_TYPE_CODES.size() + 1);
        codes.addAll(FORMAL_APPLY_REQUIRED_DOC_TYPE_CODES);
        codes.add(LEGACY_APPLY_REPORT_CODE);
        return codes;
    }

    private void assertClosureRequiredProjectFiles(Long projectId, RpmProject p) {
        String tenantId = StringUtils.blankToDefault(p.getTenantId(), "000000");
        List<RpmProjectDocType> types = projectDocTypeMapper.selectList(
            Wrappers.<RpmProjectDocType>lambdaQuery()
                .eq(RpmProjectDocType::getTenantId, tenantId)
                .in(RpmProjectDocType::getTypeCode, CLOSURE_REQUIRED_DOC_TYPE_CODES)
                .eq(RpmProjectDocType::getStatus, "0"));
        Map<String, RpmProjectDocType> byCode = new HashMap<>(types.size());
        for (RpmProjectDocType t : types) {
            byCode.putIfAbsent(t.getTypeCode(), t);
        }
        for (String code : CLOSURE_REQUIRED_DOC_TYPE_CODES) {
            if (!byCode.containsKey(code)) {
                throw RpmProjectLifecycleErrorMessages.closureDocTypeMissing(code);
            }
        }
        List<String> missing = new ArrayList<>(CLOSURE_REQUIRED_DOC_TYPE_CODES.size());
        for (String code : CLOSURE_REQUIRED_DOC_TYPE_CODES) {
            RpmProjectDocType dt = byCode.get(code);
            long n = projectFileMapper.selectCount(
                Wrappers.<RpmProjectFile>lambdaQuery()
                    .eq(RpmProjectFile::getProjectId, projectId)
                    .eq(RpmProjectFile::getDocTypeId, dt.getDocTypeId()));
            if (n == 0) {
                missing.add(StringUtils.blankToDefault(dt.getTypeName(), code));
            }
        }
        if (!missing.isEmpty()) {
            throw RpmProjectLifecycleErrorMessages.closureFilesMissing(String.join("、", missing));
        }
    }

    /** 已完结/结题/归档：禁止申报与在研业务写入 */
    private static final Set<String> TERMINAL_FOR_BUSINESS_WRITE_STATUSES = Set.of("COMPLETED", "CLOSED", "ARCHIVED", "TERMINATED");

    private static boolean isTerminalForBusinessWrite(String projectStatus) {
        return projectStatus != null && TERMINAL_FOR_BUSINESS_WRITE_STATUSES.contains(projectStatus);
    }

    /**
     * 允许查询在研模块列表/详情的项目状态（含结题归档后只读，及暂停/待验收）；
     * 含筹备、立项审批中(待审批)、变更审批中，与各模块项目下拉及「待审批」口径统一。
     */
    private static boolean allowsInResearchBusinessRead(String projectStatus) {
        return projectStatus != null && IN_RESEARCH_BUSINESS_READ_STATUSES.contains(projectStatus);
    }

    @Override
    public List<Long> listProjectIdsForInResearchModuleRead() {
        return baseMapper.selectVoList(Wrappers.<RpmProject>lambdaQuery()
                .in(RpmProject::getProjectStatus, IN_RESEARCH_BUSINESS_READ_STATUSES))
            .stream()
            .map(RpmProjectVo::getProjectId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }

    @Override
    public List<Long> listProjectIdsForOngoingBusinessRead() {
        return baseMapper.selectVoList(Wrappers.<RpmProject>lambdaQuery()
                .notIn(RpmProject::getProjectStatus, TERMINAL_FOR_BUSINESS_WRITE_STATUSES))
            .stream()
            .map(RpmProjectVo::getProjectId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }

    /**
     * 正式申报之后不允许随意改关键业务字段（后续可接审批回退）
     */
    private void assertEditable(RpmProject exist) {
        if (isTerminalForBusinessWrite(exist.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.infoWriteCompleted();
        }
        if (APPLY_FORMAL.equals(exist.getApplyStatus())) {
            throw RpmProjectLifecycleErrorMessages.infoWriteFormal();
        }
    }

    /**
     * 个人申报草稿仅创建人或项目负责人可看/改；部门负责人不可窥探他人草稿；科研管理员与超管例外。
     */
    private void assertPersonalDraftAccessible(RpmProject project) {
        if (project == null || !APPLY_DRAFT.equals(project.getApplyStatus()) || isHistoricalDraft(project)) {
            return;
        }
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        if (!isPersonalDraftAccessible(project)) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
    }

    /** 列表/批量场景：不可见草稿静默排除（不抛错）。 */
    private boolean isPersonalDraftAccessible(RpmProject project) {
        if (project == null || !APPLY_DRAFT.equals(project.getApplyStatus())) {
            return true;
        }
        if (isHistoricalDraft(project)) {
            return true;
        }
        if (LoginHelper.isSuperAdmin()) {
            return true;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return false;
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && roles.contains("rpm_admin")) {
            return true;
        }
        Long uid = loginUser.getUserId();
        return Objects.equals(uid, project.getApplicantUserId())
            || Objects.equals(uid, project.getCreateBy());
    }

    /**
     * 是否可编辑/申报该项目：项目负责人、项目创建人、申报人可操作；
     * 科研管理员（rpm_admin）与超管不受限。部门负责人仅在自己为上述角色之一时可操作，
     * 其审批权由立项/变更/结题审批流独立承载，不在此处放行。
     */
    private boolean isProjectOperatorEditable(RpmProject project) {
        if (project == null) {
            return false;
        }
        if (LoginHelper.isSuperAdmin()) {
            return true;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return false;
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && roles.contains("rpm_admin")) {
            return true;
        }
        Long uid = loginUser.getUserId();
        return Objects.equals(uid, project.getCreateBy())
            || Objects.equals(uid, project.getLeaderUserId())
            || Objects.equals(uid, project.getApplicantUserId());
    }

    /** 修改/申报等写操作的业务级归属校验：非负责人/创建人/申报人调用时抛异常。 */
    private void assertProjectOperator(RpmProject project) {
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        if (!isProjectOperatorEditable(project)) {
            throw RpmProjectLifecycleErrorMessages.projectOperatorForbidden();
        }
    }

    private static RpmProject toProjectStub(RpmProjectVo vo) {
        RpmProject stub = new RpmProject();
        stub.setProjectId(vo.getProjectId());
        stub.setApplyStatus(vo.getApplyStatus());
        stub.setProjectStatus(vo.getProjectStatus());
        stub.setLeaderUserId(vo.getLeaderUserId());
        stub.setApplicantUserId(vo.getApplicantUserId());
        stub.setCreateBy(vo.getCreateBy());
        stub.setEntrySource(vo.getEntrySource());
        return stub;
    }

    private void appendPersonalDraftVisibilityFilter(LambdaQueryWrapper<RpmProject> lqw) {
        if (!LoginHelper.isLogin() || LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return;
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && roles.contains("rpm_admin")) {
            return;
        }
        Long uid = loginUser.getUserId();
        lqw.and(w -> w
            .ne(RpmProject::getApplyStatus, APPLY_DRAFT)
            .or(o -> o.eq(RpmProject::getApplyStatus, APPLY_DRAFT)
                .and(a -> a.eq(RpmProject::getApplicantUserId, uid)
                    .or()
                    .eq(RpmProject::getCreateBy, uid))));
    }

    private void validEntityBeforeSave(RpmProject entity, boolean isInsert) {
        if (StringUtils.isNotBlank(entity.getProjectKind()) && !RpmProjectKind.isKnown(entity.getProjectKind())) {
            throw RpmProjectLifecycleErrorMessages.projectKindInvalid();
        }
        entity.setProjectKind(RpmProjectCategoryPolicy.defaultKind(entity.getProjectKind()));
        if (StringUtils.isNotBlank(entity.getProjectCategory())) {
            String c = entity.getProjectCategory().toUpperCase();
            if (!c.equals("A") && !c.equals("B") && !c.equals("C") && !c.equals("O")) {
                throw RpmProjectLifecycleErrorMessages.projectCategoryInvalid();
            }
            entity.setProjectCategory(c);
        }
        if (isInsert) {
            RpmProjectCategoryPolicy.assertNewStandardApplyCategory(
                entity.getProjectCategory(), entity.getProjectKind(), entity.getEntrySource());
        }
    }

    /**
     * 归属字段防伪造校验：负责人/承担部门必须真实存在且负责人归属该部门（主组织或 sys_user_dept 多组织）。
     * leaderUserId/undertakingDeptId 是 @DataPermission 过滤列，伪造可污染数据可见性与统计。
     */
    private void validateLeaderAndDept(Long leaderUserId, Long undertakingDeptId) {
        if (leaderUserId != null && !sysUserDeptMasterHelper.userExists(leaderUserId)) {
            throw RpmProjectLifecycleErrorMessages.leaderNotFound();
        }
        if (undertakingDeptId != null && !sysUserDeptMasterHelper.deptExists(undertakingDeptId)) {
            throw RpmProjectLifecycleErrorMessages.undertakingDeptNotFound();
        }
        if (leaderUserId != null && undertakingDeptId != null
            && !sysUserDeptMasterHelper.userInDept(leaderUserId, undertakingDeptId)) {
            throw RpmProjectLifecycleErrorMessages.leaderDeptMismatch();
        }
    }

    /**
     * 草稿保存：库表 NOT NULL 列在业务未填时写入占位，避免阻断「先存草稿、后补全」。
     * 提交预/正式申报时仍走 {@link org.dromara.rpm.service.IRpmApplyValidationService} 规则校验。
     */
    private void normalizeDraftApplyFields(RpmProject entity) {
        if (StringUtils.isBlank(entity.getProjectName())) {
            entity.setProjectName("未命名草稿");
        }
        entity.setProjectKind(RpmProjectCategoryPolicy.defaultKind(entity.getProjectKind()));
        if (StringUtils.isBlank(entity.getProjectCategory())) {
            entity.setProjectCategory(RpmProjectCategoryPolicy.defaultCategoryForKind(entity.getProjectKind(), null));
        } else if (RpmProjectKind.isSpecial(entity.getProjectKind())) {
            entity.setProjectCategory(RpmProjectCategoryPolicy.CATEGORY_O);
        }
        if (entity.getLeaderUserId() == null) {
            entity.setLeaderUserId(LoginHelper.getUserId());
        }
        if (entity.getUndertakingDeptId() == null) {
            entity.setUndertakingDeptId(LoginHelper.getDeptId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, boolean isValid) {
        if (isValid) {
            if (ids.stream().anyMatch(Objects::isNull)) {
                throw RpmProjectLifecycleErrorMessages.deleteForbidden();
            }
            // 按主键排序后依次加锁，降低批量删除与并发状态变更的死锁概率
            List<Long> lockOrder = ids.stream().distinct().sorted().toList();
            Map<Long, RpmProject> lockedById = new HashMap<>(lockOrder.size());
            for (Long id : lockOrder) {
                RpmProject row = baseMapper.selectByIdForUpdate(id);
                if (row == null) {
                    throw RpmProjectLifecycleErrorMessages.deleteForbidden();
                }
                lockedById.put(id, row);
            }
            List<RpmProject> list = ids.stream().map(lockedById::get).toList();
            if (list.size() != ids.size() || list.stream().anyMatch(Objects::isNull)) {
                throw RpmProjectLifecycleErrorMessages.deleteForbidden();
            }
            for (RpmProject p : list) {
                if (!APPLY_DRAFT.equals(p.getApplyStatus())) {
                    throw RpmProjectLifecycleErrorMessages.deleteDraftOnly(p.getProjectName());
                }
                assertPersonalDraftAccessible(p);
            }
        }
        boolean removed = baseMapper.deleteByIds(ids) > 0;
        if (removed) {
            for (Long id : ids) {
                projectApplyMapper.delete(Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getProjectId, id));
                projectMemberMapper.delete(Wrappers.<RpmProjectMember>lambdaQuery().eq(RpmProjectMember::getProjectId, id));
            }
        }
        return removed;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitPreApply(Long projectId) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(p);
        if (isTerminalForBusinessWrite(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.preApplyCompleted();
        }
        if (!APPLY_DRAFT.equals(p.getApplyStatus())) {
            throw RpmProjectLifecycleErrorMessages.preApplyDraftOnly();
        }
        RpmProjectApply pa = applyValidationService.validatePreApply(p);
        String before = p.getApplyStatus();
        p.setApplyStatus(APPLY_PRE);
        p.setPreApplyTime(new Date());
        try {
            startPreApplyFlow(p);
        } catch (Exception ex) {
            log.warn("预申报审批流程发起失败，将回滚预申报事务: projectId={}, error={}", projectId, ex.getMessage());
            throw RpmProjectLifecycleErrorMessages.preApplyFlowStartFailed();
        }
        baseMapper.updateById(p);
        projectStatusLogService.save(
            p, "APPLY_STATUS", "apply_status", before, APPLY_PRE,
            "提交预申报，进入预申报审批", LoginHelper.getUserId(), new Date());
        touchProjectApply(pa, APPLY_PRE);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitFormalApply(Long projectId) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.formalApplyCompleted();
        }
        if (!APPLY_PRE.equals(p.getApplyStatus())) {
            throw RpmProjectLifecycleErrorMessages.formalApplyPreRequired();
        }
        if (p.getFlowInstanceId() != null) {
            throw RpmProjectLifecycleErrorMessages.preApplyStillApproving();
        }
        // 仅项目负责人/创建人/申报人可提交正式申报（科研管理员 rpm_admin 与超管不受限）
        assertProjectOperator(p);
        RpmProjectApply pa = applyValidationService.validateFormalApply(p);
        assertFormalApplyRequiredProjectFiles(projectId, p);
        String beforeApply = p.getApplyStatus();
        String beforeProjectStatus = p.getProjectStatus();
        p.setApplyStatus(APPLY_FORMAL);
        p.setFormalApplyTime(new Date());
        p.setProjectStatus("APPROVING");
        try {
            startProjectApprovalFlow(p);
        } catch (Exception ex) {
            // 流程发起失败：抛异常触发 @Transactional 回滚，避免项目卡在 APPROVING 但无 flowInstanceId 的孤儿状态。
            // 经 Grep 确认 RpmApprovalManageServiceImpl 无「手工审批兜底」补偿路径，原 log.warn 降级会导致状态与流程脱钩。
            log.warn("立项审批流程发起失败，将回滚正式申报事务: projectId={}, error={}", projectId, ex.getMessage());
            throw RpmProjectLifecycleErrorMessages.approvalFlowStartFailed();
        }
        baseMapper.updateById(p);
        projectStatusLogService.save(
            p, "APPLY_STATUS", "apply_status", beforeApply, APPLY_FORMAL,
            "提交正式申报", LoginHelper.getUserId(), new Date());
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", beforeProjectStatus, "APPROVING",
            "提交正式申报进入立项审批", LoginHelper.getUserId(), new Date());
        touchProjectApply(pa, APPLY_FORMAL);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitComplete(Long projectId) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!"IN_PROGRESS".equals(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.completeInProgressOnly();
        }
        assertClosureSubmitOperator(p);

        long milestoneCount = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery().eq(RpmProjectMilestone::getProjectId, projectId));
        if (milestoneCount == 0) {
            throw RpmProjectLifecycleErrorMessages.completeMilestoneMissing();
        }
        long unfinishedMilestoneCount = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery()
                .eq(RpmProjectMilestone::getProjectId, projectId)
                .ne(RpmProjectMilestone::getMilestoneStatus, "2"));
        if (unfinishedMilestoneCount > 0) {
            throw RpmProjectLifecycleErrorMessages.completeMilestoneIncomplete();
        }
        // 结题申请前置：须至少有一条「结题/验收报告」类且已完成的里程碑（与里程碑节点类型字典 FINAL_CLOSURE 对齐）
        long closureReportDone = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery()
                .eq(RpmProjectMilestone::getProjectId, projectId)
                .eq(RpmProjectMilestone::getMilestoneType, "FINAL_CLOSURE")
                .eq(RpmProjectMilestone::getMilestoneStatus, "2"));
        if (closureReportDone == 0) {
            throw RpmProjectLifecycleErrorMessages.completeClosureMilestoneRequired();
        }

        long achievementCount = achievementMapper.selectCount(
            Wrappers.<RpmAchievement>lambdaQuery().eq(RpmAchievement::getProjectId, projectId));
        if (achievementCount == 0) {
            throw RpmProjectLifecycleErrorMessages.completeAchievementEmpty();
        }

        List<Object> sumResult = budgetExecutionMapper.selectObjs(
            Wrappers.<RpmBudgetExecution>query()
                .select("COALESCE(SUM(amount), 0)")
                .eq("project_id", projectId));
        BigDecimal totalExecAmount = BigDecimal.ZERO;
        if (sumResult != null && !sumResult.isEmpty() && sumResult.get(0) != null) {
            totalExecAmount = new BigDecimal(String.valueOf(sumResult.get(0)));
        }
        BigDecimal projectBudget = p.getTotalBudgetAmount() == null ? BigDecimal.ZERO : p.getTotalBudgetAmount();
        if (totalExecAmount.compareTo(projectBudget) > 0) {
            throw RpmProjectLifecycleErrorMessages.completeBudgetExceeded();
        }

        assertClosureRequiredProjectFiles(projectId, p);

        long approvedAcceptanceCount = projectAcceptanceMapper.selectCount(
            Wrappers.<RpmProjectAcceptance>lambdaQuery()
                .eq(RpmProjectAcceptance::getProjectId, projectId)
                .eq(RpmProjectAcceptance::getAcceptanceStatus, RpmProjectAcceptanceStatus.APPROVED));
        if (approvedAcceptanceCount == 0) {
            throw RpmProjectLifecycleErrorMessages.completeAcceptanceRequired();
        }

        long pendingClosure = projectClosureRequestMapper.selectCount(
            Wrappers.<RpmProjectClosureRequest>lambdaQuery()
                .eq(RpmProjectClosureRequest::getProjectId, projectId)
                .eq(RpmProjectClosureRequest::getRequestStatus, RpmProjectClosureRequestStatus.SUBMITTED));
        if (pendingClosure > 0 || PROJECT_STATUS_CLOSING.equals(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.closurePendingExists();
        }

        RpmProjectClosureRequest req = new RpmProjectClosureRequest();
        req.setProjectId(projectId);
        req.setApplyReason("提交结题完结申请");
        req.setRequestStatus(RpmProjectClosureRequestStatus.SUBMITTED);
        req.setSubmitUserId(LoginHelper.getUserId());
        req.setSubmitTime(new Date());
        RpmProjectDataScopeSync.fromProject(p, req);
        if (projectClosureRequestMapper.insert(req) <= 0) {
            return false;
        }
        try {
            startClosureFlow(req, p);
        } catch (Exception ex) {
            log.warn("结题完结审批流程发起失败，将回滚结题申请事务: projectId={}, error={}", projectId, ex.getMessage());
            throw RpmProjectLifecycleErrorMessages.closureFlowStartFailed();
        }

        String before = p.getProjectStatus();
        p.setProjectStatus(PROJECT_STATUS_CLOSING);
        baseMapper.updateById(p);
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", before, PROJECT_STATUS_CLOSING,
            "提交结题完结申请，进入结题审批", LoginHelper.getUserId(), new Date());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finishPreApplyFromWorkflow(Long projectId, boolean approved, String message, Long operatorId, Long flowInstanceId) {
        DataPermissionHelper.ignore(() -> {
            RpmProject p = baseMapper.selectByIdForUpdate(projectId);
            if (p == null) {
                return;
            }
            if (!APPLY_PRE.equals(p.getApplyStatus())) {
                return;
            }
            Date now = new Date();
            if (approved) {
                p.setProjectStatus("PREPARING");
                if (StringUtils.isBlank(p.getProjectNo())) {
                    p.setProjectNo(generateProjectNo(p.getProjectCategory(), p.getProjectKind()));
                }
                p.setFlowInstanceId(null);
                baseMapper.updateById(p);
                insertPreApplyWorkflowApprovalIfAbsent(p, true, message, operatorId, flowInstanceId);
                projectStatusLogService.save(
                    p, "APPLY_STATUS", "apply_status", APPLY_PRE, APPLY_PRE,
                    "预申报审批通过", operatorId, now);
                return;
            }
            String beforeApply = p.getApplyStatus();
            p.setApplyStatus(APPLY_DRAFT);
            p.setProjectStatus("PREPARING");
            p.setFlowInstanceId(null);
            baseMapper.updateById(p);
            insertPreApplyWorkflowApprovalIfAbsent(p, false, message, operatorId, flowInstanceId);
            projectStatusLogService.save(
                p, "APPLY_STATUS", "apply_status", beforeApply, APPLY_DRAFT,
                StringUtils.blankToDefault(message, "预申报审批未通过，退回草稿"), operatorId, now);
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean applyCompleteFromWorkflow(Long projectId, Long operatorId) {
        return DataPermissionHelper.ignore(() -> {
            RpmProject p = baseMapper.selectByIdForUpdate(projectId);
            if (p == null) {
                throw RpmApprovalErrorMessages.projectNotFound();
            }
            if (!PROJECT_STATUS_CLOSING.equals(p.getProjectStatus()) && !"IN_PROGRESS".equals(p.getProjectStatus())) {
                return true;
            }
            String before = p.getProjectStatus();
            p.setProjectStatus("COMPLETED");
            if (p.getActualEndDate() == null) {
                p.setActualEndDate(new Date());
            }
            baseMapper.updateById(p);
            projectStatusLogService.save(
                p, "PROJECT_STATUS", "project_status", before, "COMPLETED",
                "结题完结审批通过", operatorId, new Date());
            return true;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean revertClosingFromWorkflow(Long projectId, Long operatorId, String message) {
        return DataPermissionHelper.ignore(() -> {
            RpmProject p = baseMapper.selectByIdForUpdate(projectId);
            if (p == null) {
                throw RpmApprovalErrorMessages.projectNotFound();
            }
            if (!PROJECT_STATUS_CLOSING.equals(p.getProjectStatus())) {
                return true;
            }
            String before = p.getProjectStatus();
            p.setProjectStatus("IN_PROGRESS");
            baseMapper.updateById(p);
            String logRemark = StringUtils.isNotBlank(message)
                ? "结题完结审批未通过：" + message.trim()
                : "结题完结审批未通过，恢复在研";
            projectStatusLogService.save(
                p, "PROJECT_STATUS", "project_status", before, "IN_PROGRESS",
                logRemark, operatorId, new Date());
            return true;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitTerminate(Long projectId, String remark) {
        return applyTerminateFromWorkflow(projectId, remark, LoginHelper.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean applyTerminateFromWorkflow(Long projectId, String remark, Long operatorId) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.terminateAlreadyTerminal();
        }
        if (!"IN_PROGRESS".equals(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.terminateInProgressOnly();
        }
        String before = p.getProjectStatus();
        p.setProjectStatus("TERMINATED");
        if (p.getActualEndDate() == null) {
            p.setActualEndDate(new Date());
        }
        baseMapper.updateById(p);
        String logRemark = org.dromara.common.core.utils.StringUtils.isNotBlank(remark)
            ? "在研项目终止：" + remark.trim()
            : "在研项目终止";
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", before, "TERMINATED",
            logRemark, operatorId, new Date());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean restoreFromTerminate(Long projectId, String restoreRemark, Long operatorId) {
        RpmApprovalRoleSupport.assertManagerOrAdminForTerminateApprove();
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!"TERMINATED".equals(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.restoreRequiresTerminated();
        }
        String before = p.getProjectStatus();
        p.setProjectStatus("IN_PROGRESS");
        p.setActualEndDate(null);
        baseMapper.updateById(p);
        String logRemark = org.dromara.common.core.utils.StringUtils.isNotBlank(restoreRemark)
            ? "恢复在研：" + restoreRemark.trim()
            : "科研管理员恢复在研";
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", before, "IN_PROGRESS",
            logRemark, operatorId, new Date());
        return true;
    }

    @Override
    public void ensureInProgress(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!"IN_PROGRESS".equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.notInProgress();
        }
    }

    @Override
    public void ensureInProgressOrCompleted(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!allowsInResearchBusinessRead(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.inResearchReadForbidden();
        }
    }

    @Override
    public void ensureNotCompleted(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus()) || PROJECT_STATUS_CLOSING.equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.inResearchWriteForbidden();
        }
    }

    @Override
    public void ensureEligibleForStatusRequest(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (APPLY_DRAFT.equals(p.getApplyStatus())) {
            throw RpmProjectGuardErrorMessages.statusRequestDraft();
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus()) || PROJECT_STATUS_CLOSING.equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.statusRequestTerminal();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyApprovedProjectStatusChange(Long projectId, String fromStatus, String toStatus, String reason) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!fromStatus.equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.statusApplyStale();
        }
        if (!isAllowedProjectStatusTransition(fromStatus, toStatus)) {
            throw RpmProjectGuardErrorMessages.statusTransitionInvalid();
        }
        String before = p.getProjectStatus();
        p.setProjectStatus(toStatus);
        baseMapper.updateById(p);
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", before, toStatus,
            StringUtils.blankToDefault(reason, "项目状态变更申请审批通过"),
            LoginHelper.getUserId(), new Date());
    }

    private static boolean isAllowedProjectStatusTransition(String from, String to) {
        return RpmProjectStatusRequestTransitionRules.isAllowedTransition(from, to);
    }

    @Override
    public RpmDashboardSummaryVo getDashboardSummary() {
        RpmDashboardSummaryVo vo = new RpmDashboardSummaryVo();
        vo.setTotalProjectCount(baseMapper.selectCount(Wrappers.<RpmProject>lambdaQuery()));
        vo.setPendingApprovalCount(baseMapper.selectCount(
            Wrappers.<RpmProject>lambdaQuery().eq(RpmProject::getProjectStatus, "APPROVING")));
        vo.setInProgressCount(baseMapper.selectCount(
            Wrappers.<RpmProject>lambdaQuery().eq(RpmProject::getProjectStatus, "IN_PROGRESS")));

        LocalDate firstDay = LocalDate.now().withDayOfMonth(1);
        Date firstDayDate = Date.from(firstDay.atStartOfDay(ZoneId.systemDefault()).toInstant());
        vo.setMonthNewCount(baseMapper.selectCount(
            Wrappers.<RpmProject>lambdaQuery().ge(RpmProject::getCreateTime, firstDayDate)));

        vo.setAchievementCount(achievementMapper.selectCount(Wrappers.<RpmAchievement>lambdaQuery()));
        vo.setMilestoneCount(milestoneMapper.selectCount(Wrappers.<RpmProjectMilestone>lambdaQuery()));

        Date now = new Date();
        vo.setOverdueMilestoneCount(milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery()
                .lt(RpmProjectMilestone::getPlanDate, now)
                .ne(RpmProjectMilestone::getMilestoneStatus, "2")));

        List<Object> sumResult = budgetExecutionMapper.selectObjs(
            Wrappers.<RpmBudgetExecution>query()
                .select("COALESCE(SUM(amount), 0)"));
        BigDecimal totalExecAmount = BigDecimal.ZERO;
        if (sumResult != null && !sumResult.isEmpty() && sumResult.get(0) != null) {
            totalExecAmount = new BigDecimal(String.valueOf(sumResult.get(0)));
        }
        vo.setBudgetExecutionTotalAmount(totalExecAmount);
        return vo;
    }

    @Override
    public List<RpmDashboardTodoVo> getDashboardTodos() {
        List<RpmDashboardTodoVo> list = new ArrayList<>(8);
        Date now = new Date();

        // 逾期里程碑置顶标红（业务优化 5.4：提醒不应仅止于发一条消息）
        List<RpmProjectMilestone> overdueMilestones = milestoneMapper.selectList(
            Wrappers.<RpmProjectMilestone>lambdaQuery()
                .lt(RpmProjectMilestone::getPlanDate, now)
                .ne(RpmProjectMilestone::getMilestoneStatus, "2")
                .orderByAsc(RpmProjectMilestone::getPlanDate)
                .last("limit 3"));
        if (!overdueMilestones.isEmpty()) {
            Set<Long> overdueProjectIds = overdueMilestones.stream()
                .map(RpmProjectMilestone::getProjectId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
            Map<Long, String> projectNameById = baseMapper.selectList(
                    Wrappers.<RpmProject>lambdaQuery().in(RpmProject::getProjectId, overdueProjectIds))
                .stream()
                .collect(Collectors.toMap(RpmProject::getProjectId,
                    p -> StringUtils.blankToDefault(p.getProjectName(), ""), (a, b) -> a));
            for (RpmProjectMilestone ms : overdueMilestones) {
                RpmDashboardTodoVo vo = new RpmDashboardTodoVo();
                String projectName = projectNameById.getOrDefault(ms.getProjectId(), "");
                vo.setTitle("里程碑「" + StringUtils.blankToDefault(ms.getMilestoneName(), "") + "」已逾期"
                    + (StringUtils.isNotBlank(projectName) ? "（" + projectName + "）" : ""));
                vo.setTime("计划日期：" + (ms.getPlanDate() == null ? "-"
                    : new java.text.SimpleDateFormat("yyyy-MM-dd").format(ms.getPlanDate())));
                vo.setType("danger");
                list.add(vo);
            }
        }

        List<RpmApplyPlan> plans = applyPlanMapper.selectList(
            Wrappers.<RpmApplyPlan>lambdaQuery()
                .eq(RpmApplyPlan::getPlanStatus, "1")
                .isNotNull(RpmApplyPlan::getApplyEndTime)
                .orderByAsc(RpmApplyPlan::getApplyEndTime));
        for (RpmApplyPlan plan : plans) {
            long days = ChronoUnit.DAYS.between(now.toInstant(), plan.getApplyEndTime().toInstant());
            if (days < 0 || days > 7) {
                continue;
            }
            RpmDashboardTodoVo vo = new RpmDashboardTodoVo();
            vo.setTitle("计划「" + plan.getPlanName() + "」将在 " + days + " 天后截止");
            vo.setTime("截止日期：" + plan.getApplyEndTime());
            vo.setType(days <= 2 ? "danger" : "warning");
            list.add(vo);
            if (list.size() >= 5) {
                return list;
            }
        }

        List<RpmProject> approving = baseMapper.selectList(
            Wrappers.<RpmProject>lambdaQuery()
                .eq(RpmProject::getProjectStatus, "APPROVING")
                .orderByDesc(RpmProject::getFormalApplyTime)
                .last("limit 5"));
        for (RpmProject p : approving) {
            RpmDashboardTodoVo vo = new RpmDashboardTodoVo();
            vo.setTitle("项目「" + p.getProjectName() + "」待立项审批");
            vo.setTime("提交时间：" + p.getFormalApplyTime());
            vo.setType("primary");
            list.add(vo);
            if (list.size() >= 8) {
                break;
            }
        }
        if (list.isEmpty()) {
            RpmDashboardTodoVo vo = new RpmDashboardTodoVo();
            vo.setTitle("暂无紧急待办，系统运行正常");
            vo.setTime("当前");
            vo.setType("success");
            list.add(vo);
        }
        return list;
    }

    @Override
    public List<RpmDashboardTrendVo> getDashboardTrends(Integer months) {
        int range = normalizeTrendMonths(months);
        List<RpmDashboardTrendVo> list = new ArrayList<>(range);
        LocalDate now = LocalDate.now().withDayOfMonth(1);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        for (int i = range - 1; i >= 0; i--) {
            LocalDate monthStart = now.minusMonths(i);
            LocalDate nextMonthStart = monthStart.plusMonths(1);

            Date monthStartDate = Date.from(monthStart.atStartOfDay(ZoneId.systemDefault()).toInstant());
            Date nextMonthStartDate = Date.from(nextMonthStart.atStartOfDay(ZoneId.systemDefault()).toInstant());

            Long projectCount = baseMapper.selectCount(
                Wrappers.<RpmProject>lambdaQuery()
                    .ge(RpmProject::getCreateTime, monthStartDate)
                    .lt(RpmProject::getCreateTime, nextMonthStartDate));

            List<Object> sumResult = budgetExecutionMapper.selectObjs(
                Wrappers.<RpmBudgetExecution>query()
                    .select("COALESCE(SUM(amount), 0)")
                    .ge("occur_date", monthStartDate)
                    .lt("occur_date", nextMonthStartDate));
            BigDecimal execAmount = BigDecimal.ZERO;
            if (sumResult != null && !sumResult.isEmpty() && sumResult.get(0) != null) {
                execAmount = new BigDecimal(String.valueOf(sumResult.get(0)));
            }

            RpmDashboardTrendVo vo = new RpmDashboardTrendVo();
            vo.setMonth(monthStart.atStartOfDay().format(fmt));
            vo.setProjectCount(projectCount);
            vo.setBudgetExecutionAmount(execAmount);
            list.add(vo);
        }
        return list;
    }

    private int normalizeTrendMonths(Integer months) {
        if (months == null) {
            return 12;
        }
        // 当前仅支持标准档位，避免过大范围影响查询性能
        if (months == 6 || months == 12 || months == 24) {
            return months;
        }
        return 12;
    }

    private void startProjectApprovalFlow(RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(String.valueOf(project.getProjectId()));
        dto.setFlowCode(FLOW_CODE_PROJECT_APPROVAL);
        Map<String, Object> vars = new HashMap<>(12);
        vars.put("ignore", true);
        vars.put("projectId", project.getProjectId());
        vars.put("projectName", project.getProjectName());
        vars.put("projectCategory", project.getProjectCategory());
        vars.put("totalBudgetAmount", project.getTotalBudgetAmount());
        workflowVariableSupport.putDeptRouteVars(vars, project);
        dto.setVariables(vars);
        StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(dto);
        if (ret == null || ret.getProcessInstanceId() == null) {
            throw RpmProjectLifecycleErrorMessages.approvalFlowStartFailed();
        }
        project.setFlowInstanceId(ret.getProcessInstanceId());
    }

    private void startPreApplyFlow(RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(String.valueOf(project.getProjectId()));
        dto.setFlowCode(RpmProjectPreApplyWorkflowHandler.FLOW_CODE);
        Map<String, Object> vars = new HashMap<>(12);
        vars.put("ignore", true);
        vars.put("projectId", project.getProjectId());
        vars.put("projectName", project.getProjectName());
        vars.put("projectCategory", project.getProjectCategory());
        vars.put("totalBudgetAmount", project.getTotalBudgetAmount());
        workflowVariableSupport.putDeptRouteVars(vars, project);
        dto.setVariables(vars);
        StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(dto);
        if (ret == null || ret.getProcessInstanceId() == null) {
            throw RpmProjectLifecycleErrorMessages.preApplyFlowStartFailed();
        }
        project.setFlowInstanceId(ret.getProcessInstanceId());
    }

    private void startClosureFlow(RpmProjectClosureRequest row, RpmProject project) {
        StartProcessDTO dto = closureWorkflowSupport.buildStartProcessDto(row, project);
        StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(dto);
        if (ret == null || ret.getProcessInstanceId() == null) {
            throw RpmProjectLifecycleErrorMessages.closureFlowStartFailed();
        }
        row.setFlowInstanceId(ret.getProcessInstanceId());
        projectClosureRequestMapper.updateById(row);
    }

    private void saveOrUpdateProjectApply(Long projectId, Long planId) {
        if (planId == null) {
            return;
        }
        RpmProjectApply exist = projectApplyMapper.selectOne(
            Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getProjectId, projectId));
        if (exist != null) {
            if (!exist.getPlanId().equals(planId)) {
                exist.setPlanId(planId);
                projectApplyMapper.updateById(exist);
            }
        } else {
            RpmProjectApply pa = new RpmProjectApply();
            pa.setProjectId(projectId);
            pa.setPlanId(planId);
            pa.setSubmitCount(0);
            pa.setLatestSubmitStage(APPLY_DRAFT);
            projectApplyMapper.insert(pa);
        }
    }

    private void touchProjectApply(RpmProjectApply pa, String applyStage) {
        if (pa == null) {
            return;
        }
        RpmProjectApply fresh = projectApplyMapper.selectById(pa.getApplyId());
        if (fresh == null) {
            return;
        }
        int cnt = fresh.getSubmitCount() == null ? 0 : fresh.getSubmitCount();
        fresh.setSubmitCount(cnt + 1);
        fresh.setLatestSubmitTime(new Date());
        fresh.setLatestSubmitStage(applyStage);
        projectApplyMapper.updateById(fresh);
    }

    @EventListener(condition = "#processEvent.flowCode == '" + FLOW_CODE_PROJECT_APPROVAL + "'")
    public void handleProjectApprovalEvent(ProcessEvent processEvent) {
        slaveTransactionHelper.runInNewSlaveTransaction(() -> handleProjectApprovalEventOnSlave(processEvent));
    }

    private void handleProjectApprovalEventOnSlave(ProcessEvent processEvent) {
        // 流程办结由审批人触发，其数据范围未必覆盖目标项目；忽略 DP，避免流程已结束而业务表未回写
        DataPermissionHelper.ignore(() -> {
            Long projectId = Long.valueOf(processEvent.getBusinessId());
            RpmProject p = baseMapper.selectByIdForUpdate(projectId);
            if (p == null) {
                return;
            }
            String status = processEvent.getStatus();
            if ("finish".equals(status)) {
                String before = p.getProjectStatus();
                p.setProjectStatus("IN_PROGRESS");
                p.setApprovePassTime(new Date());
                if (StringUtils.isBlank(p.getProjectNo())) {
                    p.setProjectNo(generateProjectNo(p.getProjectCategory(), p.getProjectKind()));
                }
                baseMapper.updateById(p);
                insertFormalWorkflowApprovalPassIfAbsent(p, processEvent);
                projectStatusLogService.save(
                    p, "PROJECT_STATUS", "project_status", before, "IN_PROGRESS",
                    "立项审批通过", LoginHelper.getUserId(), new Date());
                return;
            }
            if ("back".equals(status) || "cancel".equals(status) || "invalid".equals(status) || "termination".equals(status)) {
                String beforeApply = p.getApplyStatus();
                String beforeProject = p.getProjectStatus();
                p.setApplyStatus(APPLY_PRE);
                p.setProjectStatus("PREPARING");
                p.setFlowInstanceId(null);
                baseMapper.updateById(p);
                projectStatusLogService.save(
                    p, "APPLY_STATUS", "apply_status", beforeApply, APPLY_PRE,
                    "立项审批未通过，退回预申报", LoginHelper.getUserId(), new Date());
                projectStatusLogService.save(
                    p, "PROJECT_STATUS", "project_status", beforeProject, "PREPARING",
                    "立项审批未通过，回到筹备状态", LoginHelper.getUserId(), new Date());
                log.info("项目审批流程结束且未通过，projectId={}, processStatus={}", projectId, status);
            }
        });
    }

    @Override
    public void ensureApplyBudgetReadable(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.applyBudgetReadCompleted();
        }
        if (!"PREPARING".equals(p.getProjectStatus()) && !"APPROVING".equals(p.getProjectStatus())
            && !"IN_PROGRESS".equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.applyBudgetReadStage();
        }
    }

    @Override
    public void ensureApplyBudgetWritable(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        ensureApplyBudgetReadable(projectId);
        if (APPLY_FORMAL.equals(p.getApplyStatus())) {
            throw RpmProjectGuardErrorMessages.applyBudgetWriteFormal();
        }
    }

    @Override
    public void ensureProjectFileWritable(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isArchiveSupplementEditing(projectId)) {
            return;
        }
        String ps = p.getProjectStatus();
        if ("CLOSED".equals(ps) || "ARCHIVED".equals(ps)) {
            throw RpmProjectGuardErrorMessages.projectFileWriteForbidden();
        }
    }

    @Override
    public boolean isHistoricalDraft(RpmProject project) {
        return project != null
            && RpmHistoricalArchiveConstants.ENTRY_SOURCE_HISTORICAL.equals(project.getEntrySource())
            && RpmHistoricalArchiveConstants.STATUS_HISTORICAL_DRAFT.equals(project.getProjectStatus());
    }

    @Override
    public boolean isArchiveSupplementEditing(Long projectId) {
        if (!LoginHelper.isLogin()) {
            return false;
        }
        return supplementSessionStore.isOpen(LoginHelper.getUserId(), projectId);
    }

    @Override
    public void ensureHistoricalArchiveWritable(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        throw RpmProjectGuardErrorMessages.inResearchWriteForbidden();
    }

    @Override
    public void ensureApplyFormParseAllowed(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(p);
        if (APPLY_DRAFT.equals(p.getApplyStatus())) {
            return;
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        throw new ServiceException("仅草稿状态的项目支持从申报附件识别填充");
    }

    @Override
    public void ensureProjectAccessible(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(p);
    }

    @Override
    public void ensureProjectAffiliated(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(p);
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && (roles.contains("rpm_admin") || roles.contains("rpm_manager"))) {
            return;
        }
        Long uid = loginUser.getUserId();
        if (Objects.equals(uid, p.getLeaderUserId())
            || Objects.equals(uid, p.getCreateBy())
            || Objects.equals(uid, p.getApplicantUserId())) {
            return;
        }
        if (uid != null && projectMemberMapper.exists(Wrappers.<RpmProjectMember>lambdaQuery()
            .eq(RpmProjectMember::getProjectId, projectId)
            .eq(RpmProjectMember::getUserId, uid))) {
            return;
        }
        // 与「项目不存在」同口径，不暴露项目存在性
        throw RpmApprovalErrorMessages.projectNotFound();
    }

    @Override
    public String generateProjectNo(String projectCategory) {
        return generateProjectNoInternal(projectCategory, null, false);
    }

    @Override
    public String generateProjectNo(String projectCategory, String projectKind) {
        return generateProjectNoInternal(projectCategory, projectKind, false);
    }

    private void insertPreApplyWorkflowApprovalIfAbsent(RpmProject p, boolean approved, String message,
                                                        Long operatorId, Long flowInstanceId) {
        if (p == null || p.getProjectId() == null) {
            return;
        }
        String result = approved ? APPROVAL_RESULT_PASS : APPROVAL_RESULT_REJECT;
        long exists = projectApprovalMapper.selectCount(
            Wrappers.<RpmProjectApproval>lambdaQuery()
                .eq(RpmProjectApproval::getProjectId, p.getProjectId())
                .eq(RpmProjectApproval::getApprovalStage, APPROVAL_STAGE_PRE)
                .eq(RpmProjectApproval::getApprovalResult, result)
                .eq(flowInstanceId != null, RpmProjectApproval::getFlowInstanceId, flowInstanceId));
        if (exists > 0) {
            return;
        }
        RpmProjectApproval a = new RpmProjectApproval();
        a.setProjectId(p.getProjectId());
        RpmProjectDataScopeSync.fromProject(p, a);
        a.setTenantId(p.getTenantId());
        a.setApprovalStage(APPROVAL_STAGE_PRE);
        a.setApprovalTitle((approved ? "预申报工作流审批通过：" : "预申报工作流审批驳回：")
            + StringUtils.blankToDefault(p.getProjectName(), ""));
        a.setFlowInstanceId(flowInstanceId);
        a.setApproverUserId(operatorId);
        a.setApprovalResult(result);
        a.setApprovalOpinion(StringUtils.blankToDefault(message,
            approved
                ? "系统自动记录：预申报工作流（" + RpmProjectPreApplyWorkflowHandler.FLOW_CODE + "）办结通过"
                : "系统自动记录：预申报工作流（" + RpmProjectPreApplyWorkflowHandler.FLOW_CODE + "）未通过"));
        a.setApprovalTime(new Date());
        projectApprovalMapper.insert(a);
    }

    /**
     * 工作流办结通过时同步写入「正式申报」审批通过留痕，与审批管理模块、手工审批页口径一致。
     */
    private void insertFormalWorkflowApprovalPassIfAbsent(RpmProject p, ProcessEvent processEvent) {
        if (p == null || p.getProjectId() == null) {
            return;
        }
        long exists = projectApprovalMapper.selectCount(
            Wrappers.<RpmProjectApproval>lambdaQuery()
                .eq(RpmProjectApproval::getProjectId, p.getProjectId())
                .eq(RpmProjectApproval::getApprovalStage, APPROVAL_STAGE_FORMAL)
                .eq(RpmProjectApproval::getApprovalResult, APPROVAL_RESULT_PASS));
        if (exists > 0) {
            return;
        }
        RpmProjectApproval a = new RpmProjectApproval();
        a.setProjectId(p.getProjectId());
        RpmProjectDataScopeSync.fromProject(p, a);
        a.setTenantId(p.getTenantId());
        a.setApprovalStage(APPROVAL_STAGE_FORMAL);
        a.setApprovalTitle("立项工作流审批通过：" + StringUtils.blankToDefault(p.getProjectName(), ""));
        if (processEvent != null && processEvent.getInstanceId() != null) {
            a.setFlowInstanceId(processEvent.getInstanceId());
        }
        if (LoginHelper.isLogin()) {
            a.setApproverUserId(LoginHelper.getUserId());
        }
        a.setApprovalResult(APPROVAL_RESULT_PASS);
        a.setApprovalOpinion("系统自动记录：立项工作流（" + FLOW_CODE_PROJECT_APPROVAL + "）办结通过");
        a.setApprovalTime(new Date());
        projectApprovalMapper.insert(a);
    }

    /**
     * 生成项目编号：HKYGS + 年份4位 + - + 类别 + [Z专项] + 流水（不补零）。
     * 例如 {@code HKYGS2026-C1}、专项 {@code HKYGS2026-CZ1}。
     */
    private String generateProjectNoInternal(String projectCategory, String projectKind, boolean specialProject) {
        synchronized (PROJECT_NO_GENERATE_LOCK) {
            String prefix = RpmProjectNoGenerator.buildPrefix(Year.now().getValue(), projectCategory, projectKind, specialProject);
            List<RpmProject> existsList = baseMapper.selectList(
                Wrappers.<RpmProject>lambdaQuery()
                    .select(RpmProject::getProjectNo)
                    .likeRight(RpmProject::getProjectNo, prefix));
            List<String> nos = existsList.stream()
                .map(RpmProject::getProjectNo)
                .filter(StringUtils::isNotBlank)
                .toList();
            int seq = RpmProjectNoGenerator.maxSequence(nos, prefix) + 1;
            int retry = 0;
            while (retry < 8) {
                String candidate = RpmProjectNoGenerator.format(prefix, seq);
                long exists = baseMapper.selectCount(
                    Wrappers.<RpmProject>lambdaQuery().eq(RpmProject::getProjectNo, candidate));
                if (exists == 0) {
                    return candidate;
                }
                retry++;
                seq++;
            }
            throw RpmApprovalErrorMessages.projectNoGenerateFailed();
        }
    }
}
