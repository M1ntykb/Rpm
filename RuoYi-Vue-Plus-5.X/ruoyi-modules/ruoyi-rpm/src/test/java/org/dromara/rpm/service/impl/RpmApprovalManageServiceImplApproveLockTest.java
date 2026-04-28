package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmApprovalSubmitBo;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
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

    @InjectMocks
    private RpmApprovalManageServiceImpl approvalManageService;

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
}
