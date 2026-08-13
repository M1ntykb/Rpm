package org.dromara.web.service;

import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.Constants;
import org.dromara.common.core.constant.GlobalConstants;
import org.dromara.common.core.domain.model.ForgotPasswordBody;
import org.dromara.common.core.domain.model.RegisterBody;
import org.dromara.common.core.enums.UserType;
import org.dromara.common.core.exception.user.CaptchaException;
import org.dromara.common.core.exception.user.CaptchaExpireException;
import org.dromara.common.core.exception.user.UserException;
import org.dromara.common.core.utils.MessageUtils;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.log.event.LogininforEvent;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.security.event.SecurityEventLogger;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.common.web.config.properties.CaptchaProperties;
import org.dromara.system.domain.SysUser;
import org.dromara.system.domain.bo.SysUserBo;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.service.ISysUserService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

/**
 * 注册校验方法
 *
 * @author Lion Li
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SysRegisterService {

    private final ISysUserService userService;
    private final SysUserMapper userMapper;
    private final CaptchaProperties captchaProperties;
    private final VerificationCodeService verificationCodeService;
    private final SecurityEventLogger securityEventLogger;

    /**
     * 注册
     */
    public void register(RegisterBody registerBody) {
        String tenantId = registerBody.getTenantId();
        String username = registerBody.getUsername();
        String password = registerBody.getPassword();
        String confirmPassword = registerBody.getConfirmPassword();
        if (!StringUtils.equals(password, confirmPassword)) {
            throw new UserException("两次密码输入不一致");
        }
        // 校验用户类型是否存在
        String userType = UserType.getUserType(registerBody.getUserType()).getUserType();

        boolean captchaEnabled = captchaProperties.getEnable();
        // 验证码开关
        if (captchaEnabled) {
            validateCaptcha(tenantId, username, registerBody.getCode(), registerBody.getUuid());
        }
        SysUserBo sysUser = new SysUserBo();
        sysUser.setUserName(username);
        sysUser.setNickName(username);
        sysUser.setPassword(BCrypt.hashpw(password));
        sysUser.setUserType(userType);

        boolean exist = TenantHelper.dynamic(tenantId, () -> {
            return userMapper.exists(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUserName, sysUser.getUserName()));
        });
        if (exist) {
            throw new UserException("user.register.save.error", username);
        }
        boolean regFlag = userService.registerUser(sysUser, tenantId);
        if (!regFlag) {
            throw new UserException("user.register.error");
        }
        recordLogininfor(tenantId, username, Constants.REGISTER, MessageUtils.message("user.register.success"));
    }

    /**
     * 忘记密码：通过用户名 + 验证码重置密码
     */
    public void resetPassword(ForgotPasswordBody body) {
        String tenantId = StringUtils.blankToDefault(body.getTenantId(), "000000");
        String username = body.getUsername();
        String newPassword = body.getNewPassword();
        String confirmPassword = body.getConfirmPassword();
        if (!StringUtils.equals(newPassword, confirmPassword)) {
            throw new UserException("两次密码输入不一致");
        }

        Long userId = TenantHelper.dynamic(tenantId, () -> {
            SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUserName, username)
                .last("limit 1"));
            if (user == null || !matchesBoundTarget(user, body.getVerificationType(), body.getVerificationTarget())) {
                return null;
            }
            boolean verified = verificationCodeService.consume(tenantId, body.getClientId(),
                VerificationCodeService.PURPOSE_RESET_PASSWORD, body.getVerificationType(),
                body.getVerificationTarget(), body.getVerificationCode());
            if (!verified) {
                return null;
            }
            SysUser update = new SysUser();
            update.setUserId(user.getUserId());
            update.setPassword(BCrypt.hashpw(newPassword));
            return userMapper.updateById(update) > 0 ? user.getUserId() : null;
        });
        if (userId == null) {
            // 批量账号重置探测：窗口内达到阈值时输出 security_alert 供日志平台告警
            securityEventLogger.alertOnThreshold("password_reset_rejected", 10, Duration.ofMinutes(10), Map.of(
                "tenantId", tenantId,
                "usernameHash", DigestUtil.sha256Hex(StringUtils.blankToDefault(username, ""))));
            recordLogininfor(tenantId, username, Constants.LOGIN_FAIL, "密码重置身份验证失败");
            throw new UserException("账号信息或身份验证码错误");
        }
        LoginHelper.kickoutSysUser(userId);
        recordLogininfor(tenantId, username, Constants.LOGIN_SUCCESS, "密码重置成功，已注销现有会话");
    }

    private boolean matchesBoundTarget(SysUser user, String verificationType, String target) {
        if (VerificationCodeService.CHANNEL_SMS.equals(verificationType)) {
            return StringUtils.equals(user.getPhonenumber(), target);
        }
        if (VerificationCodeService.CHANNEL_EMAIL.equals(verificationType)) {
            return StringUtils.equalsIgnoreCase(user.getEmail(), target);
        }
        return false;
    }

    /**
     * 校验验证码
     *
     * @param username 用户名
     * @param code     验证码
     * @param uuid     唯一标识
     */
    public void validateCaptcha(String tenantId, String username, String code, String uuid) {
        String verifyKey = GlobalConstants.CAPTCHA_CODE_KEY + StringUtils.blankToDefault(uuid, "");
        String captcha = RedisUtils.getCacheObject(verifyKey);
        RedisUtils.deleteObject(verifyKey);
        if (captcha == null) {
            recordLogininfor(tenantId, username, Constants.LOGIN_FAIL, MessageUtils.message("user.jcaptcha.expire"));
            throw new CaptchaExpireException();
        }
        if (!StringUtils.equalsIgnoreCase(code, captcha)) {
            recordLogininfor(tenantId, username, Constants.LOGIN_FAIL, MessageUtils.message("user.jcaptcha.error"));
            throw new CaptchaException();
        }
    }

    /**
     * 记录登录信息
     *
     * @param tenantId 租户ID
     * @param username 用户名
     * @param status   状态
     * @param message  消息内容
     * @return
     */
    private void recordLogininfor(String tenantId, String username, String status, String message) {
        LogininforEvent logininforEvent = new LogininforEvent();
        logininforEvent.setTenantId(tenantId);
        logininforEvent.setUsername(username);
        logininforEvent.setStatus(status);
        logininforEvent.setMessage(message);
        logininforEvent.setRequest(ServletUtils.getRequest());
        SpringUtils.context().publishEvent(logininforEvent);
    }

}
