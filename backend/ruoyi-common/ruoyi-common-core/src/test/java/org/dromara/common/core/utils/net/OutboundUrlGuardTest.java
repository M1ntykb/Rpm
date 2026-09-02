package org.dromara.common.core.utils.net;

import org.dromara.common.core.utils.net.OutboundUrlGuard.Policy;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("dev")
class OutboundUrlGuardTest {

    @Test
    void shouldRejectNonHttpSchemes() {
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("ftp://example.com/x", Policy.INTERNAL_SERVICE));
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("file:///etc/passwd", Policy.INTERNAL_SERVICE));
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("gopher://127.0.0.1:6379/_INFO", Policy.INTERNAL_SERVICE));
    }

    @Test
    void shouldRequireHttpsForPublicPolicy() {
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("http://example.com/hook", Policy.HTTPS_PUBLIC));
        assertDoesNotThrow(
            () -> OutboundUrlGuard.assertSafe("https://example.com/hook", Policy.HTTPS_PUBLIC));
    }

    @Test
    void shouldRejectLoopbackUnderPublicPolicy() {
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://127.0.0.1:8080/hook", Policy.HTTPS_PUBLIC));
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://[::1]/hook", Policy.HTTPS_PUBLIC));
        // localhost 解析到环回，同样拒绝
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://localhost/hook", Policy.HTTPS_PUBLIC));
    }

    @Test
    void shouldRejectPrivateNetworkUnderPublicPolicy() {
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://10.0.0.8/hook", Policy.HTTPS_PUBLIC));
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://172.16.1.1/hook", Policy.HTTPS_PUBLIC));
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://192.168.1.1/hook", Policy.HTTPS_PUBLIC));
    }

    @Test
    void shouldAlwaysRejectLinkLocalCloudMetadata() {
        // 云元数据地址：即使内网策略也必须拒绝
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("http://169.254.169.254/latest/meta-data", Policy.INTERNAL_SERVICE));
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://169.254.169.254/latest/meta-data", Policy.HTTPS_PUBLIC));
    }

    @Test
    void shouldAllowLoopbackAndPrivateUnderInternalServicePolicy() {
        assertDoesNotThrow(
            () -> OutboundUrlGuard.assertSafe("http://127.0.0.1:10000/health", Policy.INTERNAL_SERVICE));
        assertDoesNotThrow(
            () -> OutboundUrlGuard.assertSafe("http://192.168.1.10:10000/v1/models", Policy.INTERNAL_SERVICE));
        assertDoesNotThrow(
            () -> OutboundUrlGuard.assertSafe("http://10.10.0.5:10000", Policy.INTERNAL_SERVICE));
    }

    @Test
    void shouldRejectUserInfoAndMalformedUrls() {
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://user:pass@example.com/", Policy.HTTPS_PUBLIC));
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("", Policy.HTTPS_PUBLIC));
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://", Policy.HTTPS_PUBLIC));
    }

    @Test
    void shouldRejectUnresolvableHost() {
        assertThrows(IllegalArgumentException.class,
            () -> OutboundUrlGuard.assertSafe("https://nonexistent.invalid./x", Policy.HTTPS_PUBLIC));
    }
}
