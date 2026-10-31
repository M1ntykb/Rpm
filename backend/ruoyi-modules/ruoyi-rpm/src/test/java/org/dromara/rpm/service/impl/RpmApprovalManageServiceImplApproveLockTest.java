package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmApprovalSubmitBo;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectCorrectionService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import org.dromara.workflow.service.IFlwInstanceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 审批管理「办理」：项目行首读使用 {@link RpmProjectMapper#selectByIdForUpdate(Long)}。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApprovalManageServiceImplApproveLockTest {

    private static final long PID = 55L;

    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectApprovalMapper approvalMapper;
    @Mock
    private ObjectProvider<IFlwInstanceService> flwInstanceServiceProvider;
    @Mock
    private IFlwInstanceService flwInstanceService;
    @Mock
    private RpmWorkflowOutboxPublisher workflowOutboxPublisher;
    @Mock
    private IRpmProjectCorrectionService correctionService;

    @InjectMocks
    private RpmApprovalManageServiceImpl approvalManageService;

    @BeforeEach
    void setupDefaultWorkflowProvider() {
        lenient().when(flwInstanceServiceProvider.getIfAvailable()).thenReturn(null);
    }

    @Test
    void approve_whenDraftApply_shouldRejectAfterLockedRead() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setApplyStatus("0");
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(p);

        RpmApprovalSubmitBo bo = new RpmApprovalSubmitBo();
        bo.setProjectId(PID);
        bo.setApproveResult("PASS");

        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_admin"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class, () -> approvalManageService.approve(bo));
            assertEquals(RpmApprovalErrorMessages.PROJECT_NOT_IN_APPROVAL_STAGE, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_IN_APPROVAL_STAGE, ex.getCode());
        }

        verify(projectMapper).selectByIdForUpdate(PID);
    }

    @Test
    void approve_whenFormalApplyHasFlowInstance_shouldRejectManualApprove() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setApplyStatus("2");
        p.setFlowInstanceId(9001L);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(p);

        RpmApprovalSubmitBo bo = new RpmApprovalSubmitBo();
        bo.setProjectId(PID);
        bo.setApproveResult("PASS");

        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_admin"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getUserId).thenReturn(1L);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class, () -> approvalManageService.approve(bo));
            assertEquals(RpmApprovalErrorMessages.MANUAL_APPROVAL_FORBIDDEN_BY_FLOW, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_MANUAL_APPROVAL_FORBIDDEN_BY_FLOW, ex.getCode());
        }

        verify(projectMapper).selectByIdForUpdate(PID);
        verify(approvalMapper, never()).insert(org.mockito.ArgumentMatchers.any(org.dromara.rpm.domain.RpmProjectApproval.class));
    }

    @Test
    void approve_whenProjectNotFound_shouldThrowWithCode() {
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(null);

        RpmApprovalSubmitBo bo = new RpmApprovalSubmitBo();
        bo.setProjectId(PID);
        bo.setApproveResult("PASS");

        ServiceException ex = assertThrows(ServiceException.class, () -> approvalManageService.approve(bo));
        assertEquals(RpmApprovalErrorMessages.PROJECT_NOT_FOUND, ex.getMessage());
        assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
    }

    @Test
    void approve_whenUserIdMissing_shouldThrowNotLoggedIn() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setApplyStatus("1");
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(p);

        RpmApprovalSubmitBo bo = new RpmApprovalSubmitBo();
        bo.setProjectId(PID);
        bo.setApproveResult("PASS");

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(null);
            ServiceException ex = assertThrows(ServiceException.class, () -> approvalManageService.approve(bo));
            assertEquals(RpmApprovalErrorMessages.NOT_LOGGED_IN, ex.getMessage());
            assertEquals(RpmApprovalErrorMessages.CODE_NOT_LOGGED_IN, ex.getCode());
        }

        verify(projectMapper).selectByIdForUpdate(PID);
        verify(approvalMapper, never()).insert(org.mockito.ArgumentMatchers.any(org.dromara.rpm.domain.RpmProjectApproval.class));
    }

    /**
     * 正式申报人工驳回：项目回到预申报且需清空流程实例关联（超管可走手工审批通道以便完成落库与回归断言）。
     */
    @Test
    void approve_whenFormalApplyReject_shouldClearFlowInstanceId() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setProjectName("测试项目");
        p.setApplyStatus("2");
        p.setFlowInstanceId(9001L);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(projectMapper.updateById(any(RpmProject.class))).thenReturn(1);
        when(flwInstanceServiceProvider.getIfAvailable()).thenReturn(flwInstanceService);

        RpmApprovalSubmitBo bo = new RpmApprovalSubmitBo();
        bo.setProjectId(PID);
        bo.setApproveResult("REJECT");
        bo.setRemark("材料不齐，退回预申报");

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(1L);
            assertTrue(approvalManageService.approve(bo));
        }

        verify(flwInstanceService).terminateInstanceInternal(eq(9001L), anyString());

        ArgumentCaptor<RpmProject> projectCaptor = ArgumentCaptor.forClass(RpmProject.class);
        verify(projectMapper).updateById(projectCaptor.capture());
        RpmProject updated = projectCaptor.getValue();
        assertNull(updated.getFlowInstanceId());
        assertEquals("1", updated.getApplyStatus());
        assertEquals("PREPARING", updated.getProjectStatus());
    }

    @Test
    void approve_whenFormalApplyRejectWithFlow_asRpmAdmin_shouldTerminateInstance() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setProjectName("科研");
        p.setApplyStatus("2");
        p.setFlowInstanceId(777L);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(projectMapper.updateById(any(RpmProject.class))).thenReturn(1);
        when(flwInstanceServiceProvider.getIfAvailable()).thenReturn(flwInstanceService);

        RpmApprovalSubmitBo bo = new RpmApprovalSubmitBo();
        bo.setProjectId(PID);
        bo.setApproveResult("REJECT");
        bo.setRemark("不符合申报要求");

        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_admin"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getUserId).thenReturn(2L);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            assertTrue(approvalManageService.approve(bo));
        }

        verify(flwInstanceService).terminateInstanceInternal(eq(777L), contains("备注"));
    }

    @Test
    void approve_whenFormalApplyReject_withoutWorkflowBean_shouldStillClearProjectOnly() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setProjectName("无流程模块");
        p.setApplyStatus("2");
        p.setFlowInstanceId(333L);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(projectMapper.updateById(any(RpmProject.class))).thenReturn(1);

        RpmApprovalSubmitBo bo = new RpmApprovalSubmitBo();
        bo.setProjectId(PID);
        bo.setApproveResult("REJECT");
        bo.setRemark("无流程模块驳回");

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(1L);
            assertTrue(approvalManageService.approve(bo));
        }

        verify(flwInstanceService, never()).terminateInstanceInternal(any(), anyString());

        ArgumentCaptor<RpmProject> projectCaptor = ArgumentCaptor.forClass(RpmProject.class);
        verify(projectMapper).updateById(projectCaptor.capture());
        assertNull(projectCaptor.getValue().getFlowInstanceId());
    }
}
