package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmApprovalSubmitBo;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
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
            assertEquals("当前项目不在可审批阶段", ex.getMessage());
        }

        verify(projectMapper).selectByIdForUpdate(PID);
    }
}
