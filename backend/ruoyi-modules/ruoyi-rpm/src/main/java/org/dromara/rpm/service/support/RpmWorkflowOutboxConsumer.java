package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.domain.dto.StartProcessReturnDTO;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.rpm.config.RpmWorkflowOutboxProperties;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Outbox 消费者：主库幂等起流 + 从库回写 {@code flowInstanceId}。
 */
@Slf4j
@DS("slave")
@Component
@RequiredArgsConstructor
public class RpmWorkflowOutboxConsumer {

    private final RpmWorkflowOutboxMapper outboxMapper;
    private final RpmWorkflowOutboxProperties properties;
    private final RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;
    private final RpmWorkflowOutboxWriteBack writeBack;
    private final RpmSlaveTransactionHelper slaveTransactionHelper;

    public int processDue() {
        if (!properties.isEnabled()) {
            return 0;
        }
        Date now = new Date();
        Date staleBefore = staleBefore(now);
        AtomicInteger processed = new AtomicInteger();
        TenantHelper.ignore(() -> RpmDataPermissionIgnores.ignore("workflow-outbox:scan", () -> {
            List<Long> ids = outboxMapper.selectDueIds(now, staleBefore, properties.getBatchSize());
            for (Long id : ids) {
                if (processById(id)) {
                    processed.incrementAndGet();
                }
            }
        }));
        return processed.get();
    }

    public boolean processById(Long outboxId) {
        if (outboxId == null || !properties.isEnabled()) {
            return false;
        }
        return Boolean.TRUE.equals(TenantHelper.ignore(() ->
            RpmDataPermissionIgnores.ignore("workflow-outbox:process", () -> doProcess(outboxId))));
    }

    private boolean doProcess(Long outboxId) {
        Date now = new Date();
        int claimed = outboxMapper.claim(outboxId, now, staleBefore(now));
        if (claimed <= 0) {
            return false;
        }
        RpmWorkflowOutbox row = outboxMapper.selectById(outboxId);
        if (row == null) {
            return false;
        }
        Long startedInstanceId = row.getFlowInstanceId();
        try {
            if (startedInstanceId == null) {
                startedInstanceId = startFlow(row);
                persistFlowInstanceId(row.getOutboxId(), startedInstanceId);
                row.setFlowInstanceId(startedInstanceId);
            }
            Long instanceId = startedInstanceId;
            withTenant(row.getTenantId(), () ->
                slaveTransactionHelper.runInNewSlaveTransaction(() ->
                    writeBack.writeFlowInstanceId(parseEntityType(row.getEntityType()), row.getEntityId(), instanceId)));
            markSucceeded(row, instanceId);
            if (row.getAttemptCount() != null && row.getAttemptCount() > 1) {
                log.info("[workflow-outbox] workflow_outbox_start_retry_total outboxId={} attempts={}",
                    row.getOutboxId(), row.getAttemptCount());
            }
            return true;
        } catch (Exception ex) {
            log.warn("[workflow-outbox] process failed outboxId={} businessId={}", row.getOutboxId(), row.getBusinessId(), ex);
            markFailed(row, startedInstanceId, ex);
            return false;
        }
    }

    private Long startFlow(RpmWorkflowOutbox row) {
        StartProcessDTO dto = RpmWorkflowOutboxPayloadCodec.decode(row.getPayloadJson());
        StartProcessReturnDTO ret = withTenant(row.getTenantId(), () ->
            workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(
                dto, row.getInitiatorUserId(), row.getInitiatorDeptId()));
        if (ret == null || ret.getProcessInstanceId() == null) {
            throw new IllegalStateException("workflow start returned empty instanceId");
        }
        return ret.getProcessInstanceId();
    }

