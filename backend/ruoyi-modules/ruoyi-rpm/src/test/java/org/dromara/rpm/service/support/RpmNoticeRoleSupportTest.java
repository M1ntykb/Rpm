package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@Tag("dev")
class RpmNoticeRoleSupportTest {

    @Test
    void specialist_shouldBeRejected() {
        LoginUser user = mock(LoginUser.class);
        when(user.getRolePermission()).thenReturn(Set.of("rpm_specialist"));
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            assertThrows(ServiceException.class, RpmNoticeRoleSupport::assertCanPublishNotice);
        }
    }

    @Test
    void manager_shouldPass() {
        LoginUser user = mock(LoginUser.class);
        when(user.getRolePermission()).thenReturn(Set.of("rpm_manager"));
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            assertDoesNotThrow(RpmNoticeRoleSupport::assertCanPublishNotice);
        }
    }

    @Test
    void superAdmin_shouldPass() {
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            assertDoesNotThrow(RpmNoticeRoleSupport::assertCanPublishNotice);
        }
    }
}
