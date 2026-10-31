package org.dromara.rpm.service.impl;

import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.bo.RpmProjectSaveBo;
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
import org.dromara.rpm.handler.RpmProjectCorrectionWorkflowHandler;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmProjectClosureWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowVariableSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 事务内写路径：首读项目行使用 {@link RpmProjectMapper#selectByIdForUpdate(Long)}，降低读-改-写竞态。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplWritePathLockTest {

    private static final long PID = 9L;
    private static final String FLOW_RPM_PROJECT_APPROVAL = "rpm_project_approval";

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
    private RpmProjectCorrectionWorkflowHandler correctionHandler;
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
    void updateByBo_missingProject_shouldRejectAndUseLockedSelect() {
        RpmProjectSaveBo bo = new RpmProjectSaveBo();
        bo.setProjectId(PID);
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.updateByBo(bo));

        assertEquals("项目不存在", ex.getMessage());
        verify(baseMapper).selectByIdForUpdate(PID);
    }

    @Test
    void submitComplete_notInProgress_shouldRejectAndUseLockedSelect() {
        RpmProject p = new RpmProject();
        p.setProjectStatus("PREPARING");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.submitComplete(PID));

        assertEquals("仅在研状态项目允许申请完结", ex.getMessage());
        verify(baseMapper).selectByIdForUpdate(PID);
    }

    @Test
    void applyApprovedProjectStatusChange_statusDrift_shouldRejectAndUseLockedSelect() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);

        ServiceException ex = assertThrows(ServiceException.class,
            () -> projectService.applyApprovedProjectStatusChange(PID, "PREPARING", "COMPLETED", ""));

        assertEquals("项目状态已变化，无法完成本次变更，请刷新后重审", ex.getMessage());
        verify(baseMapper).selectByIdForUpdate(PID);
    }

    @Test
    void deleteWithValidByIds_lockMissing_shouldReject() {
        when(baseMapper.selectByIdForUpdate(1L)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class,
            () -> projectService.deleteWithValidByIds(List.of(1L), true));

        assertEquals("无权删除所选项目或数据已不存在", ex.getMessage());
        verify(baseMapper).selectByIdForUpdate(1L);
    }

    @Test
    void deleteWithValidByIds_skipValidation_shouldNotLock() {
        when(baseMapper.deleteByIds(any())).thenReturn(1);

        assertTrue(projectService.deleteWithValidByIds(List.of(1L), false));

        verify(baseMapper, never()).selectByIdForUpdate(any());
    }

    @Test
    void deleteWithValidByIds_draft_shouldLockInSortedOrderThenDelete() {
        RpmProject p2 = draftProject(2L);
        RpmProject p1 = draftProject(1L);
        when(baseMapper.selectByIdForUpdate(1L)).thenReturn(p1);
        when(baseMapper.selectByIdForUpdate(2L)).thenReturn(p2);
        when(baseMapper.deleteByIds(any())).thenReturn(2);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            assertTrue(projectService.deleteWithValidByIds(List.of(2L, 1L), true));
        }

        var inOrder = Mockito.inOrder(baseMapper);
        inOrder.verify(baseMapper).selectByIdForUpdate(1L);
        inOrder.verify(baseMapper).selectByIdForUpdate(2L);
        inOrder.verify(baseMapper).deleteByIds(any());
    }

    @Test
    void handleProjectApprovalEvent_unhandledStatus_shouldUseLockedSelectOnly() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);

        ProcessEvent e = new ProcessEvent();
        e.setFlowCode(FLOW_RPM_PROJECT_APPROVAL);
        e.setBusinessId(String.valueOf(PID));
        e.setStatus("waiting");

        projectService.handleProjectApprovalEvent(e);

        verify(baseMapper).selectByIdForUpdate(PID);
        verify(baseMapper, never()).updateById(any(RpmProject.class));
    }

    @Test
    void handleProjectApprovalEvent_finish_shouldLockThenUpdate() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setProjectNo("RP2026A00001");
        p.setProjectStatus("APPROVING");
        p.setProjectCategory("A");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(projectApprovalMapper.selectCount(any())).thenReturn(1L);
        when(baseMapper.updateById(any(RpmProject.class))).thenReturn(1);

        ProcessEvent e = new ProcessEvent();
        e.setFlowCode(FLOW_RPM_PROJECT_APPROVAL);
        e.setBusinessId(String.valueOf(PID));
        e.setStatus(BusinessStatusEnum.FINISH.getStatus());

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(1L);
            projectService.handleProjectApprovalEvent(e);
        }

        verify(baseMapper).selectByIdForUpdate(PID);
        verify(baseMapper).updateById(any(RpmProject.class));
        verify(projectStatusLogService).save(any(), any(), any(), any(), any(), any(), any(), any());
        verify(projectApprovalMapper, never()).insert(any(RpmProjectApproval.class));
    }

    @Test
    void handleProjectApprovalEvent_back_shouldClearFlowInstanceId() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setApplyStatus("2");
        p.setProjectStatus("APPROVING");
        p.setFlowInstanceId(88001L);
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(baseMapper.updateById(any(RpmProject.class))).thenReturn(1);

        ProcessEvent e = new ProcessEvent();
        e.setFlowCode(FLOW_RPM_PROJECT_APPROVAL);
        e.setBusinessId(String.valueOf(PID));
        e.setStatus("back");

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(1L);
            projectService.handleProjectApprovalEvent(e);
        }

        ArgumentCaptor<RpmProject> captor = ArgumentCaptor.forClass(RpmProject.class);
        verify(baseMapper).updateById(captor.capture());
        RpmProject updated = captor.getValue();
        assertEquals("1", updated.getApplyStatus());
        assertEquals("PREPARING", updated.getProjectStatus());
        assertNull(updated.getFlowInstanceId());
        verify(projectStatusLogService, org.mockito.Mockito.times(2))
            .save(any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void correctionFailureStopsApprovalStateWrite() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setApplyStatus("2");
        p.setProjectStatus("APPROVING");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        ProcessEvent event = new ProcessEvent();
        event.setFlowCode(FLOW_RPM_PROJECT_APPROVAL);
        event.setBusinessId(String.valueOf(PID));
        event.setStatus("back");
        org.mockito.Mockito.doThrow(new ServiceException("补正记录保存失败"))
            .when(correctionHandler).onProcessEvent(event);

        assertThrows(ServiceException.class, () -> projectService.handleProjectApprovalEvent(event));

        assertEquals("APPROVING", p.getProjectStatus());
        verify(baseMapper, never()).updateById(any(RpmProject.class));
    }

    private static RpmProject draftProject(long id) {
        RpmProject p = new RpmProject();
        p.setProjectId(id);
        p.setApplyStatus("0");
        p.setProjectName("t" + id);
        return p;
    }
}
