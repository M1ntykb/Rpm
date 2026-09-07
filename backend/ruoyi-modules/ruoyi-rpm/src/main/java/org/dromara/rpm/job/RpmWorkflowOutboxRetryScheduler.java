package org.dromara.rpm.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.service.support.RpmWorkflowOutboxDispatcher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Outbox 失败重试（最小实现：本进程定时扫 PENDING/FAILED）。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmWorkflowOutboxRetryScheduler {

    private final RpmWorkflowOutboxDispatcher dispatcher;

    @Scheduled(cron = "${rpm.workflow-outbox.retry-cron:0 */2 * * * ?}")
    public void retryDue() {
        int ok = dispatcher.dispatchDue();
        if (ok > 0) {
            log.info("[workflow-outbox] retry succeeded count={}", ok);
        }
    }
}
