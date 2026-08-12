package org.dromara.common.security.csrf;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.utils.StringUtils;

import java.net.URI;
import java.util.Arrays;
import java.util.Locale;

/**
 * Cookie 会话 CSRF 来源校验工具。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CsrfOriginValidator {

    private static final String ORIGIN_HEADER = "Origin";
    private static final String REFERER_HEADER = "Referer";
    private static final String FORWARDED_PROTO_HEADER = "X-Forwarded-Proto";
    private static final String FORWARDED_HOST_HEADER = "X-Forwarded-Host";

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
        String scheme = firstHeaderValue(request.getHeader(FORWARDED_PROTO_HEADER));
        if (StringUtils.isBlank(scheme)) {
            scheme = request.getScheme();
        }

        String authority = firstHeaderValue(request.getHeader(FORWARDED_HOST_HEADER));
        if (StringUtils.isBlank(authority)) {
            authority = firstHeaderValue(request.getHeader("Host"));
        }
        if (StringUtils.isBlank(authority)) {
            authority = request.getServerName();
            int serverPort = request.getServerPort();
            if (!("http".equalsIgnoreCase(scheme) && serverPort == 80)
                && !("https".equalsIgnoreCase(scheme) && serverPort == 443)) {
                authority += ":" + serverPort;
            }
        }
        return normalizeOrigin(scheme + "://" + authority);
    }

    public static boolean isAllowed(String source, String requestOrigin, String[] trustedOrigins) {
        String normalizedSource = normalizeOrigin(source);
        if (normalizedSource == null) {
            return false;
        }
        if (normalizedSource.equals(normalizeOrigin(requestOrigin))) {
            return true;
        }
        if (trustedOrigins == null) {
            return false;
        }
        return Arrays.stream(trustedOrigins)
            .filter(StringUtils::isNotBlank)
            .filter(origin -> !"*".equals(origin.trim()))
            .map(CsrfOriginValidator::normalizeOrigin)
            .anyMatch(normalizedSource::equals);
    }

    static String normalizeOrigin(String rawValue) {
        if (StringUtils.isBlank(rawValue) || "null".equalsIgnoreCase(rawValue.trim())) {
            return null;
        }
        try {
            URI uri = URI.create(rawValue.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (StringUtils.isBlank(scheme) || StringUtils.isBlank(host) || uri.getUserInfo() != null) {
                return null;
            }
            scheme = scheme.toLowerCase(Locale.ROOT);
            if (!"http".equals(scheme) && !"https".equals(scheme)) {
                return null;
            }
            int port = uri.getPort();
            boolean defaultPort = ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443);
            String normalizedHost = host.toLowerCase(Locale.ROOT);
            if (normalizedHost.contains(":") && !normalizedHost.startsWith("[")) {
                normalizedHost = "[" + normalizedHost + "]";
            }
            return scheme + "://" + normalizedHost + (port < 0 || defaultPort ? "" : ":" + port);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String firstHeaderValue(String value) {
        if (StringUtils.isBlank(value)) {
            return value;
        }
        int commaIndex = value.indexOf(',');
        return (commaIndex < 0 ? value : value.substring(0, commaIndex)).trim();
    }
}
