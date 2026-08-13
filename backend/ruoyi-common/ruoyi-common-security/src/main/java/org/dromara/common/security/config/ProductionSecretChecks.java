package org.dromara.common.security.config;

import org.dromara.common.core.utils.StringUtils;
import org.springframework.core.env.Environment;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * 生产环境启动前置检查。只断言非空、长度和禁止项，不读取、不记录、不回写真实密钥值。
 */
public final class ProductionSecretChecks {

    /** 与 application-dev.yml 中公开的本地 JWT 默认值一致，生产禁止复用。 */
    public static final String DEV_JWT_DEFAULT = "RuoyiDevOnlyJwtSecretKey_ChangeInProd_Min32Chars";

    private static final int MIN_JWT_CHARS = 32;
    private static final int MIN_OSS_SECRET_BYTES = 32;

    private ProductionSecretChecks() {
    }

    public static void validate(Environment env) {
        if (env == null) {
            throw new IllegalStateException("生产安全前置检查缺少 Environment");
        }
        requireMinChars(env, "sa-token.jwt-secret-key", MIN_JWT_CHARS,
            "sa-token.jwt-secret-key / JWT_SECRET_KEY 必须配置至少 32 个字符的随机串");
        rejectKnownDefault(env, "sa-token.jwt-secret-key", DEV_JWT_DEFAULT,
            "sa-token.jwt-secret-key 不能使用仓库公开的开发默认值");

        if (flag(env, "spring.boot.admin.client.enabled", false)) {
            requireNonBlank(env, "spring.boot.admin.client.password",
                "spring.boot.admin.client.password / MONITOR_PASSWORD 在监控客户端启用时不能为空");
        }
        if (flag(env, "snail-job.enabled", false)) {
            requireNonBlank(env, "snail-job.token",
                "snail-job.token / SNAIL_JOB_TOKEN 在 snail-job 启用时不能为空");
        }
        requireNonBlank(env, "spring.datasource.dynamic.datasource.master.password",
            "主数据源密码 / RPM_MYSQL_PASSWORD 在生产环境不能为空");
        requireNonBlank(env, firstPresentKey(env, "spring.data.redis.password", "spring.redis.password"),
            "Redis 密码 / RPM_REDIS_PASSWORD 在生产环境不能为空");

        if (!flag(env, "sa-token.cookie.secure", true)) {
            throw new IllegalStateException("生产环境 sa-token.cookie.secure / AUTH_COOKIE_SECURE 必须为 true");
        }

        rejectWildcardCsv(firstProperty(env, "security.cors.allowed-origin-patterns", "security.cors.allowedOriginPatterns"),
            "security.cors.allowed-origin-patterns / CORS_ALLOWED_ORIGINS");
        rejectWildcardCsv(firstProperty(env, "security.trusted-origins", "security.trustedOrigins"),
            "security.trusted-origins / SECURITY_TRUSTED_ORIGINS");
        rejectWildcardCsv(firstProperty(env, "websocket.allowedOrigins", "websocket.allowed-origins"),
            "websocket.allowedOrigins / WEBSOCKET_ALLOWED_ORIGINS");

        if (flag(env, "oss.browser-proxy-enabled", false)) {
            requireMinBytes(env, "oss.content-sign-secret", MIN_OSS_SECRET_BYTES,
                "oss.content-sign-secret / OSS_CONTENT_SIGN_SECRET 在浏览器代理启用时必须至少 32 字节");
        }
    }

    static void rejectWildcardCsv(String csv, String name) {
        if (StringUtils.isBlank(csv)) {
            return;
        }
        for (String part : csv.split(",")) {
            String origin = part.trim();
            if (origin.contains("*")) {
                throw new IllegalStateException(name + " 禁止使用 * 或通配来源");
            }
        }
    }

    private static void requireNonBlank(Environment env, String key, String message) {
        if (StringUtils.isBlank(key) || StringUtils.isBlank(env.getProperty(key))) {
            throw new IllegalStateException(message);
        }
    }

    private static void requireMinChars(Environment env, String key, int minChars, String message) {
        String value = env.getProperty(key);
        if (StringUtils.isBlank(value) || value.trim().length() < minChars) {
            throw new IllegalStateException(message);
        }
    }

    private static void requireMinBytes(Environment env, String key, int minBytes, String message) {
        String value = env.getProperty(key);
        if (StringUtils.isBlank(value) || value.getBytes(StandardCharsets.UTF_8).length < minBytes) {
            throw new IllegalStateException(message);
        }
    }

    private static void rejectKnownDefault(Environment env, String key, String knownDefault, String message) {
        String value = env.getProperty(key);
        if (StringUtils.isNotBlank(value) && knownDefault.equalsIgnoreCase(value.trim())) {
            throw new IllegalStateException(message);
        }
    }

    private static boolean flag(Environment env, String key, boolean defaultValue) {
        String raw = env.getProperty(key);
        if (StringUtils.isBlank(raw)) {
            return defaultValue;
        }
        return Boolean.parseBoolean(raw.trim().toLowerCase(Locale.ROOT));
    }

    private static String firstProperty(Environment env, String... keys) {
        for (String key : keys) {
            String value = env.getProperty(key);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static String firstPresentKey(Environment env, String... keys) {
        for (String key : keys) {
            if (env.getProperty(key) != null) {
                return key;
            }
        }
        return keys[0];
    }
}
