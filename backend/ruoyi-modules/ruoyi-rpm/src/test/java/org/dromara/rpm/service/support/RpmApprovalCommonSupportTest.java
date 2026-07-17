package org.dromara.rpm.service.support;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * {@link RpmApprovalCommonSupport} 截断规则与库表长度对齐。
 */
class RpmApprovalCommonSupportTest {

    @Test
    void clipRemark_shouldCapAt500() {
        String longStr = "x".repeat(600);
        assertEquals(500, RpmApprovalCommonSupport.clipRemark(longStr).length());
        assertNull(RpmApprovalCommonSupport.clipRemark(null));
    }

    @Test
    void clipOpinion_shouldCapAt2000() {
        String longStr = "y".repeat(2100);
        assertEquals(2000, RpmApprovalCommonSupport.clipOpinion(longStr).length());
    }

    @Test
    void clipApprovalTitle_shouldCapAt200() {
        String longStr = "z".repeat(250);
        assertEquals(200, RpmApprovalCommonSupport.clipApprovalTitle(longStr).length());
    }

    @Test
    void clipToLength_edgeCases() {
        assertEquals("", RpmApprovalCommonSupport.clipToLength("abc", 0));
        assertEquals("ab", RpmApprovalCommonSupport.clipToLength("abc", 2));
    }
}
