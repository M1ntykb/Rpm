package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmProjectClosureWorkflowSupport;
import org.dromara.rpm.service.support.RpmProjectGuardErrorMessages;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowVariableSupport;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * {@link RpmProjectServiceImpl} 项目状态类守卫：BE-SVC-03 及同结构的
 * {@link RpmProjectServiceImpl#ensureInProgress(Long)}、
 * {@link RpmProjectServiceImpl#ensureNotCompleted(Long)}、
 * {@link RpmProjectServiceImpl#ensureInProgressOrCompleted(Long)}。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplEnsureEligibleForStatusRequestTest {

    private static final long PID = 1L;

    @Mock
    private RpmProjectMapper baseMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private org.dromara.rpm.service.IRpmProjectDashboardService dashboardQueryService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectTraceService traceQueryService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectExportService exportService;
    @Mock
    private org.dromara.rpm.service.support.RpmProjectWorkflowCoordinator workflowCoordinator;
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
    private org.dromara.rpm.service.support.applyform.RpmApplyFormDataQualitySupport applyFormDataQualitySupport;

    @InjectMocks
    private RpmProjectServiceImpl projectService;

    @BeforeEach
    void runSlaveTxInline() {
        lenient().doAnswer(inv -> {
            inv.getArgument(0, Runnable.class).run();
            return null;
        }).when(slaveTransactionHelper).runInNewSlaveTransaction(any());
    }

    @Test
    void missingProject_shouldThrow() {
        when(baseMapper.selectById(PID)).thenReturn(null);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureEligibleForStatusRequest(PID));
        assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
    }

    @Test
    void draftApply_shouldThrow() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("0");
        p.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(PID)).thenReturn(p);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureEligibleForStatusRequest(PID));
        assertEquals(RpmProjectGuardErrorMessages.CODE_STATUS_REQUEST_DRAFT, ex.getCode());
    }

    @Test
    void terminalCompleted_shouldThrow() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("2");
        p.setProjectStatus("COMPLETED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureEligibleForStatusRequest(PID));
        assertEquals(RpmProjectGuardErrorMessages.CODE_STATUS_REQUEST_TERMINAL, ex.getCode());
    }

    @Test
    void terminalClosed_shouldThrow() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("1");
        p.setProjectStatus("CLOSED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertThrows(ServiceException.class, () -> projectService.ensureEligibleForStatusRequest(PID));
    }

    @Test
    void terminalArchived_shouldThrow() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("1");
        p.setProjectStatus("ARCHIVED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertThrows(ServiceException.class, () -> projectService.ensureEligibleForStatusRequest(PID));
    }

    @Test
    void formalInProgress_shouldPass() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("2");
        p.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureEligibleForStatusRequest(PID));
    }

    @Test
    void preApplySuspended_shouldPass() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("1");
        p.setProjectStatus("SUSPENDED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureEligibleForStatusRequest(PID));
    }

    @Test
    void ensureInProgress_missingProject_shouldThrow() {
        when(baseMapper.selectById(PID)).thenReturn(null);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureInProgress(PID));
        assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
    }

    @Test
    void ensureInProgress_notInProgress_shouldThrow() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("SUSPENDED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureInProgress(PID));
        assertEquals(RpmProjectGuardErrorMessages.CODE_NOT_IN_PROGRESS, ex.getCode());
    }

    @Test
    void ensureInProgress_inProgress_shouldPass() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureInProgress(PID));
    }

    @Test
    void ensureNotCompleted_missingProject_shouldThrow() {
        when(baseMapper.selectById(PID)).thenReturn(null);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureNotCompleted(PID));
        assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
    }

    @Test
    void ensureNotCompleted_terminal_shouldThrow() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("COMPLETED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureNotCompleted(PID));
        assertEquals(RpmProjectGuardErrorMessages.CODE_IN_RESEARCH_WRITE_FORBIDDEN, ex.getCode());
    }

    @Test
    void ensureNotCompleted_inProgress_shouldPass() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureNotCompleted(PID));
    }

    @Test
    void ensureInProgressOrCompleted_missingProject_shouldThrow() {
        when(baseMapper.selectById(PID)).thenReturn(null);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureInProgressOrCompleted(PID));
        assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
    }

    @Test
    void ensureInProgressOrCompleted_unknownStatus_shouldThrow() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("UNKNOWN_STATUS");
        when(baseMapper.selectById(PID)).thenReturn(p);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureInProgressOrCompleted(PID));
        assertEquals(RpmProjectGuardErrorMessages.CODE_IN_RESEARCH_READ_FORBIDDEN, ex.getCode());
    }

    @Test
    void ensureInProgressOrCompleted_inProgress_shouldPass() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureInProgressOrCompleted(PID));
    }

    @Test
    void ensureInProgressOrCompleted_completedReadAllowed_shouldPass() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("COMPLETED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureInProgressOrCompleted(PID));
    }

    @Test
    void ensureInProgressOrCompleted_preparing_shouldPass() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("PREPARING");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureInProgressOrCompleted(PID));
    }

    @Test
    void ensureInProgressOrCompleted_archivedReadAllowed_shouldPass() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("ARCHIVED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureInProgressOrCompleted(PID));
    }

    @Test
    void ensureInProgressOrCompleted_pendingAcceptance_shouldPass() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("PENDING_ACCEPTANCE");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureInProgressOrCompleted(PID));
    }

    @Test
    void ensureInProgressOrCompleted_approving_shouldPass() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("APPROVING");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureInProgressOrCompleted(PID));
    }

    @Test
    void ensureInProgressOrCompleted_changing_shouldPass() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("CHANGING");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureInProgressOrCompleted(PID));
    }

    /** 非 "0" 的申报状态均不视为草稿；null 时不触发草稿分支 */
    @Test
    void ensureEligibleForStatusRequest_nullApplyStatusNonDraft_shouldPass() {
        RpmProject p = new RpmProject();
        p.setApplyStatus(null);
        p.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(PID)).thenReturn(p);
        assertDoesNotThrow(() -> projectService.ensureEligibleForStatusRequest(PID));
    }

    @Test
    void ensureNotCompleted_closed_shouldThrow() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("CLOSED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureNotCompleted(PID));
        assertEquals(RpmProjectGuardErrorMessages.CODE_IN_RESEARCH_WRITE_FORBIDDEN, ex.getCode());
    }

    @Test
    void ensureNotCompleted_archived_shouldThrow() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("ARCHIVED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureNotCompleted(PID));
        assertEquals(RpmProjectGuardErrorMessages.CODE_IN_RESEARCH_WRITE_FORBIDDEN, ex.getCode());
    }

    @Test
    void ensureProjectFileWritable_archived_shouldThrow520711() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("ARCHIVED");
        when(baseMapper.selectById(PID)).thenReturn(p);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.ensureProjectFileWritable(PID));
        assertEquals(RpmProjectGuardErrorMessages.CODE_PROJECT_FILE_WRITE_FORBIDDEN, ex.getCode());
    }
}
