package org.dromara.system.service;

import cn.hutool.core.util.HexUtil;
import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

/**
 * 浏览器同网关访问附件/头像的短期 HMAC 签名 URL。
 */
@Service
@RequiredArgsConstructor
public class OssContentAccessService {

    private static final String PROXY_ENABLED_KEY = "oss.browser-proxy-enabled";
    private static final String GATEWAY_PREFIX_KEY = "oss.gateway-prefix";
    private static final String BROWSER_BASE_URL_KEY = "oss.browser-base-url";
    private static final String PRESIGN_DURATION_KEY = "oss.presign-duration-seconds";
    private static final String SIGN_SECRET_KEY = "oss.content-sign-secret";
    private static final long DEFAULT_TTL_SECONDS = 600L;
    private static final long MAX_TTL_SECONDS = 900L;
    private static final int MIN_SECRET_BYTES = 32;

    @PostConstruct
    public void validateConfiguration() {
        if (isBrowserProxyEnabled()) {
            resolveSecret();
        }
    }

    public boolean isBrowserProxyEnabled() {
        return Boolean.TRUE.equals(SpringUtils.getProperty(PROXY_ENABLED_KEY, Boolean.class, Boolean.FALSE));
    }

    public String buildContentUrl(Long ossId) {
        long exp = Instant.now().getEpochSecond() + resolveTtlSeconds();
        String sign = sign(ossId, exp);
        return resolveBrowserBase() + "/resource/oss/content/" + ossId + "?e=" + exp + "&s=" + sign;
    }

    public void verify(Long ossId, Long exp, String sign) {
        verifySignature(ossId, exp, sign, Instant.now().getEpochSecond(), resolveSecret());
    }

    static String hmacSign(Long ossId, long exp, String secret) {
        requireQualifiedSecret(secret);
        String payload = ossId + ":" + exp;
        HMac hmac = new HMac(HmacAlgorithm.HmacSHA256, secret.getBytes(StandardCharsets.UTF_8));
        return hmac.digestHex(payload);
    }

    static void verifySignature(Long ossId, Long exp, String sign, long now, String secret) {
        if (ossId == null || exp == null || StringUtils.isBlank(sign)) {
            throw new ServiceException("附件访问签名无效");
        }
        if (exp < now || exp > now + MAX_TTL_SECONDS) {
            throw new ServiceException("附件访问签名已过期或有效期非法");
        }
        byte[] expected = HexUtil.decodeHex(hmacSign(ossId, exp, secret));
        byte[] actual;
        try {
            actual = HexUtil.decodeHex(sign);
        } catch (RuntimeException e) {
            throw new ServiceException("附件访问签名无效");
        }
        if (!MessageDigest.isEqual(expected, actual)) {
            throw new ServiceException("附件访问签名无效");
        }
    }

    private String sign(Long ossId, long exp) {
        return hmacSign(ossId, exp, resolveSecret());
    }

    private String resolveSecret() {
        String secret = SpringUtils.getProperty(SIGN_SECRET_KEY);
        requireQualifiedSecret(secret);
        return secret;
    }

    static void requireQualifiedSecret(String secret) {
        if (StringUtils.isBlank(secret) || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("oss.content-sign-secret 必须配置为至少 32 字节的独立随机密钥");
        }
    }

    private long resolveTtlSeconds() {
        Long duration = SpringUtils.getProperty(PRESIGN_DURATION_KEY, Long.class, DEFAULT_TTL_SECONDS);
        if (duration == null || duration <= 0) {
            return DEFAULT_TTL_SECONDS;
        }
        return Math.min(duration, MAX_TTL_SECONDS);
    }

    private String resolveBrowserBase() {
        String configured = SpringUtils.getProperty(BROWSER_BASE_URL_KEY);
        if (StringUtils.isNotBlank(configured)) {
            return trimTrailingSlash(configured.trim());
        }
        return normalizePrefix(SpringUtils.getProperty(GATEWAY_PREFIX_KEY, ""));
    }

    private static String normalizePrefix(String prefix) {
        if (StringUtils.isBlank(prefix)) {
            return "";
        }
        String normalized = prefix.trim();
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        return trimTrailingSlash(normalized);
    }

    private static String trimTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
