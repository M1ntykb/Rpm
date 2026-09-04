package org.dromara.rpm.domain.constant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpmProjectStatusTest {

    @Test
    void knownStatuses_shouldCoverLifecycleAndHistoricalDraft() {
        assertTrue(RpmProjectStatus.isKnown(RpmProjectStatus.IN_PROGRESS));
        assertTrue(RpmProjectStatus.isKnown(RpmProjectStatus.HISTORICAL_DRAFT));
        assertTrue(RpmProjectStatus.IN_RESEARCH_BUSINESS_READ.contains(RpmProjectStatus.APPROVING));
        assertFalse(RpmProjectStatus.IN_RESEARCH_BUSINESS_READ.contains(RpmProjectStatus.HISTORICAL_DRAFT));
        assertFalse(RpmProjectStatus.isKnown("NOT_A_STATUS"));
    }
}
