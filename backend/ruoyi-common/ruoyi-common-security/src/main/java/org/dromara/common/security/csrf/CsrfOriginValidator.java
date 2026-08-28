package org.dromara.common.security.csrf;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.utils.HttpOriginUtils;
import org.dromara.common.core.utils.StringUtils;

import java.util.Arrays;

/**
 * Cookie 会话 CSRF 来源校验工具。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CsrfOriginValidator {

    private static final String ORIGIN_HEADER = "Origin";
    private static final String REFERER_HEADER = "Referer";

    public static boolean isSafeMethod(String method) {
        return "GET".equalsIgnoreCase(method)
            || "HEAD".equalsIgnoreCase(method)
            || "OPTIONS".equalsIgnoreCase(method);
    }

    public static boolean hasCookieToken(HttpServletRequest request, String tokenName) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null || StringUtils.isBlank(tokenName)) {
            return false;
        }
        return Arrays.stream(cookies)
            .anyMatch(cookie -> tokenName.equals(cookie.getName()) && StringUtils.isNotBlank(cookie.getValue()));
    }

    public static String getRequestSource(HttpServletRequest request) {
        String origin = request.getHeader(ORIGIN_HEADER);
        return StringUtils.isNotBlank(origin) ? origin : request.getHeader(REFERER_HEADER);
    }

    public static String resolveRequestOrigin(HttpServletRequest request) {
        return HttpOriginUtils.resolveRequestOrigin(request);
    }

    public static boolean isAllowed(String source, String requestOrigin, String[] trustedOrigins) {
        String normalizedSource = HttpOriginUtils.normalizeOrigin(source);
        if (normalizedSource == null) {
            return false;
        }
        if (normalizedSource.equals(HttpOriginUtils.normalizeOrigin(requestOrigin))) {
            return true;
        }
        if (trustedOrigins == null) {
            return false;
        }
        return Arrays.stream(trustedOrigins)
            .filter(StringUtils::isNotBlank)
            .filter(origin -> !"*".equals(origin.trim()))
            .map(HttpOriginUtils::normalizeOrigin)
            .anyMatch(normalizedSource::equals);
    }

    static String normalizeOrigin(String rawValue) {
        return HttpOriginUtils.normalizeOrigin(rawValue);
    }
}
