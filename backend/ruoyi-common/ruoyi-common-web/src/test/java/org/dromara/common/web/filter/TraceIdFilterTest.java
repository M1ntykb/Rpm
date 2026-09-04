package org.dromara.common.web.filter;

import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.TraceIdHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class TraceIdFilterTest {

    @AfterEach
    void clearMdc() {
        TraceIdHolder.clear();
    }

    @Test
    void shouldReuseInboundTraceIdAndAttachToResponse() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader(TraceIdHolder.HEADER, "trace-from-gateway-01");
        MockHttpServletResponse resp = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(req, resp, chain);

        assertEquals("trace-from-gateway-01", resp.getHeader(TraceIdHolder.HEADER));
        assertNull(TraceIdHolder.get());
    }

    @Test
    void failResponseShouldCarryTraceIdFromHolder() {
        TraceIdHolder.set("abc12345trace");
        R<Void> result = R.fail("系统繁忙，请稍后重试");
        assertEquals("abc12345trace", result.getTraceId());
        assertNotNull(result.getMsg());
    }
}
