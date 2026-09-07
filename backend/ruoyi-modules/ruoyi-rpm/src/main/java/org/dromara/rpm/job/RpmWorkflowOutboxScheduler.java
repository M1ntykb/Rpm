package org.dromara.rpm.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.rpm.service.support.RpmWorkflowOutboxConsumer;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 扫描待处理 Outbox：幂等起流、指数退避、超限死信告警。
 */
@Slf4j
@RequiredArgsConstructor
@Component
public class RpmWorkflowOutboxScheduler {

    private final RpmWorkflowOutboxConsumer consumer;

    @Scheduled(cron = "${rpm.workflow-outbox.cron:0/30 * * * * ?}")
    public void drain() {
        int processed = consumer.processDue();
        RpmWorkflowOutboxConsumer.RpmWorkflowOutboxMetrics metrics = consumer.snapshotMetrics();
        if (processed > 0 || metrics.pendingOpenTotal() > 0 || metrics.deadTotal() > 0) {
            log.info("[workflow-outbox] processed={} workflow_outbox_pending_total={} workflow_outbox_failed_total={}",
                processed, metrics.pendingOpenTotal(), metrics.deadTotal());
        }
    }
}
