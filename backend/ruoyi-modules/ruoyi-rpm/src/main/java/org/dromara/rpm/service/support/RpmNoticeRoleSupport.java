package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;

import java.util.Set;

/**
 * 公告发起角色闸：仅部门负责人 / 科研管理员 / 超管可发；科研专员禁止。
 */
public final class RpmNoticeRoleSupport {

    private static final String ROLE_RPM_MANAGER = "rpm_manager";
    private static final String ROLE_RPM_ADMIN = "rpm_admin";
    private static final String ROLE_RPM_SPECIALIST = "rpm_specialist";

    private RpmNoticeRoleSupport() {
    }

    public static void assertCanPublishNotice() {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw new ServiceException("未登录或登录已过期");
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles == null || roles.isEmpty()) {
            throw new ServiceException("无公告发起权限");
        }
        if (roles.contains(ROLE_RPM_ADMIN) || roles.contains(ROLE_RPM_MANAGER)) {
            return;
        }
        if (roles.contains(ROLE_RPM_SPECIALIST)) {
            throw new ServiceException("科研专员不可发起公告通知");
        }
        throw new ServiceException("无公告发起权限，仅部门负责人或科研管理员可操作");
    }
}
