package org.dromara.web.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.hutool.captcha.AbstractCaptcha;
import cn.hutool.captcha.generator.CodeGenerator;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.Constants;
import org.dromara.common.core.constant.GlobalConstants;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.reflect.ReflectUtils;
import org.dromara.common.mail.config.properties.MailProperties;
import org.dromara.common.mail.utils.MailUtils;
import org.dromara.common.ratelimiter.annotation.RateLimiter;
import org.dromara.common.ratelimiter.enums.LimitType;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.web.config.properties.CaptchaProperties;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.common.web.enums.CaptchaType;
import org.dromara.sms4j.api.SmsBlend;
import org.dromara.sms4j.api.entity.SmsResponse;
import org.dromara.sms4j.core.factory.SmsFactory;
import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.web.domain.vo.CaptchaVo;
import org.dromara.web.service.VerificationCodeService;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.LinkedHashMap;

/**
 * 验证码操作处理
 *
 * @author Lion Li
 */
@SaIgnore
@Slf4j
@Validated
@RequiredArgsConstructor
@RestController
public class CaptchaController {

    private final CaptchaProperties captchaProperties;
    private final MailProperties mailProperties;
    private final SysUserMapper userMapper;
    private final VerificationCodeService verificationCodeService;

    /**
     * 发送短信验证码。发送操作仅允许 POST，避免浏览器预取触发。
     */
    @PostMapping("/resource/sms/code")
    public R<Void> smsCode(
        @NotBlank(message = "{user.phonenumber.not.blank}") @RequestParam String phonenumber,
        @RequestParam(required = false) String tenantId,
        @RequestParam(required = false) String clientId,
        @RequestParam(required = false) String purpose,
        @RequestHeader(value = "clientid", required = false) String headerClientId) {
        String resolvedPurpose = verificationCodeService.normalizePurpose(purpose);
        String resolvedClientId = verificationCodeService.resolveClientId(StringUtils.blankToDefault(clientId, headerClientId));
        verificationCodeService.checkSendRate(tenantId, resolvedPurpose, VerificationCodeService.CHANNEL_SMS, phonenumber);
        if (!targetExists(tenantId, VerificationCodeService.CHANNEL_SMS, phonenumber)) {
            return R.ok();
        }
        String code = RandomUtil.randomNumbers(6);
        LinkedHashMap<String, String> map = new LinkedHashMap<>(1);
        map.put("code", code);
        SmsBlend smsBlend = SmsFactory.getSmsBlend("config1");
        SmsResponse smsResponse = smsBlend.sendMessage(phonenumber, "", map);
        if (!smsResponse.isSuccess()) {
            log.error("验证码短信发送异常 => {}", smsResponse);
            return R.fail("验证码发送失败，请稍后重试");
        }
        verificationCodeService.store(tenantId, resolvedClientId, resolvedPurpose,
            VerificationCodeService.CHANNEL_SMS, phonenumber, code);
        return R.ok();
    }

    /**
     * 发送邮箱验证码。
     */
    @PostMapping("/resource/email/code")
    public R<Void> emailCode(
        @NotBlank(message = "{user.email.not.blank}") @RequestParam String email,
        @RequestParam(required = false) String tenantId,
        @RequestParam(required = false) String clientId,
        @RequestParam(required = false) String purpose,
        @RequestHeader(value = "clientid", required = false) String headerClientId) {
        if (!mailProperties.getEnabled()) {
            return R.fail("当前系统没有开启邮箱功能！");
        }
        String resolvedPurpose = verificationCodeService.normalizePurpose(purpose);
        String resolvedClientId = verificationCodeService.resolveClientId(StringUtils.blankToDefault(clientId, headerClientId));
        verificationCodeService.checkSendRate(tenantId, resolvedPurpose, VerificationCodeService.CHANNEL_EMAIL, email);
        if (!targetExists(tenantId, VerificationCodeService.CHANNEL_EMAIL, email)) {
            return R.ok();
        }
        String code = RandomUtil.randomNumbers(6);
        try {
            MailUtils.sendText(email, "身份验证码", "您本次验证码为：" + code + "，有效期为"
                + Constants.CAPTCHA_EXPIRATION + "分钟，请勿泄露给他人。");
        } catch (Exception e) {
            log.error("验证码邮件发送异常", e);
            throw new ServiceException("验证码发送失败，请稍后重试");
        }
        verificationCodeService.store(tenantId, resolvedClientId, resolvedPurpose,
            VerificationCodeService.CHANNEL_EMAIL, email, code);
        return R.ok();
    }

    private boolean targetExists(String tenantId, String channel, String target) {
        return TenantHelper.dynamic(StringUtils.blankToDefault(tenantId, "000000"), () -> {
            LambdaQueryWrapper<SysUser> query = new LambdaQueryWrapper<>();
            if (VerificationCodeService.CHANNEL_SMS.equals(channel)) {
                query.eq(SysUser::getPhonenumber, target);
            } else {
                query.eq(SysUser::getEmail, target);
            }
            return userMapper.exists(query);
        });
    }

    /**
     * 生成验证码
     */
    @GetMapping("/auth/code")
    public R<CaptchaVo> getCode() {
        boolean captchaEnabled = captchaProperties.getEnable();
        if (!captchaEnabled) {
            CaptchaVo captchaVo = new CaptchaVo();
            captchaVo.setCaptchaEnabled(false);
            return R.ok(captchaVo);
        }
        return R.ok(SpringUtils.getAopProxy(this).getCodeImpl());
    }

    /**
     * 生成验证码
     * 独立方法避免验证码关闭之后仍然走限流
     */
    @RateLimiter(time = 60, count = 10, limitType = LimitType.IP)
    public CaptchaVo getCodeImpl() {
        // 保存验证码信息
        String uuid = IdUtil.simpleUUID();
        String verifyKey = GlobalConstants.CAPTCHA_CODE_KEY + uuid;
        // 生成验证码
        CaptchaType captchaType = captchaProperties.getType();
        CodeGenerator codeGenerator;
        if (CaptchaType.MATH == captchaType) {
            codeGenerator = ReflectUtils.newInstance(captchaType.getClazz(), captchaProperties.getNumberLength(), false);
        } else {
            codeGenerator = ReflectUtils.newInstance(captchaType.getClazz(), captchaProperties.getCharLength());
        }
        AbstractCaptcha captcha = SpringUtils.getBean(captchaProperties.getCategory().getClazz());
        captcha.setGenerator(codeGenerator);
        captcha.createCode();
        // 如果是数学验证码，使用SpEL表达式处理验证码结果
        String code = captcha.getCode();
        if (CaptchaType.MATH == captchaType) {
            ExpressionParser parser = new SpelExpressionParser();
            Expression exp = parser.parseExpression(StringUtils.remove(code, "="));
            code = exp.getValue(String.class);
        }
        RedisUtils.setCacheObject(verifyKey, code, Duration.ofMinutes(Constants.CAPTCHA_EXPIRATION));
        CaptchaVo captchaVo = new CaptchaVo();
        captchaVo.setUuid(uuid);
        captchaVo.setImg(captcha.getImageBase64());
        return captchaVo;
    }

}
