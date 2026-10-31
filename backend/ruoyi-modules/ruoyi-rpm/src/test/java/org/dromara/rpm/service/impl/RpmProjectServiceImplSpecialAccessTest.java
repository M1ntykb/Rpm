package org.dromara.rpm.service.impl;

import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 专项可访问性：只读 ensureProjectAffiliated 在数据权限已放行时不得因非成员误报 520109；
 * 写入 ensureProjectWriteAffiliated 仍要求成员/负责人/创建人或科研管理角色。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplSpecialAccessTest {

    private static final long PID = 490201L;
    private static final long SPECIALIST_UID = 2001L;

    @Mock
    private RpmProjectMapper baseMapper;
    @Mock
    private RpmProjectMemberMapper projectMemberMapper;

    @InjectMocks
    private RpmProjectServiceImpl projectService;

    @Test
    void ensureProjectAffiliated_openTopic_visibleByDataScope_nonMember_shouldPass() {
        RpmProject p = special(RpmProjectKind.OPEN_TOPIC);
        when(baseMapper.selectById(PID)).thenReturn(p);
        LoginUser user = specialist();
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            assertDoesNotThrow(() -> projectService.ensureProjectAffiliated(PID));
        }
        verify(projectMemberMapper, never()).exists(any());
    }

    @Test
    void ensureProjectAffiliated_coopRd_visibleByDataScope_nonMember_shouldPass() {
        RpmProject p = special(RpmProjectKind.COOP_RD);
        when(baseMapper.selectById(PID)).thenReturn(p);
        LoginUser user = specialist();
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            assertDoesNotThrow(() -> projectService.ensureProjectAffiliated(PID));
        }
        verify(projectMemberMapper, never()).exists(any());
    }

    @Test
    void ensureProjectAffiliated_standard_nonMember_shouldThrow520109() {
        RpmProject p = special(RpmProjectKind.STANDARD);
        when(baseMapper.selectById(PID)).thenReturn(p);
        when(projectMemberMapper.exists(any())).thenReturn(false);
        LoginUser user = specialist();
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class,
                () -> projectService.ensureProjectAffiliated(PID));
            assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
        }
    }

    @Test
    void ensureProjectAccessible_doesNotFilterByStandardKind() {
        // Accessible 仅 selectById + 个人草稿口径，不走 queryList 的 STANDARD 默认过滤
        RpmProject p = special(RpmProjectKind.OPEN_TOPIC);
        when(baseMapper.selectById(PID)).thenReturn(p);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(specialist());
            assertDoesNotThrow(() -> projectService.ensureProjectAccessible(PID));
        }
    }


    @Test
    void ensureProjectWriteAffiliated_openTopic_nonMember_shouldThrow520109() {
        RpmProject p = special(RpmProjectKind.OPEN_TOPIC);
        when(baseMapper.selectById(PID)).thenReturn(p);
        when(projectMemberMapper.exists(any())).thenReturn(false);
        LoginUser user = specialist();
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class,
                () -> projectService.ensureProjectWriteAffiliated(PID));
            assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
        }
    }

    @Test
    void ensureProjectWriteAffiliated_coopRd_member_shouldPass() {
        RpmProject p = special(RpmProjectKind.COOP_RD);
        when(baseMapper.selectById(PID)).thenReturn(p);
        when(projectMemberMapper.exists(any())).thenReturn(true);
        LoginUser user = specialist();
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            assertDoesNotThrow(() -> projectService.ensureProjectWriteAffiliated(PID));
        }
    }

    @Test
    void ensureProjectWriteAffiliated_openTopic_manager_shouldPass() {
        RpmProject p = special(RpmProjectKind.OPEN_TOPIC);
        when(baseMapper.selectById(PID)).thenReturn(p);
        LoginUser user = new LoginUser();
        user.setUserId(SPECIALIST_UID);
        user.setRolePermission(Set.of("rpm_manager"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            assertDoesNotThrow(() -> projectService.ensureProjectWriteAffiliated(PID));
        }
        verify(projectMemberMapper, never()).exists(any());
    }

    @Test
    void ensureProjectWriteAffiliated_standard_nonMember_shouldThrow520109() {
        RpmProject p = special(RpmProjectKind.STANDARD);
        when(baseMapper.selectById(PID)).thenReturn(p);
        when(projectMemberMapper.exists(any())).thenReturn(false);
        LoginUser user = specialist();
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class,
                () -> projectService.ensureProjectWriteAffiliated(PID));
            assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
        }
    }

    private static RpmProject special(String kind) {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setProjectKind(kind);
        p.setApplyStatus("2");
        p.setProjectStatus("IN_PROGRESS");
        p.setLeaderUserId(1L);
        p.setApplicantUserId(1L);
        p.setCreateBy(1L);
        return p;
    }

    private static LoginUser specialist() {
        LoginUser user = new LoginUser();
        user.setUserId(SPECIALIST_UID);
        user.setRolePermission(Set.of("rpm_specialist"));
        return user;
    }
}
