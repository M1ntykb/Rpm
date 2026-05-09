package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestApproveBo;
import org.dromara.rpm.domain.constant.RpmProjectStatusRequestStatus;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 状态变更手工审批：申请行与项目行均走 {@code selectByIdForUpdate}。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectStatusRequestServiceImplApproveLockTest {

    private static final long RID = 100L;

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
    void approveByBo_whenNotSubmitted_shouldLockRequestOnly() {
        RpmProjectStatusRequest req = new RpmProjectStatusRequest();
        req.setRequestId(RID);
        req.setProjectId(1L);
        req.setRequestStatus(RpmProjectStatusRequestStatus.APPROVED);
        req.setFlowInstanceId(null);
        when(requestMapper.selectByIdForUpdate(RID)).thenReturn(req);

        RpmProjectStatusRequestApproveBo bo = new RpmProjectStatusRequestApproveBo();
        bo.setRequestId(RID);
        bo.setApproved(true);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.approveByBo(bo));
            assertEquals(RpmApprovalErrorMessages.ONLY_SUBMITTED_CAN_APPROVE, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_ONLY_SUBMITTED_CAN_APPROVE, ex.getCode());
        }

        verify(requestMapper).selectByIdForUpdate(RID);
        verify(projectMapper, never()).selectByIdForUpdate(anyLong());
    }

    @Test
    void approveByBo_whenRejectSubmitted_shouldUpdateRejectedAndNotApplyProjectChange() {
        RpmProjectStatusRequest req = new RpmProjectStatusRequest();
        req.setRequestId(RID);
        req.setProjectId(1L);
        req.setRequestStatus(RpmProjectStatusRequestStatus.SUBMITTED);
        req.setFlowInstanceId(null);
        req.setFromProjectStatus("IN_PROGRESS");
        req.setToProjectStatus("SUSPENDED");
        when(requestMapper.selectByIdForUpdate(RID)).thenReturn(req);

        RpmProject project = new RpmProject();
        project.setProjectId(1L);
        project.setProjectStatus("IN_PROGRESS");
        when(projectMapper.selectByIdForUpdate(1L)).thenReturn(project);
        when(requestMapper.updateById(any(RpmProjectStatusRequest.class))).thenReturn(1);

        RpmProjectStatusRequestApproveBo bo = new RpmProjectStatusRequestApproveBo();
        bo.setRequestId(RID);
        bo.setApproved(false);
        bo.setApproveRemark("驳回原因");

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(9L);
            statusRequestService.approveByBo(bo);
        }

        verify(projectMapper).selectByIdForUpdate(1L);
        verify(projectService, never()).applyApprovedProjectStatusChange(anyLong(), any(), any(), any());
        verify(requestMapper).updateById(any(RpmProjectStatusRequest.class));
    }

    @Test
    void approveByBo_whenFromSnapshotIsNull_shouldThrowBusinessErrorInsteadOfNpe() {
        RpmProjectStatusRequest req = new RpmProjectStatusRequest();
        req.setRequestId(RID);
        req.setProjectId(1L);
        req.setRequestStatus(RpmProjectStatusRequestStatus.SUBMITTED);
        req.setFlowInstanceId(null);
        req.setFromProjectStatus(null);
        req.setToProjectStatus("SUSPENDED");
        when(requestMapper.selectByIdForUpdate(RID)).thenReturn(req);

        RpmProject project = new RpmProject();
        project.setProjectId(1L);
        project.setProjectStatus("IN_PROGRESS");
        when(projectMapper.selectByIdForUpdate(1L)).thenReturn(project);

        RpmProjectStatusRequestApproveBo bo = new RpmProjectStatusRequestApproveBo();
        bo.setRequestId(RID);
        bo.setApproved(true);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.approveByBo(bo));
            assertEquals(RpmApprovalErrorMessages.STATUS_SNAPSHOT_MISMATCH, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_STATUS_SNAPSHOT_MISMATCH, ex.getCode());
        }

        verify(requestMapper).selectByIdForUpdate(RID);
        verify(projectMapper).selectByIdForUpdate(1L);
        verify(projectService, never()).applyApprovedProjectStatusChange(anyLong(), any(), any(), any());
    }

    @Test
    void approveByBo_whenRequestNotFound_shouldThrowWithCode() {
        when(requestMapper.selectByIdForUpdate(RID)).thenReturn(null);

        RpmProjectStatusRequestApproveBo bo = new RpmProjectStatusRequestApproveBo();
        bo.setRequestId(RID);
        bo.setApproved(true);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.approveByBo(bo));
            assertEquals(RpmApprovalErrorMessages.REQUEST_NOT_FOUND, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_REQUEST_NOT_FOUND, ex.getCode());
        }

        verify(requestMapper).selectByIdForUpdate(RID);
        verify(projectMapper, never()).selectByIdForUpdate(anyLong());
    }
}
