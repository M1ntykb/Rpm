package org.dromara.web.service;

import cn.hutool.crypto.digest.DigestUtil;
import org.dromara.common.core.constant.Constants;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.redisson.api.RateType;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Locale;

/**
 * 一次性身份验证码服务。
 * 验证码同时绑定租户、客户端、用途、渠道和目标账号，避免跨场景复用。
 */
@Service
public class VerificationCodeService {

    public static final String PURPOSE_LOGIN = "login";
    public static final String PURPOSE_RESET_PASSWORD = "reset-password";
    public static final String CHANNEL_SMS = "sms";
    public static final String CHANNEL_EMAIL = "email";

    private static final String KEY_PREFIX = "verification:";

    public void checkSendRate(String tenantId, String purpose, String channel, String target) {
        String normalizedTenant = normalizeTenant(tenantId);
        String targetHash = DigestUtil.sha256Hex(normalizeTarget(target));
        String ipHash = DigestUtil.sha256Hex(StringUtils.blankToDefault(ServletUtils.getClientIP(), "unknown"));
        requirePermit(KEY_PREFIX + "rate:target:" + normalizedTenant + ':' + purpose + ':' + channel + ':' + targetHash, 5, 3600);
        requirePermit(KEY_PREFIX + "rate:ip:" + ipHash, 10, 60);
        requirePermit(KEY_PREFIX + "rate:tenant:" + normalizedTenant, 100, 60);
    }

    public void store(String tenantId, String clientId, String purpose, String channel, String target, String code) {
        TenantHelper.dynamic(normalizeTenant(tenantId), () -> RedisUtils.setCacheObject(
            buildKey(tenantId, clientId, purpose, channel, target), code,
            Duration.ofMinutes(Constants.CAPTCHA_EXPIRATION)));
    }

    public boolean consume(String tenantId, String clientId, String purpose, String channel, String target, String code) {
        if (StringUtils.isBlank(code)) {
            return false;
        }
        return TenantHelper.dynamic(normalizeTenant(tenantId), () -> RedisUtils.compareAndDeleteCacheObject(
            buildKey(tenantId, clientId, purpose, channel, target), code));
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

    private void requirePermit(String key, int count, int seconds) {
        if (RedisUtils.rateLimiter(key, RateType.OVERALL, count, seconds) == -1) {
            throw new ServiceException("验证码发送过于频繁，请稍后再试");
        }
    }
}
