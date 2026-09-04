package org.dromara.common.core.utils;

import org.slf4j.MDC;

import java.util.UUID;

/**
 * 请求级 traceId：写入 MDC，供日志与 {@code R.traceId} 关联。
 */
public final class TraceIdHolder {

    public static final String HEADER = "X-Trace-Id";
    public static final String MDC_KEY = "traceId";

    private static final int MAX_INBOUND_LEN = 64;

    private TraceIdHolder() {
    }

    public static String get() {
        return MDC.get(MDC_KEY);
    }

    public static void set(String traceId) {
        if (StringUtils.isBlank(traceId)) {
            MDC.remove(MDC_KEY);
            return;
        }
        MDC.put(MDC_KEY, traceId);
    }

    public static void clear() {
        MDC.remove(MDC_KEY);
    }

    /**
     * 优先使用已有/入站 traceId；非法入站值则新生成。
     */
    public static String open(String inbound) {
        String normalized = normalizeInbound(inbound);
        if (normalized != null) {
            set(normalized);
            return normalized;
        }
        String generated = UUID.randomUUID().toString().replace("-", "");
        set(generated);
        return generated;
    }

    static String normalizeInbound(String inbound) {
        if (StringUtils.isBlank(inbound)) {
            return null;
        }
        String trimmed = inbound.trim();
        if (trimmed.length() < 8 || trimmed.length() > MAX_INBOUND_LEN) {
            return null;
        }
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c == '-' || c == '_' || c == '.') {
                continue;
            }
            if (c >= '0' && c <= '9') {
                continue;
            }
            if (c >= 'a' && c <= 'z') {
                continue;
            }
            if (c >= 'A' && c <= 'Z') {
                continue;
            }
            return null;
        }
        return trimmed;
    }
}
