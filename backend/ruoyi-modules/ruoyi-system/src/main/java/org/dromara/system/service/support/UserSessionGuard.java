package org.dromara.system.service.support;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.satoken.utils.LoginHelper;

import java.util.Collection;

/**
 * 账号停用、改密或删除后使存量会话失效。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class UserSessionGuard {

    public static void afterStatusUpdated(Long userId, String status, int rows) {
        if (rows > 0 && SystemConstants.DISABLE.equals(status)) {
            LoginHelper.kickoutSysUser(userId);
        }
    }

    public static void afterCredentialChanged(Long userId, int rows) {
        if (rows > 0) {
            LoginHelper.kickoutSysUser(userId);
        }
    }

    public static void afterUsersRemoved(Collection<Long> userIds, int rows) {
        if (rows < 1 || userIds == null) {
            return;
        }
        userIds.forEach(LoginHelper::kickoutSysUser);
    }
}