    private void persistFlowInstanceId(Long outboxId, Long flowInstanceId) {
        slaveTransactionHelper.runInNewSlaveTransaction(() ->
            outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                .set(RpmWorkflowOutbox::getFlowInstanceId, flowInstanceId)
                .eq(RpmWorkflowOutbox::getOutboxId, outboxId)));
    }

    private void markSucceeded(RpmWorkflowOutbox row, Long flowInstanceId) {
        Date now = new Date();
        slaveTransactionHelper.runInNewSlaveTransaction(() ->
            outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                .set(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.SUCCEEDED)
                .set(RpmWorkflowOutbox::getFlowInstanceId, flowInstanceId)
                .set(RpmWorkflowOutbox::getProcessedTime, now)
                .set(RpmWorkflowOutbox::getLastError, null)
                .set(RpmWorkflowOutbox::getNextRetryTime, null)
                .eq(RpmWorkflowOutbox::getOutboxId, row.getOutboxId())));
    }

    private void markFailed(RpmWorkflowOutbox row, Long startedInstanceId, Exception ex) {
        int attempts = row.getAttemptCount() == null ? 1 : row.getAttemptCount();
        int max = row.getMaxAttempts() == null ? properties.getMaxAttempts() : row.getMaxAttempts();
        boolean dead = attempts >= max;
        String status = dead ? RpmWorkflowOutboxStatus.DEAD : RpmWorkflowOutboxStatus.FAILED;
        Date next = dead ? null : RpmWorkflowOutboxBackoff.nextRetryTime(
            attempts, properties.getInitialBackoffMs(), properties.getMaxBackoffMs(), System.currentTimeMillis());
        String err = clipError(ex);
        slaveTransactionHelper.runInNewSlaveTransaction(() ->
            outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                .set(RpmWorkflowOutbox::getStatus, status)
                .set(RpmWorkflowOutbox::getLastError, err)
                .set(RpmWorkflowOutbox::getNextRetryTime, next)
                .set(startedInstanceId != null, RpmWorkflowOutbox::getFlowInstanceId, startedInstanceId)
                .eq(RpmWorkflowOutbox::getOutboxId, row.getOutboxId())));
        if (dead) {
            log.error("[workflow-outbox] workflow_outbox_failed_total outboxId={} businessId={} attempts={} error={}",
                row.getOutboxId(), row.getBusinessId(), attempts, err);
        }
    }

    public RpmWorkflowOutboxMetrics snapshotMetrics() {
        return TenantHelper.ignore(() -> RpmDataPermissionIgnores.ignore("workflow-outbox:metrics", () -> {
            long pending = countStatus(RpmWorkflowOutboxStatus.PENDING)
                + countStatus(RpmWorkflowOutboxStatus.PROCESSING)
                + countStatus(RpmWorkflowOutboxStatus.FAILED);
            long dead = countStatus(RpmWorkflowOutboxStatus.DEAD);
            return new RpmWorkflowOutboxMetrics(pending, dead);
        }));
    }

    private long countStatus(String status) {
        Long n = outboxMapper.selectCount(Wrappers.<RpmWorkflowOutbox>lambdaQuery()
            .eq(RpmWorkflowOutbox::getStatus, status));
        return n == null ? 0L : n;
    }

    private Date staleBefore(Date now) {
        return new Date(now.getTime() - properties.getProcessingTimeoutMs());
    }

    private static RpmWorkflowOutboxEntityType parseEntityType(String raw) {
        if (StringUtils.isBlank(raw)) {
            throw new IllegalStateException("outbox entityType is blank");
        }
        return RpmWorkflowOutboxEntityType.valueOf(raw);
    }

    private static String clipError(Exception ex) {
        String msg = ex.getClass().getSimpleName() + ": " + StringUtils.blankToDefault(ex.getMessage(), "");
        return msg.length() <= 1000 ? msg : msg.substring(0, 1000);
    }

    private <T> T withTenant(String tenantId, java.util.function.Supplier<T> action) {
        if (StringUtils.isBlank(tenantId) || !tenantEnabled()) {
            return action.get();
        }
        return TenantHelper.dynamic(tenantId, action);
    }

    private void withTenant(String tenantId, Runnable action) {
        if (StringUtils.isBlank(tenantId) || !tenantEnabled()) {
            action.run();
            return;
        }
        TenantHelper.dynamic(tenantId, action);
    }

    private static boolean tenantEnabled() {
        try {
            return TenantHelper.isEnable();
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public record RpmWorkflowOutboxMetrics(long pendingOpenTotal, long deadTotal) {
    }
}
