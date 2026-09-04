package org.dromara.common.security.config;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class ProductionSecretChecksTest {

    @Test
    void validProductionSettingsPass() {
        assertDoesNotThrow(() -> ProductionSecretChecks.validate(validEnv()));
    }

    @Test
    void emptyCorsWhitelistIsAllowedForSameOrigin() {
        MockEnvironment env = validEnv();
        env.setProperty("security.cors.allowed-origin-patterns", "");
        assertDoesNotThrow(() -> ProductionSecretChecks.validate(env));
    }

    @Test
    void wildcardCorsFails() {
        MockEnvironment env = validEnv();
        env.setProperty("security.cors.allowed-origin-patterns", "*");
        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> ProductionSecretChecks.validate(env));
        assertTrue(ex.getMessage().contains("CORS_ALLOWED_ORIGINS"));
    }

    @Test
    void wildcardTrustedOriginFails() {
        MockEnvironment env = validEnv();
        env.setProperty("security.trusted-origins", "https://*.example.com");
        assertThrows(IllegalStateException.class, () -> ProductionSecretChecks.validate(env));
    }

    @Test
    void wildcardWebsocketOriginFails() {
        MockEnvironment env = validEnv();
        env.setProperty("websocket.allowedOrigins", "https://app.example.com,*");
        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> ProductionSecretChecks.validate(env));
        assertTrue(ex.getMessage().contains("WEBSOCKET_ALLOWED_ORIGINS"));
    }

    @Test
    void knownDevJwtDefaultFails() {
        MockEnvironment env = validEnv();
        env.setProperty("sa-token.jwt-secret-key", ProductionSecretChecks.DEV_JWT_DEFAULT);
        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> ProductionSecretChecks.validate(env));
        assertTrue(ex.getMessage().contains("开发默认值"));
    }

    @Test
    void shortJwtFails() {
        MockEnvironment env = validEnv();
        env.setProperty("sa-token.jwt-secret-key", "too-short");
        assertThrows(IllegalStateException.class, () -> ProductionSecretChecks.validate(env));
    }

    @Test
    void emptyMonitorPasswordFailsWhenAdminClientEnabled() {
        MockEnvironment env = validEnv();
        env.setProperty("spring.boot.admin.client.enabled", "true");
        env.setProperty("spring.boot.admin.client.password", "");
        assertThrows(IllegalStateException.class, () -> ProductionSecretChecks.validate(env));
    }

    @Test
    void monitorPasswordSkippedWhenAdminClientDisabled() {
        MockEnvironment env = validEnv();
        env.setProperty("spring.boot.admin.client.enabled", "false");
        env.setProperty("spring.boot.admin.client.password", "");
        assertDoesNotThrow(() -> ProductionSecretChecks.validate(env));
    }

    @Test
    void emptySnailJobTokenFailsWhenEnabled() {
        MockEnvironment env = validEnv();
        env.setProperty("snail-job.enabled", "true");
        env.setProperty("snail-job.token", " ");
        assertThrows(IllegalStateException.class, () -> ProductionSecretChecks.validate(env));
    }

    @Test
    void insecureCookieFlagFails() {
        MockEnvironment env = validEnv();
        env.setProperty("sa-token.cookie.secure", "false");
        assertThrows(IllegalStateException.class, () -> ProductionSecretChecks.validate(env));
    }

    @Test
    void emptyMysqlOrRedisPasswordFails() {
        MockEnvironment env = validEnv();
        env.setProperty("spring.datasource.dynamic.datasource.master.password", "");
        assertThrows(IllegalStateException.class, () -> ProductionSecretChecks.validate(env));

        MockEnvironment redis = validEnv();
        redis.setProperty("spring.data.redis.password", "");
        assertThrows(IllegalStateException.class, () -> ProductionSecretChecks.validate(redis));
    }

    @Test
    void shortOssSecretFailsWhenBrowserProxyEnabled() {
        MockEnvironment env = validEnv();
        env.setProperty("oss.browser-proxy-enabled", "true");
        env.setProperty("oss.content-sign-secret", "short");
        assertThrows(IllegalStateException.class, () -> ProductionSecretChecks.validate(env));
    }

    private static MockEnvironment validEnv() {
        MockEnvironment env = new MockEnvironment();
        env.setProperty("sa-token.jwt-secret-key", "P".repeat(32) + "rodJwtSecretValue");
        env.setProperty("sa-token.cookie.secure", "true");
        env.setProperty("spring.boot.admin.client.enabled", "true");
        env.setProperty("spring.boot.admin.client.password", "monitor-not-a-real-secret");
        env.setProperty("snail-job.enabled", "true");
        env.setProperty("snail-job.token", "snail-not-a-real-token");
        env.setProperty("spring.datasource.dynamic.datasource.master.password", "mysql-not-a-real-password");
        env.setProperty("spring.data.redis.password", "redis-not-a-real-password");
        env.setProperty("security.cors.allowed-origin-patterns", "https://app.example.com");
        env.setProperty("security.trusted-origins", "");
        env.setProperty("websocket.allowedOrigins", "");
        env.setProperty("oss.browser-proxy-enabled", "true");
        env.setProperty("oss.content-sign-secret", "O".repeat(32) + "ssSignSecretValue");
        return env;
    }
}
