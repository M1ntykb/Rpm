package org.dromara.common.core.utils;

import org.dromara.common.core.domain.R;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TraceIdHolderTest {

    @AfterEach
    void clearMdc() {
        TraceIdHolder.clear();
    }

    @Test
    void open_shouldAcceptInboundRequestId() {
        String tid = TraceIdHolder.open("req-12345");
        assertEquals("req-12345", tid);
        assertEquals("req-12345", TraceIdHolder.get());
        assertEquals("req-12345", R.fail("x").getTraceId());
    }

    @Test
    void normalizeInbound_shouldRejectUnsafeChars() {
        assertNull(TraceIdHolder.normalizeInbound("bad id with space"));
        assertNull(TraceIdHolder.normalizeInbound("short"));
    }
}
