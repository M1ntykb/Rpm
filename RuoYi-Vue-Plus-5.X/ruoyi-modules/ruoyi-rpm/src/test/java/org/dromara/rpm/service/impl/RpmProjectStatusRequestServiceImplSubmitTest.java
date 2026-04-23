package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.WorkflowService;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestBo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.service.IRpmProjectService;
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
    private WorkflowService workflowService;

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
            assertEquals("该项目已有待审批的状态变更申请", ex.getMessage());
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
}
