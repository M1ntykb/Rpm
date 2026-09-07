package org.dromara.rpm.service.support;

import java.util.Date;

/**
 * Outbox 指数退避。
 */
public final class RpmWorkflowOutboxBackoff {

    private RpmWorkflowOutboxBackoff() {
    }

    /**
     * @param attemptCount 已完成的尝试次数（含刚失败的这一次），从 1 起
     */
    public static Date nextRetryTime(int attemptCount, long initialBackoffMs, long maxBackoffMs, long nowMs) {
        int safeAttempt = Math.max(attemptCount, 1);
        int shift = Math.min(safeAttempt - 1, 20);
        long delay = initialBackoffMs << shift;
        if (delay <= 0L || delay > maxBackoffMs) {
            delay = maxBackoffMs;
        }
        return new Date(nowMs + delay);
    }
}
