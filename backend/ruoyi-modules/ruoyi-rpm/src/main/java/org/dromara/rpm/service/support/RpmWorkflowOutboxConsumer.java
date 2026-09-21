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
import java.util.UUID;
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
        // 认领与读取在「忽略租户」下进行（调度/运维线程无租户上下文）；
        // 起流与回写必须退出忽略，让租户插件正常写入/过滤 flow_* 的 tenant_id，
        // 否则 flow_instance/flow_task/flow_user tenant_id 恒 NULL，待办列表按租户过滤查不到。
        RpmWorkflowOutbox row = TenantHelper.ignore(() ->
            RpmDataPermissionIgnores.ignore("workflow-outbox:process", () -> claimAndLoad(outboxId)));
        if (row == null) {
            return false;
        }
        return doProcess(row);
    }

    /** 认领并加载 Outbox 行；认领失败或行不存在返回 null */
    private RpmWorkflowOutbox claimAndLoad(Long outboxId) {
        Date now = new Date();
        String claimToken = UUID.randomUUID().toString();
        int claimed = outboxMapper.claim(outboxId, now, staleBefore(now), claimToken);
        if (claimed <= 0) {
            return null;
        }
        RpmWorkflowOutbox row = outboxMapper.selectById(outboxId);
        if (row == null) {
            return null;
        }
        row.setClaimToken(claimToken);
        return row;
    }

    private boolean doProcess(RpmWorkflowOutbox row) {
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
        int n = slaveUpdate(() ->
            outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                .set(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.SUCCEEDED)
                .set(RpmWorkflowOutbox::getFlowInstanceId, flowInstanceId)
                .set(RpmWorkflowOutbox::getProcessedTime, now)
                .set(RpmWorkflowOutbox::getLastError, null)
                .set(RpmWorkflowOutbox::getNextRetryTime, null)
                .eq(RpmWorkflowOutbox::getOutboxId, row.getOutboxId())
                .eq(RpmWorkflowOutbox::getClaimToken, row.getClaimToken())));
        if (n <= 0) {
            log.warn("[workflow-outbox] markSucceeded skipped claim-token mismatch outboxId={}", row.getOutboxId());
        }
    }

    private void markFailed(RpmWorkflowOutbox row, Long startedInstanceId, Exception ex) {
        int attempts = row.getAttemptCount() == null ? 1 : row.getAttemptCount();
        int max = row.getMaxAttempts() == null ? properties.getMaxAttempts() : row.getMaxAttempts();
        boolean dead = attempts >= max;
        String status = dead ? RpmWorkflowOutboxStatus.DEAD : RpmWorkflowOutboxStatus.FAILED;
        Date next = dead ? null : RpmWorkflowOutboxBackoff.nextRetryTime(
            attempts, properties.getInitialBackoffMs(), properties.getMaxBackoffMs(), System.currentTimeMillis());
        String err = clipError(ex);
        int n = slaveUpdate(() ->
            outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                .set(RpmWorkflowOutbox::getStatus, status)
                .set(RpmWorkflowOutbox::getLastError, err)
                .set(RpmWorkflowOutbox::getNextRetryTime, next)
                .set(startedInstanceId != null, RpmWorkflowOutbox::getFlowInstanceId, startedInstanceId)
                .eq(RpmWorkflowOutbox::getOutboxId, row.getOutboxId())
                .eq(RpmWorkflowOutbox::getClaimToken, row.getClaimToken())));
        if (n <= 0) {
            log.warn("[workflow-outbox] markFailed skipped claim-token mismatch outboxId={}", row.getOutboxId());
            return;
        }
        if (dead) {
            log.error("[workflow-outbox] workflow_outbox_dead_total outboxId={} businessId={} attempts={}",
                row.getOutboxId(), row.getBusinessId(), attempts);
        }
    }

    private int slaveUpdate(java.util.function.IntSupplier action) {
        int[] affected = {0};
        slaveTransactionHelper.runInNewSlaveTransaction(() -> affected[0] = action.getAsInt());
        return affected[0];
    }

    public RpmWorkflowOutboxMetrics snapshotMetrics() {
        return TenantHelper.ignore(() -> RpmDataPermissionIgnores.ignore("workflow-outbox:metrics", () -> {
            long pending = countStatus(RpmWorkflowOutboxStatus.PENDING)
                + countStatus(RpmWorkflowOutboxStatus.PROCESSING);
            long failed = countStatus(RpmWorkflowOutboxStatus.FAILED);
            long dead = countStatus(RpmWorkflowOutboxStatus.DEAD);
            Date staleBefore = staleBefore(new Date());
            Long stale = outboxMapper.selectCount(Wrappers.<RpmWorkflowOutbox>lambdaQuery()
                .eq(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.PROCESSING)
                .le(RpmWorkflowOutbox::getUpdateTime, staleBefore));
            return new RpmWorkflowOutboxMetrics(pending, failed, dead, stale == null ? 0L : stale);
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

    public record RpmWorkflowOutboxMetrics(long pendingOpenTotal, long failedTotal, long deadTotal, long staleProcessingTotal) {
    }
}
