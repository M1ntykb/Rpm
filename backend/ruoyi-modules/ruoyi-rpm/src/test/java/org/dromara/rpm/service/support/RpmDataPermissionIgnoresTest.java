package org.dromara.rpm.service.support;

import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;

class RpmDataPermissionIgnoresTest {

    @Test
    void isAllowed_shouldAcceptServiceJobHandler() {
        assertTrue(RpmDataPermissionIgnores.isAllowed("org.dromara.rpm.service.impl.RpmProjectServiceImpl"));
        assertTrue(RpmDataPermissionIgnores.isAllowed("org.dromara.rpm.job.RpmApprovalUrgeScheduler"));
        assertTrue(RpmDataPermissionIgnores.isAllowed("org.dromara.rpm.handler.RpmProjectAcceptanceWorkflowHandler"));
        assertFalse(RpmDataPermissionIgnores.isAllowed("org.dromara.rpm.controller.RpmProjectController"));
        assertFalse(RpmDataPermissionIgnores.isAllowed("org.dromara.system.service.SysUserService"));
    }

    @Test
    void ignore_fromSupportPackage_shouldDelegate() {
        AtomicBoolean ran = new AtomicBoolean(false);
        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Runnable.class))).thenAnswer(inv -> {
                inv.getArgument(0, Runnable.class).run();
                return null;
            });
            RpmDataPermissionIgnores.ignore(() -> ran.set(true));
        }
        assertTrue(ran.get());
    }

    @Test
    void ignoreSupplier_fromSupportPackage_shouldReturnValue() {
        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Supplier.class))).thenAnswer(inv ->
                inv.getArgument(0, Supplier.class).get());
            String value = RpmDataPermissionIgnores.ignore(() -> "ok");
            assertEquals("ok", value);
        }
    }
}
