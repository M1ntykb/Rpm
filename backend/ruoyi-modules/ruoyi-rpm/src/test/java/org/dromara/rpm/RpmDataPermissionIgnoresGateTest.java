package org.dromara.rpm;

import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class RpmDataPermissionIgnoresGateTest {

    @Test
    void ignore_fromNonWhitelistedPackage_shouldReject() {
        assertThrows(IllegalStateException.class, () -> RpmDataPermissionIgnores.ignore(() -> {
        }));
    }
}
