package org.dromara.rpm.service.support;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Outbox after-commit 异步投递，避免在 Tomcat 请求线程上同步起流。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RpmWorkflowOutboxDispatcher {

    private final RpmWorkflowOutboxConsumer consumer;

    @Async("workflowOutboxAsyncPool")
    public void processAfterCommit(Long outboxId) {
        process(outboxId);
    }

    /** 优先在删除请求返回前关闭待办；Outbox 调度器会接手需要重试的命令。 */
    public void processDeletionAfterCommit(Long outboxId) {
        process(outboxId);
    }

    private void process(Long outboxId) {
        try {
            consumer.processById(outboxId);
        } catch (Exception ex) {
            log.warn("[workflow-outbox] async process failed outboxId={}", outboxId, ex);
        }
    }
}
