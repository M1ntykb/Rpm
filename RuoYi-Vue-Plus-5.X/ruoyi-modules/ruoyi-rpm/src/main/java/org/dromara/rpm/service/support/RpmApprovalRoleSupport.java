package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;

import java.util.Set;

/**
 * 审批角色校验公共支持
 */
public final class RpmApprovalRoleSupport {

    private RpmApprovalRoleSupport() {
    }

    public static void assertRpmAdminForStatusChangeApprove() {
        assertRpmAdmin(RpmApprovalErrorMessages.statusChangeApproveForbidden());
    }

    public static void assertRpmAdminForChangeApprove() {
        assertRpmAdmin(RpmApprovalErrorMessages.changeApproveForbidden());
    }

    public static void assertRpmAdminForAcceptanceApprove() {
        assertRpmAdmin(RpmApprovalErrorMessages.acceptanceApproveForbidden());
    }

    public static void assertRpmAdminForTerminateApprove() {
        assertRpmAdmin(RpmApprovalErrorMessages.terminateApproveForbidden());
    }

    private static void assertRpmAdmin(ServiceException forbidden) {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles == null || !roles.contains("rpm_admin")) {
            throw forbidden;
        }
    }
}
