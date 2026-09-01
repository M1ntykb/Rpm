package org.dromara.rpm.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmProjectNoGeneratorTest {

    @Test
    void buildPrefix_normalAndSpecial() {
        assertEquals("HKYGS2026-C", RpmProjectNoGenerator.buildPrefix(2026, "c", false));
        assertEquals("HKYGS2026-CZ", RpmProjectNoGenerator.buildPrefix(2026, "C", true));
        assertEquals("HKYGS2026-X", RpmProjectNoGenerator.buildPrefix(2026, "Z", false));
        assertEquals("HKYGS2026-K", RpmProjectNoGenerator.buildPrefix(2026, "O", "OPEN_TOPIC", false));
        assertEquals("HKYGS2026-H", RpmProjectNoGenerator.buildPrefix(2026, "O", "COOP_RD", false));
    }

    @Test
    void maxSequence_ignoresSpecialWhenPrefixIsNormal() {
        int max = RpmProjectNoGenerator.maxSequence(
            List.of("HKYGS2026-C1", "HKYGS2026-C6", "HKYGS2026-CZ3", "RP2026C00001"),
            "HKYGS2026-C");
        assertEquals(6, max);
        assertEquals(3, RpmProjectNoGenerator.maxSequence(
            List.of("HKYGS2026-CZ1", "HKYGS2026-CZ3", "HKYGS2026-C9"),
            "HKYGS2026-CZ"));
    }

    @Test
    void matchesOfficialFormat() {
        assertTrue(RpmProjectNoGenerator.matchesOfficialFormat("HKYGS2026-C1"));
        assertTrue(RpmProjectNoGenerator.matchesOfficialFormat("HKYGS2026-CZ1"));
        assertTrue(RpmProjectNoGenerator.matchesOfficialFormat("HKYGS2026-K1"));
        assertTrue(RpmProjectNoGenerator.matchesOfficialFormat("HKYGS2026-H1"));
        assertFalse(RpmProjectNoGenerator.matchesOfficialFormat("RP2026C00001"));
    }
}
