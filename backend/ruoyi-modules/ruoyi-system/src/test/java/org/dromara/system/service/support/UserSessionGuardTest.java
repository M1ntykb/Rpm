package org.dromara.system.service.support;

import cn.dev33.satoken.stp.StpUtil;
import org.dromara.common.core.constant.SystemConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

@Tag("dev")
class UserSessionGuardTest {

    private MockedStatic<StpUtil> stpUtil;

    @BeforeEach
    void setUp() {
        stpUtil = mockStatic(StpUtil.class);
    }

    @AfterEach
    void tearDown() {
        stpUtil.close();
    }

    @Test
    void disablingUserKicksOutExistingSessions() {
        UserSessionGuard.afterStatusUpdated(9L, SystemConstants.DISABLE, 1);
        stpUtil.verify(() -> StpUtil.kickout("sys_user:9"));
        stpUtil.verify(() -> StpUtil.kickout("app_user:9"));
    }

    @Test
    void enablingUserDoesNotKickOutSessions() {
        UserSessionGuard.afterStatusUpdated(9L, SystemConstants.NORMAL, 1);
        stpUtil.verify(() -> StpUtil.kickout(anyString()), never());
    }

    @Test
    void unsuccessfulStatusUpdateDoesNotKickOut() {
        UserSessionGuard.afterStatusUpdated(9L, SystemConstants.DISABLE, 0);
        stpUtil.verify(() -> StpUtil.kickout(anyString()), never());
    }

    @Test
    void passwordChangeKicksOutExistingSessions() {
        UserSessionGuard.afterCredentialChanged(9L, 1);
        stpUtil.verify(() -> StpUtil.kickout("sys_user:9"));
        stpUtil.verify(() -> StpUtil.kickout("app_user:9"));
    }

    @Test
    void deletedUsersAreKickedOut() {
        UserSessionGuard.afterUsersRemoved(List.of(9L, 10L), 2);
        stpUtil.verify(() -> StpUtil.kickout("sys_user:9"));
        stpUtil.verify(() -> StpUtil.kickout("sys_user:10"));
    }
}
