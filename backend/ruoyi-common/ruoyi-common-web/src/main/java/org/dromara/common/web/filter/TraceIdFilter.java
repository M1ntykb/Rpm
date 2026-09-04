package org.dromara.common.web.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.TraceIdHolder;

import java.io.IOException;

/**
 * 为请求绑定 traceId（优先沿用 X-Request-Id / X-Trace-Id），写入 MDC 与响应头，供错误契约回传。
 */
public class TraceIdFilter implements Filter {

    public static final String MDC_KEY = TraceIdHolder.MDC_KEY;
    public static final String HEADER_TRACE_ID = TraceIdHolder.HEADER;
    public static final String HEADER_REQUEST_ID = "X-Request-Id";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
        throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String incoming = firstNonBlank(req.getHeader(HEADER_TRACE_ID), req.getHeader(HEADER_REQUEST_ID));
        String traceId = TraceIdHolder.open(incoming);
        resp.setHeader(HEADER_TRACE_ID, traceId);
        try {
            chain.doFilter(request, response);
        } finally {
            TraceIdHolder.clear();
        }
    }

    private static String firstNonBlank(String a, String b) {
        if (StringUtils.isNotBlank(a)) {
            return a;
        }
        return b;
    }
}
