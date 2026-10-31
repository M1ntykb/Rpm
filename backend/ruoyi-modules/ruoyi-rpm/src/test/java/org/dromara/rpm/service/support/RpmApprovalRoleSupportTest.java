package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("dev")
class RpmApprovalRoleSupportTest {

    @Test
    void manager_canApproveChange() {
        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_manager"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            assertDoesNotThrow(RpmApprovalRoleSupport::assertManagerOrAdminForChangeApprove);
        }
    }

    @Test
    void specialist_cannotApproveChange() {
        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_specialist"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class,
                RpmApprovalRoleSupport::assertManagerOrAdminForChangeApprove);
            assertEquals(RpmApprovalErrorMessages.CODE_CHANGE_APPROVE_FORBIDDEN, ex.getCode());
        }
    }

    @Test
    void admin_canConfirmArchive() {
        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_admin"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            assertDoesNotThrow(RpmApprovalRoleSupport::assertAdminForArchiveConfirm);
        }
    }

    @Test
    void manager_cannotConfirmArchive() {
        LoginUser user = new LoginUser();
        user.setRolePermission(Set.of("rpm_manager"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class,
                RpmApprovalRoleSupport::assertAdminForArchiveConfirm);
            assertEquals(RpmProjectLifecycleErrorMessages.CODE_ARCHIVE_CONFIRM_FORBIDDEN, ex.getCode());
        }
    }
}
