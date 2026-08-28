package org.dromara.common.core.utils;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.net.URI;
import java.util.Locale;

/**
 * 解析请求 Origin / 反代后的对外 Origin，供 CORS 与 CSRF 同源判断共用。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class HttpOriginUtils {

    private static final String FORWARDED_PROTO_HEADER = "X-Forwarded-Proto";
    private static final String FORWARDED_HOST_HEADER = "X-Forwarded-Host";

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

    public static String normalizeOrigin(String rawValue) {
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
