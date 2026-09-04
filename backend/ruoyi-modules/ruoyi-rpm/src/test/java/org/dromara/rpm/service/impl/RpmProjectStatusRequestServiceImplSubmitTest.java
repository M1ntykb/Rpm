package org.dromara.rpm.service.impl;

import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestBo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmProjectStatusRequestWorkflowSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 状态变更提交：BE-SVC-05（待审批去重 + 行锁入口 {@link RpmProjectMapper#selectByIdForUpdate(Long)}）。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectStatusRequestServiceImplSubmitTest {

    private static final long PID = 42L;

    @Mock
    private RpmProjectStatusRequestMapper requestMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectStatusRequestWorkflowSupport workflowSupport;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;

    @InjectMocks
    private RpmProjectStatusRequestServiceImpl statusRequestService;

    @Test
    void submitByBo_whenPendingExists_shouldThrowAndNotInsert() {
        RpmProject project = new RpmProject();
        project.setProjectId(PID);
        project.setProjectStatus("IN_PROGRESS");
        project.setLeaderUserId(9L);

        doNothing().when(projectService).ensureEligibleForStatusRequest(PID);
        doNothing().when(projectService).ensureNotCompleted(PID);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(requestMapper.selectCount(any())).thenReturn(1L);

        RpmProjectStatusRequestBo bo = new RpmProjectStatusRequestBo();
        bo.setProjectId(PID);
        bo.setToProjectStatus("SUSPENDED");
        bo.setApplyReason("unit");
        bo.setStartWorkflow(false);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.submitByBo(bo));
            assertEquals(RpmApprovalErrorMessages.STATUS_PENDING_EXISTS, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_STATUS_PENDING_EXISTS, ex.getCode());
        }
        verify(projectMapper).selectByIdForUpdate(PID);
        verify(requestMapper, never()).insert(any(RpmProjectStatusRequest.class));
    }

    @Test
    void submitByBo_whenNoPending_shouldInsert() {
        RpmProject project = new RpmProject();
        project.setProjectId(PID);
        project.setProjectStatus("IN_PROGRESS");
        project.setLeaderUserId(9L);

        doNothing().when(projectService).ensureEligibleForStatusRequest(PID);
        doNothing().when(projectService).ensureNotCompleted(PID);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(requestMapper.selectCount(any())).thenReturn(0L);
        when(requestMapper.insert(any(RpmProjectStatusRequest.class))).thenReturn(1);

        RpmProjectStatusRequestBo bo = new RpmProjectStatusRequestBo();
        bo.setProjectId(PID);
        bo.setToProjectStatus("SUSPENDED");
        bo.setApplyReason("unit");
        bo.setStartWorkflow(false);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(9L);
            assertTrue(statusRequestService.submitByBo(bo));
        }
        verify(projectMapper).selectByIdForUpdate(PID);
        verify(requestMapper).insert(any(RpmProjectStatusRequest.class));
    }

    @Test
    void submitByBo_whenForbiddenTargetStatus_shouldThrowAndNotInsert() {
        RpmProject project = new RpmProject();
        project.setProjectId(PID);
        project.setProjectStatus("IN_PROGRESS");
        project.setLeaderUserId(9L);

        doNothing().when(projectService).ensureEligibleForStatusRequest(PID);
        doNothing().when(projectService).ensureNotCompleted(PID);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);

        RpmProjectStatusRequestBo bo = new RpmProjectStatusRequestBo();
        bo.setProjectId(PID);
        bo.setToProjectStatus("PREPARING");
        bo.setApplyReason("unit");
        bo.setStartWorkflow(false);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.submitByBo(bo));
            assertEquals(RpmApprovalErrorMessages.STATUS_TARGET_FORBIDDEN, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_STATUS_TARGET_FORBIDDEN, ex.getCode());
        }

        verify(projectMapper).selectByIdForUpdate(PID);
        verify(requestMapper, never()).insert(any(RpmProjectStatusRequest.class));
    }

    @Test
    void submitByBo_whenTransitionPairNotAllowed_shouldThrowAndNotInsert() {
        RpmProject project = new RpmProject();
        project.setProjectId(PID);
        project.setProjectStatus("IN_PROGRESS");
        project.setLeaderUserId(9L);

        doNothing().when(projectService).ensureEligibleForStatusRequest(PID);
        doNothing().when(projectService).ensureNotCompleted(PID);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);

        RpmProjectStatusRequestBo bo = new RpmProjectStatusRequestBo();
        bo.setProjectId(PID);
        bo.setToProjectStatus("COMPLETED");
        bo.setApplyReason("unit");
        bo.setStartWorkflow(false);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.submitByBo(bo));
            assertEquals(RpmApprovalErrorMessages.STATUS_TRANSITION_NOT_ALLOWED, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_STATUS_TRANSITION_NOT_ALLOWED, ex.getCode());
        }

        verify(projectMapper).selectByIdForUpdate(PID);
        verify(requestMapper, never()).insert(any(RpmProjectStatusRequest.class));
    }

    @Test
    void submitByBo_whenProjectNotFound_shouldThrowWithCode() {
        doNothing().when(projectService).ensureEligibleForStatusRequest(PID);
        doNothing().when(projectService).ensureNotCompleted(PID);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(null);

        RpmProjectStatusRequestBo bo = new RpmProjectStatusRequestBo();
        bo.setProjectId(PID);
        bo.setToProjectStatus("SUSPENDED");
        bo.setApplyReason("unit");
        bo.setStartWorkflow(false);

        ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.submitByBo(bo));
        assertEquals(RpmApprovalErrorMessages.PROJECT_NOT_FOUND, ex.getMessage());
        assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
    }

    @Test
    void submitByBo_whenLoginUserMissing_shouldThrowWithCode() {
        RpmProject project = new RpmProject();
        project.setProjectId(PID);
        project.setProjectStatus("IN_PROGRESS");
        project.setLeaderUserId(9L);

        doNothing().when(projectService).ensureEligibleForStatusRequest(PID);
        doNothing().when(projectService).ensureNotCompleted(PID);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);

        RpmProjectStatusRequestBo bo = new RpmProjectStatusRequestBo();
        bo.setProjectId(PID);
        bo.setToProjectStatus("SUSPENDED");
        bo.setApplyReason("unit");
        bo.setStartWorkflow(false);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(null);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.submitByBo(bo));
            assertEquals(RpmApprovalErrorMessages.NOT_LOGGED_IN, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_NOT_LOGGED_IN, ex.getCode());
        }
    }

    @Test
    void submitByBo_whenSubmitterForbidden_shouldThrowWithCode() {
        RpmProject project = new RpmProject();
        project.setProjectId(PID);
        project.setProjectStatus("IN_PROGRESS");
        project.setLeaderUserId(9L);
        project.setCreateBy(9L);

        doNothing().when(projectService).ensureEligibleForStatusRequest(PID);
        doNothing().when(projectService).ensureNotCompleted(PID);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);

        RpmProjectStatusRequestBo bo = new RpmProjectStatusRequestBo();
        bo.setProjectId(PID);
        bo.setToProjectStatus("SUSPENDED");
        bo.setApplyReason("unit");
        bo.setStartWorkflow(false);

        LoginUser user = new LoginUser();
        user.setUserId(100L);
        user.setRolePermission(Set.of("common"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.submitByBo(bo));
            assertEquals(RpmApprovalErrorMessages.STATUS_SUBMITTER_FORBIDDEN, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_STATUS_SUBMITTER_FORBIDDEN, ex.getCode());
        }
    }

    @Test
    void submitByBo_whenFlowStartFails_shouldThrowAndNotDegrade() {
        RpmProject project = new RpmProject();
        project.setProjectId(PID);
        project.setProjectStatus("IN_PROGRESS");
        project.setLeaderUserId(9L);

        doNothing().when(projectService).ensureEligibleForStatusRequest(PID);
        doNothing().when(projectService).ensureNotCompleted(PID);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(requestMapper.selectCount(any())).thenReturn(0L);
        when(requestMapper.insert(any(RpmProjectStatusRequest.class))).thenReturn(1);
        when(workflowSupport.buildStartProcessDto(any(), any())).thenReturn(new StartProcessDTO());
        when(workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(any()))
            .thenThrow(new IllegalStateException("SQL: SELECT * FROM flow_instance"));

        RpmProjectStatusRequestBo bo = new RpmProjectStatusRequestBo();
        bo.setProjectId(PID);
        bo.setToProjectStatus("SUSPENDED");
        bo.setApplyReason("unit");
        bo.setStartWorkflow(true);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(9L);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.submitByBo(bo));
            assertEquals(RpmApprovalErrorMessages.CODE_STATUS_FLOW_START_FAILED, ex.getCode());
            assertTrue(ex.getMessage() == null || !ex.getMessage().contains("SELECT"));
        }
    }
}
