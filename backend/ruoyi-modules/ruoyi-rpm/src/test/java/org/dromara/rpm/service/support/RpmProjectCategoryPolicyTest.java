package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("dev")
class RpmProjectCategoryPolicyTest {

    @Test
    void newStandardApply_rejectsAandB() {
        ServiceException a = assertThrows(ServiceException.class,
            () -> RpmProjectCategoryPolicy.assertNewStandardApplyCategory("A", RpmProjectKind.STANDARD, "SYSTEM"));
        assertEquals(RpmProjectLifecycleErrorMessages.CODE_NEW_STANDARD_APPLY_MUST_BE_C, a.getCode());
        ServiceException b = assertThrows(ServiceException.class,
            () -> RpmProjectCategoryPolicy.assertNewStandardApplyCategory("B", RpmProjectKind.STANDARD, "SYSTEM"));
        assertEquals(RpmProjectLifecycleErrorMessages.CODE_NEW_STANDARD_APPLY_MUST_BE_C, b.getCode());
    }

    @Test
    void newStandardApply_allowsC_andHistoricalA() {
        assertDoesNotThrow(() ->
            RpmProjectCategoryPolicy.assertNewStandardApplyCategory("C", RpmProjectKind.STANDARD, "SYSTEM"));
        assertDoesNotThrow(() ->
            RpmProjectCategoryPolicy.assertNewStandardApplyCategory("A", RpmProjectKind.STANDARD,
                RpmHistoricalArchiveConstants.ENTRY_SOURCE_HISTORICAL));
        assertDoesNotThrow(() ->
            RpmProjectCategoryPolicy.assertNewStandardApplyCategory("A", RpmProjectKind.OPEN_TOPIC, "SYSTEM"));
    }

    @Test
    void defaultCategoryForKind() {
        assertEquals("O", RpmProjectCategoryPolicy.defaultCategoryForKind(RpmProjectKind.OPEN_TOPIC, "C"));
        assertEquals("C", RpmProjectCategoryPolicy.defaultCategoryForKind(RpmProjectKind.STANDARD, null));
        assertEquals("B", RpmProjectCategoryPolicy.defaultCategoryForKind(RpmProjectKind.STANDARD, "b"));
    }

    @Test
    void lockKindOnInsert_planPurposeOverridesClient() {
        assertEquals(RpmProjectKind.OPEN_TOPIC,
            RpmProjectCategoryPolicy.lockKindOnInsert(RpmProjectKind.STANDARD, "OPEN_TOPIC"));
        assertEquals(RpmProjectKind.COOP_RD,
            RpmProjectCategoryPolicy.lockKindOnInsert(RpmProjectKind.STANDARD, "COOP_RD"));
        assertEquals(RpmProjectKind.STANDARD,
            RpmProjectCategoryPolicy.lockKindOnInsert(RpmProjectKind.OPEN_TOPIC, "NEW_APPLY"));
    }

    @Test
    void lockKindOnInsert_noPlan_keepsRequested() {
        assertEquals(RpmProjectKind.OPEN_TOPIC,
            RpmProjectCategoryPolicy.lockKindOnInsert(RpmProjectKind.OPEN_TOPIC, null));
        assertEquals(RpmProjectKind.STANDARD,
            RpmProjectCategoryPolicy.lockKindOnInsert(null, null));
    }
}
