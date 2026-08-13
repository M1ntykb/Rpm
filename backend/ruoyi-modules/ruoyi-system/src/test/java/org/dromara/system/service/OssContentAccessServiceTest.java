package org.dromara.system.service;

import org.dromara.common.core.exception.ServiceException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class OssContentAccessServiceTest {

    @Test
    void shortSecretIsRejected() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> OssContentAccessService.requireQualifiedSecret("short"));
        assertTrue(ex.getMessage().contains("32"));
        assertDoesNotThrow(() -> OssContentAccessService.requireQualifiedSecret("S".repeat(32)));
    }

    @Test
    void validSignaturePassesAndTamperedOrExpiredFails() {
        String secret = "S".repeat(32);
        long now = 1_800_000_000L;
        long exp = now + 60;
        String sign = OssContentAccessService.hmacSign(42L, exp, secret);

        assertDoesNotThrow(() -> OssContentAccessService.verifySignature(42L, exp, sign, now, secret));
        assertThrows(ServiceException.class,
            () -> OssContentAccessService.verifySignature(42L, exp, sign.substring(1) + "0", now, secret));
        assertThrows(ServiceException.class,
            () -> OssContentAccessService.verifySignature(42L, now - 1, sign, now, secret));
        assertThrows(ServiceException.class,
            () -> OssContentAccessService.verifySignature(99L, exp, sign, now, secret));
    }
}
