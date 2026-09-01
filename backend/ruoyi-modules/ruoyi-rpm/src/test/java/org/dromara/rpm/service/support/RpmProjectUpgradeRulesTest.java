package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmProjectUpgradeRulesTest {

    @Test
    void path_onlyCtoB_andBtoA() {
        assertDoesNotThrow(() -> RpmProjectUpgradeRules.assertUpgradePath("C", "B"));
        assertDoesNotThrow(() -> RpmProjectUpgradeRules.assertUpgradePath("B", "A"));
        ServiceException cross = assertThrows(ServiceException.class,
            () -> RpmProjectUpgradeRules.assertUpgradePath("C", "A"));
        assertEquals(RpmApprovalErrorMessages.CODE_UPGRADE_PATH_INVALID, cross.getCode());
        ServiceException down = assertThrows(ServiceException.class,
            () -> RpmProjectUpgradeRules.assertUpgradePath("A", "B"));
        assertEquals(RpmApprovalErrorMessages.CODE_UPGRADE_PATH_INVALID, down.getCode());
    }

    @Test
    void eligible_requiresFormalAndActiveStatus() {
        assertTrue(RpmProjectUpgradeRules.isEligibleStatus("2", "IN_PROGRESS"));
        assertTrue(RpmProjectUpgradeRules.isEligibleStatus("2", "COMPLETED"));
        assertFalse(RpmProjectUpgradeRules.isEligibleStatus("1", "IN_PROGRESS"));
        assertFalse(RpmProjectUpgradeRules.isEligibleStatus("2", "TERMINATED"));
        assertFalse(RpmProjectUpgradeRules.isEligibleStatus("2", "ARCHIVED"));
    }

    @Test
    void assertEligible_rejectsSpecialKind() {
        ServiceException ex = assertThrows(ServiceException.class,
            () -> RpmProjectUpgradeRules.assertEligible("2", "IN_PROGRESS", RpmProjectKind.OPEN_TOPIC));
        assertEquals(RpmApprovalErrorMessages.CODE_UPGRADE_KIND_FORBIDDEN, ex.getCode());
    }
}
