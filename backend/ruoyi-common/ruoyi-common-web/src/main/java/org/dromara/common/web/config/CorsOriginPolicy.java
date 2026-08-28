package org.dromara.common.web.config;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.utils.HttpOriginUtils;
import org.dromara.common.core.utils.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CORS 来源白名单：仅接受精确 http(s) Origin，拒绝 {@code *} 与通配模式。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CorsOriginPolicy {

    public static List<String> parseExactOrigins(String csv) {
        if (StringUtils.isBlank(csv)) {
            return List.of();
        }
        List<String> origins = new ArrayList<>();
        for (String part : csv.split(",")) {
            String origin = part.trim();
            if (origin.isEmpty()) {
                continue;
            }
            if (origin.contains("*")) {
                throw new IllegalStateException("CORS 来源禁止使用 * 或通配符，请配置精确 Origin");
            }
            String scheme = origin.toLowerCase(Locale.ROOT);
            if (!scheme.startsWith("http://") && !scheme.startsWith("https://")) {
                throw new IllegalStateException("CORS 来源必须是 http(s) Origin");
            }
            origins.add(origin);
        }
        return List.copyOf(origins);
    }

    /**
     * 浏览器 Origin 与反代后的对外地址一致时视为同源（非跨域）。
     * Vite {@code /dev-api} 代理会改写 Host 为 {@code localhost:8080}，须读 {@code X-Forwarded-Host}。
     */
    public static boolean isSameOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (StringUtils.isBlank(origin)) {
            return true;
        }
        String normalizedSource = HttpOriginUtils.normalizeOrigin(origin);
        String normalizedRequest = HttpOriginUtils.resolveRequestOrigin(request);
        return normalizedSource != null && normalizedSource.equals(normalizedRequest);
    }
}
