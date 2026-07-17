package org.dromara.rpm.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmProjectStatusRequestTransitionRulesTest {

    @Test
    void isForbiddenTargetStatus_shouldMatchPreparingAndApprovingOnly() {
        assertAll(
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isForbiddenTargetStatus("PREPARING")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isForbiddenTargetStatus("APPROVING")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isForbiddenTargetStatus("IN_PROGRESS")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isForbiddenTargetStatus("SUSPENDED")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isForbiddenTargetStatus("PENDING_ACCEPTANCE")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isForbiddenTargetStatus("CHANGING")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isForbiddenTargetStatus(null)),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isForbiddenTargetStatus(""))
        );
    }

    @Test
    void isAllowedTransition_shouldAllowConfiguredPairs() {
        assertAll(
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("IN_PROGRESS", "SUSPENDED")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("SUSPENDED", "IN_PROGRESS")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("IN_PROGRESS", "PENDING_ACCEPTANCE")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("PENDING_ACCEPTANCE", "IN_PROGRESS")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("PREPARING", "IN_PROGRESS")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("PREPARING", "SUSPENDED")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("PREPARING", "PENDING_ACCEPTANCE")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("APPROVING", "IN_PROGRESS")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("APPROVING", "SUSPENDED")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("APPROVING", "PENDING_ACCEPTANCE")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("CHANGING", "IN_PROGRESS")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("CHANGING", "SUSPENDED")),
            () -> assertTrue(RpmProjectStatusRequestTransitionRules.isAllowedTransition("CHANGING", "PENDING_ACCEPTANCE"))
        );
    }

    @Test
    void isAllowedTransition_shouldRejectForbiddenTargetsEvenIfPairNotInAllowList() {
        assertAll(
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition("IN_PROGRESS", "PREPARING")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition("IN_PROGRESS", "APPROVING")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition("PREPARING", "PREPARING")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition("PREPARING", "APPROVING"))
        );
    }

    @Test
    void isAllowedTransition_shouldRejectUnknownTransitions() {
        assertAll(
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition("IN_PROGRESS", "IN_PROGRESS")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition("SUSPENDED", "SUSPENDED")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition("IN_PROGRESS", "UNKNOWN"))
        );
    }

    @Test
    void isAllowedTransition_shouldRejectNullEndpoints() {
        assertAll(
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition(null, "IN_PROGRESS")),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition("IN_PROGRESS", null)),
            () -> assertFalse(RpmProjectStatusRequestTransitionRules.isAllowedTransition(null, null))
        );
    }
}
