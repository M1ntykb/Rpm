package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmProjectSaveBo;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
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
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplLifecycleValidationTest {

    private static final long PID = 490003L;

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
    @Mock
    private org.dromara.rpm.service.support.RpmProjectSpecialExtSupport specialExtSupport;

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
    void submitComplete_whenNotInProgress_shouldThrow520813() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("SUSPENDED");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.submitComplete(PID));

        assertEquals(RpmProjectLifecycleErrorMessages.CODE_COMPLETE_IN_PROGRESS_ONLY, ex.getCode());
    }

    @Test
    void insertByBo_standardA_shouldThrow520834() {
        RpmProjectSaveBo bo = new RpmProjectSaveBo();
        bo.setProjectName("非法A类新报");
        bo.setProjectCategory("A");
        bo.setProjectKind(RpmProjectKind.STANDARD);
        bo.setLeaderUserId(1L);
        bo.setUndertakingDeptId(100L);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.insertByBo(bo));

        assertEquals(RpmProjectLifecycleErrorMessages.CODE_NEW_STANDARD_APPLY_MUST_BE_C, ex.getCode());
    }

    @Test
    void submitPreApply_whenNotDraft_shouldThrow520810() {
        RpmProject p = new RpmProject();
        p.setApplyStatus("1");
        p.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.submitPreApply(PID));

        assertEquals(RpmProjectLifecycleErrorMessages.CODE_PRE_APPLY_DRAFT_ONLY, ex.getCode());
    }

    @Test
    void submitPreApply_openTopicMissingExt_shouldThrow520839() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setApplyStatus("0");
        p.setProjectStatus("PREPARING");
        p.setProjectKind(RpmProjectKind.OPEN_TOPIC);
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        org.mockito.Mockito.doThrow(RpmProjectLifecycleErrorMessages.openTopicExtRequired())
            .when(specialExtSupport).assertRequiredOnSubmit(PID, RpmProjectKind.OPEN_TOPIC);

        try (org.mockito.MockedStatic<org.dromara.common.satoken.utils.LoginHelper> login =
                 org.mockito.Mockito.mockStatic(org.dromara.common.satoken.utils.LoginHelper.class)) {
            login.when(org.dromara.common.satoken.utils.LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> projectService.submitPreApply(PID));
            assertEquals(RpmProjectLifecycleErrorMessages.CODE_OPEN_TOPIC_EXT_REQUIRED, ex.getCode());
        }
    }
}
