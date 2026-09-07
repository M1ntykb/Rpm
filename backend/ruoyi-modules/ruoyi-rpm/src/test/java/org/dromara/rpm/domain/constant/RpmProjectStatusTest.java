package org.dromara.rpm.domain.constant;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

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

    @Test
    void projectServiceImpl_shouldUseStatusConstantsNotLiterals() throws Exception {
        Path src = Path.of("src/main/java/org/dromara/rpm/service/impl/RpmProjectServiceImpl.java");
        String text = Files.readString(src);
        for (String status : List.of(
            "PREPARING", "APPROVING", "IN_PROGRESS", "COMPLETED", "SUSPENDED",
            "TERMINATED", "CLOSED", "ARCHIVED", "CLOSING", "CHANGING",
            "PENDING_ACCEPTANCE", "HISTORICAL_DRAFT")) {
            assertFalse(text.contains("\"" + status + "\""),
                "RpmProjectServiceImpl 仍含状态字面量: " + status);
        }
    }

    @Test
    void orphanInspector_shouldUseApprovingConstant() throws Exception {
        Path src = Path.of("src/main/java/org/dromara/rpm/job/RpmWorkflowOrphanInspectorScheduler.java");
        String text = Files.readString(src);
        assertTrue(text.contains("RpmProjectStatus.APPROVING"));
        assertFalse(text.contains("\"APPROVING\""));
    }
}

