package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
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
import org.dromara.rpm.service.support.RpmProjectClosureWorkflowSupport;
import org.dromara.rpm.service.support.RpmProjectLifecycleErrorMessages;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import org.dromara.rpm.service.support.RpmWorkflowVariableSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 提交预申报/正式申报：行锁入口与重复提交保护（BE-SVC-05 延伸）。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplSubmitApplyIdempotentTest {

    private static final long PID = 1L;

    @Mock
    private RpmProjectMapper baseMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private org.dromara.rpm.service.IRpmProjectDashboardService dashboardQueryService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectTraceService projectTraceService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectExportService projectExportService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectWorkflowCoordinator projectWorkflowCoordinator;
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
    private RpmWorkflowOutboxPublisher workflowOutboxPublisher;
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
    void submitPreApply_nonDraft_shouldRejectAndUseLockedSelect() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("1");
        p.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.submitPreApply(PID));

        assertEquals(RpmProjectLifecycleErrorMessages.CODE_PRE_APPLY_DRAFT_ONLY, ex.getCode());
        verify(baseMapper).selectByIdForUpdate(PID);
    }

    @Test
    void submitFormalApply_nonPre_shouldRejectAndUseLockedSelect() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("0");
        p.setProjectStatus("PREPARING");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.submitFormalApply(PID));

        assertEquals(RpmProjectLifecycleErrorMessages.CODE_FORMAL_APPLY_PRE_REQUIRED, ex.getCode());
        verify(baseMapper).selectByIdForUpdate(PID);
    }

    @Test
    void submitFormalApply_terminalProject_shouldRejectEarly() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("1");
        p.setProjectStatus("ARCHIVED");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.submitFormalApply(PID));

        assertEquals(RpmProjectLifecycleErrorMessages.CODE_FORMAL_APPLY_COMPLETED, ex.getCode());
        verify(baseMapper).selectByIdForUpdate(PID);
    }

    @Test
    void submitFormalApply_whenPreApplyOutboxUnresolved_shouldReject() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("1");
        p.setProjectStatus("PREPARING");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(projectWorkflowCoordinator.hasUnresolvedProjectCommand(PID)).thenReturn(true);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.submitFormalApply(PID));

        assertEquals(RpmProjectLifecycleErrorMessages.CODE_PRE_APPLY_STILL_APPROVING, ex.getCode());
    }
}