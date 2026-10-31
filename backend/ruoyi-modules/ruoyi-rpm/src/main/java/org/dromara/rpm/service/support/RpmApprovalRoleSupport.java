package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;

import java.util.Set;

/**
 * 审批角色校验公共支持。
 * <p>手工审批入口与权限矩阵一致：部门负责人（rpm_manager）与科研管理员（rpm_admin）可批；
 * 科研专员不可批（由菜单 perms + 本校验双闸）。</p>
 */
public final class RpmApprovalRoleSupport {

    private static final String ROLE_RPM_MANAGER = "rpm_manager";
    private static final String ROLE_RPM_ADMIN = "rpm_admin";

    private RpmApprovalRoleSupport() {
    }

    public static void assertManagerOrAdminForStatusChangeApprove() {
        assertManagerOrAdmin(RpmApprovalErrorMessages.statusChangeApproveForbidden());
    }

    public static void assertManagerOrAdminForChangeApprove() {
        assertManagerOrAdmin(RpmApprovalErrorMessages.changeApproveForbidden());
    }

    public static void assertManagerOrAdminForAcceptanceApprove() {
        assertManagerOrAdmin(RpmApprovalErrorMessages.acceptanceApproveForbidden());
    }

    public static void assertManagerOrAdminForTerminateApprove() {
        assertManagerOrAdmin(RpmApprovalErrorMessages.terminateApproveForbidden());
    }

    /**
     * 正常 SYSTEM 项目手动确认归档：仅超管或科研管理员 rpm_admin（不含 rpm_manager）。
     */
    public static void assertAdminForArchiveConfirm() {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles == null || !roles.contains(ROLE_RPM_ADMIN)) {
            throw RpmProjectLifecycleErrorMessages.archiveConfirmForbidden();
        }
    }

    private static void assertManagerOrAdmin(ServiceException forbidden) {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles == null
            || (!roles.contains(ROLE_RPM_ADMIN) && !roles.contains(ROLE_RPM_MANAGER))) {
            throw forbidden;
        }
    }
}
