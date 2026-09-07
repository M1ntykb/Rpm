package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.service.support.RpmProcessTraceWorkflowSupport;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectStatusLog;
import org.dromara.rpm.domain.RpmProjectTerminate;
import org.dromara.rpm.domain.constant.RpmProjectTerminateStatus;
import org.dromara.rpm.service.support.RpmBudgetVersionRules;
import org.dromara.rpm.service.support.RpmHistoricalArchiveConstants;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.mapper.RpmProjectTerminateMapper;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmProjectClosureWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowVariableSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplTraceFilterTest {

    @Mock
    private RpmProjectMapper baseMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private org.dromara.rpm.service.IRpmProjectDashboardService dashboardQueryService;
    @Mock
    private RpmProjectStatusLogMapper statusLogMapper;
    @Mock
    private RpmProjectStatusLogService projectStatusLogService;
    @Mock
    private RpmProjectApprovalMapper projectApprovalMapper;
    @Mock
    private RpmProjectApplyMapper projectApplyMapper;
    @Mock
    private RpmBudgetExecutionMapper budgetExecutionMapper;
    @Mock
    private RpmAchievementMapper achievementMapper;
    @Mock
    private RpmProjectMilestoneMapper milestoneMapper;
    @Mock
    private RpmProjectMemberMapper projectMemberMapper;
    @Mock
    private RpmProjectFileMapper projectFileMapper;
    @Mock
    private RpmProjectPeriodRecordMapper periodRecordMapper;
    @Mock
    private RpmProjectDocTypeMapper projectDocTypeMapper;
    @Mock
    private IRpmApplyValidationService applyValidationService;
    @Mock
    private RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;
    @Mock
    private RpmWorkflowVariableSupport workflowVariableSupport;
    @Mock
    private RpmProjectClosureRequestMapper projectClosureRequestMapper;
    @Mock
    private RpmProjectClosureWorkflowSupport closureWorkflowSupport;
    @Mock
    private RpmSlaveTransactionHelper slaveTransactionHelper;
    @Mock
    private RpmProjectBudgetMapper projectBudgetMapper;
    @Mock
    private RpmProjectChangeMapper projectChangeMapper;
    @Mock
    private RpmProjectStatusRequestMapper projectStatusRequestMapper;
    @Mock
    private RpmProjectTerminateMapper projectTerminateMapper;
    @Mock
    private RpmProjectAcceptanceMapper projectAcceptanceMapper;
    @Mock
    private ObjectProvider<RpmProcessTraceWorkflowSupport> processTraceWorkflowSupportProvider;
    @Mock
    private ObjectProvider<IRpmProjectService> projectQueryServiceProvider;
    @Mock
    private IRpmProjectService projectQueryService;
    @Mock
    private org.dromara.rpm.service.support.applyform.RpmApplyFormDataQualitySupport applyFormDataQualitySupport;

    private RpmProjectTraceServiceImpl traceService;

    @BeforeEach
    void runSlaveTxInline() {
        traceService = new RpmProjectTraceServiceImpl(
            baseMapper,
            statusLogMapper,
            projectApprovalMapper,
            budgetExecutionMapper,
            projectBudgetMapper,
            projectChangeMapper,
            projectStatusRequestMapper,
            projectTerminateMapper,
            projectAcceptanceMapper,
            achievementMapper,
            milestoneMapper,
            projectFileMapper,
            periodRecordMapper,
            projectDocTypeMapper,
            processTraceWorkflowSupportProvider,
            projectQueryServiceProvider
        );
        lenient().doAnswer(inv -> {
            inv.getArgument(0, Runnable.class).run();
            return null;
        }).when(slaveTransactionHelper).runInNewSlaveTransaction(any());
        lenient().when(projectChangeMapper.selectList(any())).thenReturn(List.of());
        lenient().when(projectStatusRequestMapper.selectList(any())).thenReturn(List.of());
        lenient().when(periodRecordMapper.selectList(any())).thenReturn(List.of());
        lenient().when(projectFileMapper.selectList(any())).thenReturn(List.of());
        lenient().when(achievementMapper.selectList(any())).thenReturn(List.of());
        lenient().when(budgetExecutionMapper.selectList(any())).thenReturn(List.of());
        lenient().when(milestoneMapper.selectList(any())).thenReturn(List.of());
        lenient().when(projectTerminateMapper.selectList(any())).thenReturn(List.of());
        lenient().when(projectAcceptanceMapper.selectList(any())).thenReturn(List.of());
        lenient().when(projectBudgetMapper.selectList(any())).thenReturn(List.of());
        lenient().when(processTraceWorkflowSupportProvider.getIfAvailable()).thenReturn(null);
        lenient().when(projectQueryServiceProvider.getObject()).thenReturn(projectQueryService);
        lenient().doNothing().when(projectQueryService).ensureInProgressOrCompleted(any());
    }

    @Test
    void listProjectStatusLogs_missingProject_shouldThrow() {
        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(1001L);
        when(baseMapper.selectById(1001L)).thenReturn(null);
        ServiceException ex = assertThrows(ServiceException.class, () -> traceService.listProjectStatusLogs(bo));
        assertEquals("项目不存在", ex.getMessage());
    }

    @Test
    void listProcessTrace_traceTypeFilter_shouldKeepStatusLogsOnly() {
        long projectId = 1002L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);

        RpmProjectStatusLog statusLog = new RpmProjectStatusLog();
        statusLog.setLogId(1L);
        statusLog.setProjectId(projectId);
        statusLog.setChangeType("PROJECT_STATUS");
        statusLog.setFieldCode("project_status");
        statusLog.setBeforeValue("IN_PROGRESS");
        statusLog.setAfterValue("SUSPENDED");
        statusLog.setOperatorId(2001L);
        statusLog.setOperateTime(new Date());
        when(statusLogMapper.selectList(any())).thenReturn(List.of(statusLog));

        RpmProjectApproval approval = new RpmProjectApproval();
        approval.setApprovalId(2L);
        approval.setProjectId(projectId);
        approval.setApprovalStage("FORMAL_APPLY");
        approval.setApprovalResult("1");
        approval.setApproverUserId(2003L);
        approval.setApprovalTime(new Date());
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of(approval));

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("STATUS_LOG");

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals("STATUS_LOG", traces.get(0).getTraceType());
        assertEquals(2001L, traces.get(0).getOperatorUserId());
    }

    @Test
    void listProcessTrace_operateTimeBeginFilter_shouldDropOldRows() {
        long projectId = 1003L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);

        Date oldTime = new Date(System.currentTimeMillis() - 120_000);
        Date newTime = new Date(System.currentTimeMillis() - 10_000);

        RpmProjectStatusLog oldLog = new RpmProjectStatusLog();
        oldLog.setLogId(11L);
        oldLog.setProjectId(projectId);
        oldLog.setChangeType("PROJECT_STATUS");
        oldLog.setOperateTime(oldTime);
        oldLog.setOperatorId(2001L);

        RpmProjectStatusLog newLog = new RpmProjectStatusLog();
        newLog.setLogId(12L);
        newLog.setProjectId(projectId);
        newLog.setChangeType("PROJECT_STATUS");
        newLog.setOperateTime(newTime);
        newLog.setOperatorId(2002L);

        when(statusLogMapper.selectList(any())).thenReturn(List.of(oldLog, newLog));
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("STATUS_LOG");
        bo.setOperateTimeBegin(new Date(System.currentTimeMillis() - 30_000));

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals(12L, traces.get(0).getRefId());
    }

    @Test
    void listProcessTrace_operateTimeEndFilter_shouldDropNewRows() {
        long projectId = 1004L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);

        Date oldTime = new Date(System.currentTimeMillis() - 120_000);
        Date newTime = new Date(System.currentTimeMillis() - 10_000);

        RpmProjectStatusLog oldLog = new RpmProjectStatusLog();
        oldLog.setLogId(21L);
        oldLog.setProjectId(projectId);
        oldLog.setChangeType("PROJECT_STATUS");
        oldLog.setOperateTime(oldTime);
        oldLog.setOperatorId(2011L);

        RpmProjectStatusLog newLog = new RpmProjectStatusLog();
        newLog.setLogId(22L);
        newLog.setProjectId(projectId);
        newLog.setChangeType("PROJECT_STATUS");
        newLog.setOperateTime(newTime);
        newLog.setOperatorId(2012L);

        when(statusLogMapper.selectList(any())).thenReturn(List.of(oldLog, newLog));
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("STATUS_LOG");
        bo.setOperateTimeEnd(new Date(System.currentTimeMillis() - 30_000));

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals(21L, traces.get(0).getRefId());
    }

    @Test
    void listProcessTrace_maxRows_shouldLimitResultSize() {
        long projectId = 1005L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);

        RpmProjectStatusLog log1 = new RpmProjectStatusLog();
        log1.setLogId(31L);
        log1.setProjectId(projectId);
        log1.setChangeType("PROJECT_STATUS");
        log1.setOperateTime(new Date(System.currentTimeMillis() - 30_000));

        RpmProjectStatusLog log2 = new RpmProjectStatusLog();
        log2.setLogId(32L);
        log2.setProjectId(projectId);
        log2.setChangeType("PROJECT_STATUS");
        log2.setOperateTime(new Date(System.currentTimeMillis() - 10_000));

        when(statusLogMapper.selectList(any())).thenReturn(List.of(log1, log2));
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("STATUS_LOG");
        bo.setMaxRows(1);

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals(32L, traces.get(0).getRefId());
    }

    @Test
    void listProcessTrace_workflowTaskFilter_shouldKeepWorkflowOnly() {
        long projectId = 1006L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);
        when(statusLogMapper.selectList(any())).thenReturn(List.of());
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        RpmProcessTraceWorkflowSupport workflowSupport = org.mockito.Mockito.mock(RpmProcessTraceWorkflowSupport.class);
        when(processTraceWorkflowSupportProvider.getIfAvailable()).thenReturn(workflowSupport);

        RpmProjectProcessTraceVo workflowRow = new RpmProjectProcessTraceVo();
        workflowRow.setTraceType(RpmProcessTraceWorkflowSupport.TRACE_TYPE_WORKFLOW_TASK);
        workflowRow.setRefId(801L);
        workflowRow.setProjectId(projectId);
        workflowRow.setOccurTime(new Date());
        when(workflowSupport.listWorkflowTraces(any())).thenReturn(List.of(workflowRow));

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType(RpmProcessTraceWorkflowSupport.TRACE_TYPE_WORKFLOW_TASK);

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals(RpmProcessTraceWorkflowSupport.TRACE_TYPE_WORKFLOW_TASK, traces.get(0).getTraceType());
    }

    @Test
    void listProcessTrace_milestoneFilter_shouldIncludeCreateAndComplete() {
        long projectId = 1007L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);
        when(statusLogMapper.selectList(any())).thenReturn(List.of());
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        Date createTime = new Date(System.currentTimeMillis() - 60_000);
        Date actualDate = new Date(System.currentTimeMillis() - 5_000);
        RpmProjectMilestone milestone = new RpmProjectMilestone();
        milestone.setMilestoneId(901L);
        milestone.setProjectId(projectId);
        milestone.setMilestoneName("中期检查");
        milestone.setMilestoneStatus("2");
        milestone.setCreateTime(createTime);
        milestone.setCreateBy(2001L);
        milestone.setActualDate(actualDate);
        milestone.setUpdateBy(2002L);
        when(milestoneMapper.selectList(any())).thenReturn(List.of(milestone));

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("MILESTONE");

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(2, traces.size());
        assertEquals("MILESTONE", traces.get(0).getTraceType());
        assertEquals("完成里程碑 · 中期检查", traces.get(0).getTitle());
        assertEquals("登记里程碑 · 中期检查", traces.get(1).getTitle());
    }

    @Test
    void listProcessTrace_terminateRequestFilter_shouldIncludeSubmitAndFinish() {
        long projectId = 1008L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);
        when(statusLogMapper.selectList(any())).thenReturn(List.of());
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        Date submitTime = new Date(System.currentTimeMillis() - 30_000);
        Date finishTime = new Date(System.currentTimeMillis() - 5_000);
        RpmProjectTerminate terminate = new RpmProjectTerminate();
        terminate.setTerminateId(1001L);
        terminate.setProjectId(projectId);
        terminate.setApplyReason("经费无法继续");
        terminate.setTerminateStatus(RpmProjectTerminateStatus.APPROVED);
        terminate.setSubmitTime(submitTime);
        terminate.setSubmitUserId(2001L);
        terminate.setFinishTime(finishTime);
        terminate.setApproveUserId(2003L);
        when(projectTerminateMapper.selectList(any())).thenReturn(List.of(terminate));

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("TERMINATE_REQUEST");

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(2, traces.size());
        assertEquals("项目终止审批 · 通过", traces.get(0).getTitle());
        assertEquals("提交项目终止申请", traces.get(1).getTitle());
    }

    @Test
    void listProcessTrace_archiveLog_shouldUseArchiveTraceType() {
        long projectId = 1009L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("ARCHIVED");
        when(baseMapper.selectById(projectId)).thenReturn(project);

        RpmProjectStatusLog archiveLog = new RpmProjectStatusLog();
        archiveLog.setLogId(501L);
        archiveLog.setProjectId(projectId);
        archiveLog.setChangeType(RpmHistoricalArchiveConstants.CHANGE_TYPE_ARCHIVE_CONFIRM);
        archiveLog.setBeforeValue("HISTORICAL_DRAFT");
        archiveLog.setAfterValue("ARCHIVED");
        archiveLog.setChangeReason("历史项目补录确认归档");
        archiveLog.setOperatorId(2003L);
        archiveLog.setOperateTime(new Date());
        when(statusLogMapper.selectList(any())).thenReturn(List.of(archiveLog));
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("ARCHIVE");

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals("ARCHIVE", traces.get(0).getTraceType());
        assertEquals("历史项目确认归档", traces.get(0).getTitle());
    }

    @Test
    void listProcessTrace_budgetRevisionFilter_shouldIncludeCreateAndLock() {
        long projectId = 1010L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);
        when(statusLogMapper.selectList(any())).thenReturn(List.of());
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        Date createTime = new Date(System.currentTimeMillis() - 40_000);
        Date submitTime = new Date(System.currentTimeMillis() - 20_000);
        Date lockTime = new Date(System.currentTimeMillis() - 5_000);
        RpmProjectBudget budget = new RpmProjectBudget();
        budget.setBudgetId(701L);
        budget.setProjectId(projectId);
        budget.setVersionNo(2);
        budget.setBudgetName("2024年度预算");
        budget.setTotalAmount(new java.math.BigDecimal("120000"));
        budget.setBudgetStatus(RpmBudgetVersionRules.STATUS_LOCKED);
        budget.setCreateTime(createTime);
        budget.setCreateBy(2001L);
        budget.setUpdateBy(2003L);
        budget.setUpdateTime(submitTime);
        budget.setLockTime(lockTime);
        when(projectBudgetMapper.selectList(any())).thenReturn(List.of(budget));

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("BUDGET_REVISION");

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(3, traces.size());
        assertEquals("锁定预算版本 v2（生效）", traces.get(0).getTitle());
        assertEquals("提交预算版本 v2", traces.get(1).getTitle());
        assertEquals("发起预算变更修订 v2", traces.get(2).getTitle());
    }

    @Test
    void listProcessTrace_closureApplyLog_shouldUseClosureApplyTraceType() {
        long projectId = 1011L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("COMPLETED");
        when(baseMapper.selectById(projectId)).thenReturn(project);

        RpmProjectStatusLog closureLog = new RpmProjectStatusLog();
        closureLog.setLogId(601L);
        closureLog.setProjectId(projectId);
        closureLog.setChangeType("PROJECT_STATUS");
        closureLog.setFieldCode("project_status");
        closureLog.setBeforeValue("IN_PROGRESS");
        closureLog.setAfterValue("COMPLETED");
        closureLog.setChangeReason("在研项目完结");
        closureLog.setOperatorId(2002L);
        closureLog.setOperateTime(new Date());
        when(statusLogMapper.selectList(any())).thenReturn(List.of(closureLog));
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("CLOSURE_APPLY");

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals("CLOSURE_APPLY", traces.get(0).getTraceType());
        assertEquals("在研项目结题完结", traces.get(0).getTitle());
    }

    @Test
    void listProcessTrace_terminateRestoreLog_shouldUseTerminateRestoreTraceType() {
        long projectId = 1012L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);

        RpmProjectStatusLog restoreLog = new RpmProjectStatusLog();
        restoreLog.setLogId(602L);
        restoreLog.setProjectId(projectId);
        restoreLog.setChangeType("PROJECT_STATUS");
        restoreLog.setFieldCode("project_status");
        restoreLog.setBeforeValue("TERMINATED");
        restoreLog.setAfterValue("IN_PROGRESS");
        restoreLog.setChangeReason("科研管理员恢复在研");
        restoreLog.setOperatorId(2003L);
        restoreLog.setOperateTime(new Date());
        when(statusLogMapper.selectList(any())).thenReturn(List.of(restoreLog));
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("TERMINATE_RESTORE");

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals("TERMINATE_RESTORE", traces.get(0).getTraceType());
        assertEquals("终止项目恢复在研", traces.get(0).getTitle());
    }

    @Test
    void listProcessTrace_terminateEffectLog_shouldUseTerminateEffectTraceType() {
        long projectId = 1013L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("TERMINATED");
        when(baseMapper.selectById(projectId)).thenReturn(project);

        RpmProjectStatusLog effectLog = new RpmProjectStatusLog();
        effectLog.setLogId(603L);
        effectLog.setProjectId(projectId);
        effectLog.setChangeType("PROJECT_STATUS");
        effectLog.setFieldCode("project_status");
        effectLog.setBeforeValue("IN_PROGRESS");
        effectLog.setAfterValue("TERMINATED");
        effectLog.setChangeReason("在研项目终止：经费无法继续");
        effectLog.setOperatorId(2003L);
        effectLog.setOperateTime(new Date());
        when(statusLogMapper.selectList(any())).thenReturn(List.of(effectLog));
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of());

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("TERMINATE_EFFECT");

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals("TERMINATE_EFFECT", traces.get(0).getTraceType());
        assertEquals("项目终止生效", traces.get(0).getTitle());
    }

    @Test
    void listProcessTrace_approvalTrace_shouldExposeFlowInstanceId() {
        long projectId = 1012L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);
        when(statusLogMapper.selectList(any())).thenReturn(List.of());

        RpmProjectApproval approval = new RpmProjectApproval();
        approval.setApprovalId(88L);
        approval.setProjectId(projectId);
        approval.setApprovalStage("FORMAL_APPLY");
        approval.setApprovalResult("1");
        approval.setApproverUserId(2003L);
        approval.setApprovalTime(new Date());
        approval.setFlowInstanceId(99001L);
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of(approval));

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("APPROVAL");

        List<RpmProjectProcessTraceVo> traces = traceService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals("APPROVAL", traces.get(0).getTraceType());
        assertEquals(99001L, traces.get(0).getFlowInstanceId());
    }
}
