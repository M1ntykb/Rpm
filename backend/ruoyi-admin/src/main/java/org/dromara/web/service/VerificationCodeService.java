package org.dromara.web.service;

import cn.hutool.crypto.digest.DigestUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.Constants;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.security.event.SecurityEventLogger;
import org.dromara.common.tenant.helper.TenantHelper;
import org.redisson.api.RateType;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * 一次性身份验证码服务。
 * 验证码同时绑定租户、客户端、用途、渠道和目标账号，避免跨场景复用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationCodeService {

    public static final String PURPOSE_LOGIN = "login";
    public static final String PURPOSE_RESET_PASSWORD = "reset-password";
    public static final String CHANNEL_SMS = "sms";
    public static final String CHANNEL_EMAIL = "email";

    private static final String KEY_PREFIX = "verification:";

    private final SecurityEventLogger securityEventLogger;

    public void checkSendRate(String tenantId, String purpose, String channel, String target) {
        String normalizedTenant = normalizeTenant(tenantId);
        String targetHash = DigestUtil.sha256Hex(normalizeTarget(target));
        String ipHash = DigestUtil.sha256Hex(StringUtils.blankToDefault(ServletUtils.getClientIP(), "unknown"));
        Map<String, Object> context = new LinkedHashMap<>();
        context.put("tenantId", normalizedTenant);
        context.put("purpose", StringUtils.blankToDefault(purpose, "-"));
        context.put("channel", StringUtils.blankToDefault(channel, "-"));
        context.put("targetHash", targetHash);
        context.put("ipHash", ipHash);
        requirePermit("target", KEY_PREFIX + "rate:target:" + normalizedTenant + ':' + purpose + ':' + channel + ':' + targetHash, 5, 3600, context);
        requirePermit("ip", KEY_PREFIX + "rate:ip:" + ipHash, 10, 60, context);
        requirePermit("tenant", KEY_PREFIX + "rate:tenant:" + normalizedTenant, 100, 60, context);
    }

    public void store(String tenantId, String clientId, String purpose, String channel, String target, String code) {
        TenantHelper.dynamic(normalizeTenant(tenantId), () -> RedisUtils.setCacheObject(
            buildKey(tenantId, clientId, purpose, channel, target), code,
            Duration.ofMinutes(Constants.CAPTCHA_EXPIRATION)));
    }

    public boolean consume(String tenantId, String clientId, String purpose, String channel, String target, String code) {
        boolean consumed = StringUtils.isNotBlank(code) && TenantHelper.dynamic(normalizeTenant(tenantId),
            () -> RedisUtils.compareAndDeleteCacheObject(buildKey(tenantId, clientId, purpose, channel, target), code));
        if (!consumed) {
            // 验证码错误或已失效：记录安全事件并在窗口内达到阈值时告警，用于发现暴力破解
            securityEventLogger.alertOnThreshold("verification_consume_failed", 30, Duration.ofMinutes(10), Map.of(
                "tenantId", normalizeTenant(tenantId),
                "purpose", StringUtils.blankToDefault(purpose, "-"),
                "channel", StringUtils.blankToDefault(channel, "-"),
                "targetHash", DigestUtil.sha256Hex(normalizeTarget(target))));
        }
        return consumed;
    }

    public String normalizePurpose(String purpose) {
        String normalized = StringUtils.blankToDefault(purpose, PURPOSE_LOGIN).toLowerCase(Locale.ROOT);
        if (!StringUtils.equalsAny(normalized, PURPOSE_LOGIN, PURPOSE_RESET_PASSWORD)) {
            throw new ServiceException("不支持的验证码用途");
        }
        return normalized;
    }

    public String resolveClientId(String clientId) {
        if (StringUtils.isBlank(clientId)) {
            throw new ServiceException("客户端ID不能为空");
        }
        return clientId.trim();
    }

    private String buildKey(String tenantId, String clientId, String purpose, String channel, String target) {
        return KEY_PREFIX + normalizeTenant(tenantId) + ':' + resolveClientId(clientId) + ':'
            + normalizePurpose(purpose) + ':' + channel + ':' + DigestUtil.sha256Hex(normalizeTarget(target));
    }

    private String normalizeTenant(String tenantId) {
        return StringUtils.blankToDefault(tenantId, "000000").trim();
    }

    private String normalizeTarget(String target) {
        return StringUtils.blankToDefault(target, "").trim().toLowerCase(Locale.ROOT);
    }

    private void requirePermit(String dimension, String key, int count, int seconds, Map<String, Object> context) {
        if (RedisUtils.rateLimiter(key, RateType.OVERALL, count, seconds) == -1) {
            Map<String, Object> attributes = new LinkedHashMap<>(context);
            attributes.put("dimension", dimension);
            securityEventLogger.alertOnThreshold("verification_send_rate_limited", 20, Duration.ofMinutes(10), attributes);
            throw new ServiceException("验证码发送过于频繁，请稍后再试");
        }
    }
}
