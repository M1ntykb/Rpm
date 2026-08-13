package org.dromara.web.service;

import cn.dev33.satoken.stp.StpUtil;
import org.dromara.common.core.domain.model.ForgotPasswordBody;
import org.dromara.common.core.exception.user.UserException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.security.event.SecurityEventLogger;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.common.web.config.properties.CaptchaProperties;
import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.service.ISysUserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.springframework.context.ApplicationContext;

import java.time.Duration;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * BE-01 验收：忘记密码接口必须同时通过"绑定目标一致性 + 一次性验证码"校验，
 * 拒绝路径返回统一文案，成功后踢出全部存量会话。
 */
@Tag("dev")
class SysRegisterServiceTest {

    @Mock
    private ISysUserService userService;
    @Mock
    private SysUserMapper userMapper;
    @Mock
    private CaptchaProperties captchaProperties;
    @Mock
    private VerificationCodeService verificationCodeService;
    @Mock
    private SecurityEventLogger securityEventLogger;

    private SysRegisterService service;

    private AutoCloseable mocks;
    private MockedStatic<TenantHelper> tenantHelper;
    private MockedStatic<StpUtil> stpUtil;
    private MockedStatic<SpringUtils> springUtils;
    private MockedStatic<ServletUtils> servletUtils;

    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        service = new SysRegisterService(userService, userMapper, captchaProperties, verificationCodeService, securityEventLogger);
        tenantHelper = mockStatic(TenantHelper.class);
        stpUtil = mockStatic(StpUtil.class);
        springUtils = mockStatic(SpringUtils.class);
        servletUtils = mockStatic(ServletUtils.class);
        tenantHelper.when(() -> TenantHelper.dynamic(anyString(), ArgumentMatchers.<Supplier<Object>>any()))
            .thenAnswer(inv -> inv.getArgument(1, Supplier.class).get());
        // 登录日志事件发布：避免真实 Spring 上下文
        springUtils.when(SpringUtils::context).thenReturn(mock(ApplicationContext.class));
        servletUtils.when(ServletUtils::getRequest).thenReturn(null);
    }

    @AfterEach
    void tearDown() throws Exception {
        tenantHelper.close();
        stpUtil.close();
        springUtils.close();
        servletUtils.close();
        mocks.close();
    }

    private static ForgotPasswordBody body(String target, String type, String code) {
        ForgotPasswordBody body = new ForgotPasswordBody();
        body.setTenantId("000001");
        body.setUsername("victim");
        body.setNewPassword("NewPass@2026");
        body.setConfirmPassword("NewPass@2026");
        body.setClientId("e5cd7e4891bf95d1d19206ce24a7b32e");
        body.setVerificationTarget(target);
        body.setVerificationType(type);
        body.setVerificationCode(code);
        return body;
    }

    private static SysUser user() {
        SysUser user = new SysUser();
        user.setUserId(1001L);
        user.setUserName("victim");
        user.setPhonenumber("13800000000");
        user.setEmail("victim@example.com");
        return user;
    }

    @Test
    void shouldRejectWhenUserNotFound() {
        when(userMapper.selectOne(any())).thenReturn(null);

        UserException ex = assertThrows(UserException.class,
            () -> service.resetPassword(body("13800000000", "sms", "123456")));
        // 统一失败文案，避免账号枚举（UserException 的 code 即对外文案键）
        assertEquals("账号信息或身份验证码错误", ex.getCode());
        verify(userMapper, never()).updateById(any(SysUser.class));
        verify(securityEventLogger).alertOnThreshold(
            eq("password_reset_rejected"), anyInt(), any(Duration.class), anyMap());
    }

    @Test
    void shouldRejectWhenTargetNotBoundToAccount() {
        when(userMapper.selectOne(any())).thenReturn(user());

        // 攻击者持有自己手机收到的验证码，但目标账号未绑定该手机号
        assertThrows(UserException.class, () -> service.resetPassword(body("13900000000", "sms", "123456")));
        // 目标不一致时不得消费验证码
        verify(verificationCodeService, never()).consume(anyString(), anyString(), anyString(), anyString(), anyString(), anyString());
        verify(userMapper, never()).updateById(any(SysUser.class));
    }

    @Test
    void shouldRejectWhenVerificationCodeInvalid() {
        when(userMapper.selectOne(any())).thenReturn(user());
        when(verificationCodeService.consume(anyString(), anyString(), eq("reset-password"), anyString(), anyString(), anyString()))
            .thenReturn(false);

        assertThrows(UserException.class, () -> service.resetPassword(body("13800000000", "sms", "000000")));
        verify(userMapper, never()).updateById(any(SysUser.class));
        stpUtil.verify(() -> StpUtil.kickout(any()), never());
    }

    @Test
    void shouldRejectMismatchedConfirmPasswordBeforeAnyLookup() {
        ForgotPasswordBody body = body("13800000000", "sms", "123456");
        body.setConfirmPassword("Different@2026");

        assertThrows(UserException.class, () -> service.resetPassword(body));
        verify(userMapper, never()).selectOne(any());
    }

    @Test
    void shouldResetAndKickoutAllSessionsOnSuccess() {
        when(userMapper.selectOne(any())).thenReturn(user());
        when(verificationCodeService.consume(eq("000001"), eq("e5cd7e4891bf95d1d19206ce24a7b32e"),
            eq("reset-password"), eq("email"), eq("victim@example.com"), eq("654321")))
            .thenReturn(true);
        when(userMapper.updateById(any(SysUser.class))).thenReturn(1);

        assertDoesNotThrow(() -> service.resetPassword(body("victim@example.com", "email", "654321")));

        // 密码必须使用 BCrypt 哈希而非明文落库
        var captor = org.mockito.ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).updateById(captor.capture());
        String hashed = captor.getValue().getPassword();
        assertNotNull(hashed);
        assertTrue(hashed.startsWith("$2"), "密码必须经 BCrypt 哈希");
        assertNotEquals("NewPass@2026", hashed);
        // 重置成功后现有会话全部失效（登录 ID 为 userType:userId）
        stpUtil.verify(() -> StpUtil.kickout("sys_user:1001"));
        stpUtil.verify(() -> StpUtil.kickout("app_user:1001"));
    }
}
