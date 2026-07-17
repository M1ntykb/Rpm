package org.dromara.system.service;

import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * 浏览器同网关访问附件/头像：HMAC 签名 URL（可重复访问至过期，适配 img 重试）。
 */
@Service
@RequiredArgsConstructor
public class OssContentAccessService {

    private static final String PROXY_ENABLED_KEY = "oss.browser-proxy-enabled";
    private static final String GATEWAY_PREFIX_KEY = "oss.gateway-prefix";
    private static final String BROWSER_BASE_URL_KEY = "oss.browser-base-url";
    private static final String PRESIGN_DURATION_KEY = "oss.presign-duration-seconds";
    private static final long DEFAULT_TTL_SECONDS = 86400L;

    public boolean isBrowserProxyEnabled() {
        return Boolean.TRUE.equals(SpringUtils.getProperty(PROXY_ENABLED_KEY, Boolean.class, Boolean.FALSE));
    }

    public String buildContentUrl(Long ossId) {
        long exp = Instant.now().getEpochSecond() + resolveTtlSeconds();
        String sign = sign(ossId, exp);
        return resolveBrowserBase() + "/resource/oss/content/" + ossId + "?e=" + exp + "&s=" + sign;
    }

    public void verify(Long ossId, Long exp, String sign) {
        if (ossId == null || exp == null || StringUtils.isBlank(sign)) {
            throw new ServiceException("附件访问签名无效");
        }
        if (Instant.now().getEpochSecond() > exp) {
            throw new ServiceException("附件访问签名已过期");
        }
        String expect = sign(ossId, exp);
        if (!expect.equalsIgnoreCase(sign)) {
            throw new ServiceException("附件访问签名无效");
        }
    }

    private String sign(Long ossId, long exp) {
        String payload = ossId + ":" + exp;
        HMac hmac = new HMac(HmacAlgorithm.HmacSHA256, resolveSecret().getBytes(StandardCharsets.UTF_8));
        return hmac.digestHex(payload);
    }

    private String resolveSecret() {
        String secret = SpringUtils.getProperty("oss.content-sign-secret");
        if (StringUtils.isBlank(secret)) {
            secret = SpringUtils.getProperty("sa-token.jwt-secret-key");
        }
        if (StringUtils.isBlank(secret)) {
            secret = "RuoyiOssContentSignFallbackSecret_ChangeMe";
        }
        return secret;
    }

    private long resolveTtlSeconds() {
        Long duration = SpringUtils.getProperty(PRESIGN_DURATION_KEY, Long.class, DEFAULT_TTL_SECONDS);
        if (duration == null || duration <= 0) {
            return DEFAULT_TTL_SECONDS;
        }
        return duration;
    }

    private String resolveBrowserBase() {
        String configured = SpringUtils.getProperty(BROWSER_BASE_URL_KEY);
        if (StringUtils.isNotBlank(configured)) {
            return trimTrailingSlash(configured.trim());
        }
        HttpServletRequest request = ServletUtils.getRequest();
        if (request == null) {
            String prefix = normalizePrefix(SpringUtils.getProperty(GATEWAY_PREFIX_KEY, ""));
            return StringUtils.isBlank(prefix) ? "" : prefix;
        }
        String proto = firstNonBlank(request.getHeader("X-Forwarded-Proto"), request.getScheme());
        String host = firstNonBlank(request.getHeader("X-Forwarded-Host"), request.getHeader("Host"));
        String prefix = normalizePrefix(SpringUtils.getProperty(GATEWAY_PREFIX_KEY, ""));
        if (StringUtils.isBlank(host)) {
            return prefix;
        }
        return proto + "://" + host + prefix;
    }

    private static String normalizePrefix(String prefix) {
        if (StringUtils.isBlank(prefix)) {
            return "";
        }
        String p = prefix.trim();
        if (!p.startsWith("/")) {
            p = "/" + p;
        }
        return trimTrailingSlash(p);
    }

    private static String trimTrailingSlash(String value) {
        if (value.endsWith("/")) {
            return value.substring(0, value.length() - 1);
        }
        return value;
    }

    private static String firstNonBlank(String a, String b) {
        return StringUtils.isNotBlank(a) ? a : b;
    }
}
