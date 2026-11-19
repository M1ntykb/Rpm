package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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

import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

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
        List<Long> ids = TenantHelper.ignore(() ->
            RpmDataPermissionIgnores.ignore("workflow-outbox:scan", () ->
                outboxMapper.selectDueIds(now, staleBefore, properties.getBatchSize())));
        int processed = 0;
        for (Long id : ids) {
            if (processById(id)) {
                processed++;
            }
        }
        return processed;
    }

    public boolean processById(Long outboxId) {
        if (outboxId == null || !properties.isEnabled()) {
            return false;
        }
        // 认领与读取在「忽略租户」下进行（调度/运维线程无租户上下文）；
        // 起流与回写必须退出忽略，让租户插件正常写入/过滤 flow_* 的 tenant_id，
        // 否则 flow_instance/flow_task/flow_user tenant_id 恒 NULL，待办列表按租户过滤查不到。
        AtomicReference<RpmWorkflowOutbox> claimed = new AtomicReference<>();
        slaveTransactionHelper.runInNewSlaveTransaction(() -> claimed.set(TenantHelper.ignore(() ->
            RpmDataPermissionIgnores.ignore("workflow-outbox:process", () -> claimAndLoad(outboxId)))));
        RpmWorkflowOutbox row = claimed.get();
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
            if (RpmWorkflowOutboxEntityType.PROJECT_DELETE.name().equals(row.getEntityType())) {
                processProjectDeletion(row);
                markSucceeded(row, null);
                return true;
            }
            startedInstanceId = startFlowAndPersist(row);
            if (startedInstanceId == null) {
                return false;
            }
            Long instanceId = startedInstanceId;
            // 后台回写没有 HTTP 登录上下文，按已认领的实体和租户定位即可；
            // 只忽略用户数据范围，保留租户过滤，且不得把扫描阶段的 ignore 带入起流。
            withTenant(row.getTenantId(), () -> RpmDataPermissionIgnores.ignore("workflow-outbox:write-back", () ->
                slaveTransactionHelper.runInNewSlaveTransaction(() ->
                    writeBack.writeFlowInstanceId(parseEntityType(row.getEntityType()), row.getEntityId(), instanceId))));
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
        StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(
            dto, row.getInitiatorUserId(), row.getInitiatorDeptId());
        if (ret == null || ret.getProcessInstanceId() == null) {
            throw new IllegalStateException("workflow start returned empty instanceId");
        }
        return ret.getProcessInstanceId();
    }

    private Long startFlowAndPersist(RpmWorkflowOutbox row) {
        return withTenant(row.getTenantId(), () -> {
            Long[] instanceId = {null};
            slaveTransactionHelper.runInNewSlaveTransaction(() -> {
                RpmWorkflowOutbox locked = outboxMapper.selectByIdForUpdate(row.getOutboxId());
                if (locked == null || !RpmWorkflowOutboxStatus.PROCESSING.equals(locked.getStatus())
                    || !Objects.equals(locked.getClaimToken(), row.getClaimToken())) {
                    return;
                }
                boolean deleting = outboxMapper.exists(Wrappers.<RpmWorkflowOutbox>lambdaQuery()
                    .eq(RpmWorkflowOutbox::getProjectId, row.getProjectId())
                    .eq(RpmWorkflowOutbox::getEntityType, RpmWorkflowOutboxEntityType.PROJECT_DELETE.name()));
                if (deleting || !writeBack.projectExists(row.getProjectId())) {
                    // 旧版本已经删除且没有清理命令时，从业务键找回可能已起流但未完成回写的实例。
                    if (!deleting) {
                        Long linked = locked.getFlowInstanceId();
                        workflowMasterTransactionHelper.closeRemovedProjectWorkflows(row.getProjectId(),
                            linked == null ? Set.of() : Set.of(linked), Set.of(row.getBusinessId()), row.getInitiatorUserId());
                    }
                    outboxMapper.update(null, cancelStartCommands().eq(RpmWorkflowOutbox::getOutboxId, row.getOutboxId())
                        .eq(RpmWorkflowOutbox::getClaimToken, row.getClaimToken()));
                    return;
                }
                instanceId[0] = locked.getFlowInstanceId();
                if (instanceId[0] == null) {
                    // 与删除清理使用同一行锁。主库起流返回后才允许清理锁定并终止刚创建的实例。
                    instanceId[0] = startFlow(row);
                    row.setFlowInstanceId(instanceId[0]);
                    outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                        .set(RpmWorkflowOutbox::getFlowInstanceId, instanceId[0])
                        .eq(RpmWorkflowOutbox::getOutboxId, row.getOutboxId()));
                }
            });
            return instanceId[0];
        });
    }

    private void processProjectDeletion(RpmWorkflowOutbox row) {
        StartProcessDTO payload = RpmWorkflowOutboxPayloadCodec.decode(row.getPayloadJson());
        Set<Long> instanceIds = new LinkedHashSet<>();
        if (payload.getVariables().get(RpmProjectWorkflowDeletion.INSTANCE_IDS) instanceof Collection<?> linkedIds) {
            linkedIds.forEach(id -> instanceIds.add(Long.valueOf(id.toString())));
        }
        withTenant(row.getTenantId(), () -> slaveTransactionHelper.runInNewSlaveTransaction(() -> {
            List<RpmWorkflowOutbox> starts = outboxMapper.selectProjectStartCommandsForUpdate(row.getProjectId());
            Set<String> businessIds = new LinkedHashSet<>();
            for (RpmWorkflowOutbox start : starts) {
                businessIds.add(start.getBusinessId());
                if (start.getFlowInstanceId() != null) {
                    instanceIds.add(start.getFlowInstanceId());
                }
            }
            workflowMasterTransactionHelper.closeRemovedProjectWorkflows(
                row.getProjectId(), instanceIds, businessIds, row.getInitiatorUserId());
            outboxMapper.update(null, cancelStartCommands()
                .eq(RpmWorkflowOutbox::getProjectId, row.getProjectId())
                .ne(RpmWorkflowOutbox::getEntityType, RpmWorkflowOutboxEntityType.PROJECT_DELETE.name())
                .in(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.UNRESOLVED));
        }));
    }

    private static LambdaUpdateWrapper<RpmWorkflowOutbox> cancelStartCommands() {
        return Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
            .set(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.CANCELLED)
            .set(RpmWorkflowOutbox::getClaimToken, null)
            .set(RpmWorkflowOutbox::getLastError, null)
            .set(RpmWorkflowOutbox::getNextRetryTime, null)
            .set(RpmWorkflowOutbox::getProcessedTime, new Date());
    }

    private void markSucceeded(RpmWorkflowOutbox row, Long flowInstanceId) {
        Date now = new Date();
        int n = withTenant(row.getTenantId(), () -> slaveUpdate(() ->
            outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                .set(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.SUCCEEDED)
                .set(RpmWorkflowOutbox::getFlowInstanceId, flowInstanceId)
                .set(RpmWorkflowOutbox::getProcessedTime, now)
                .set(RpmWorkflowOutbox::getLastError, null)
                .set(RpmWorkflowOutbox::getNextRetryTime, null)
                .eq(RpmWorkflowOutbox::getOutboxId, row.getOutboxId())
                .eq(RpmWorkflowOutbox::getClaimToken, row.getClaimToken()))));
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
        int n = withTenant(row.getTenantId(), () -> slaveUpdate(() ->
            outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                .set(RpmWorkflowOutbox::getStatus, status)
                .set(RpmWorkflowOutbox::getLastError, err)
                .set(RpmWorkflowOutbox::getNextRetryTime, next)
                .set(startedInstanceId != null, RpmWorkflowOutbox::getFlowInstanceId, startedInstanceId)
                .eq(RpmWorkflowOutbox::getOutboxId, row.getOutboxId())
                .eq(RpmWorkflowOutbox::getClaimToken, row.getClaimToken()))));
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
        String tid = StringUtils.blankToDefault(tenantId, RpmWorkflowOutboxKeys.DEFAULT_TENANT);
        if (!tenantEnabled() || Objects.equals(tid, TenantHelper.getTenantId())) {
            return action.get();
        }
        return TenantHelper.dynamic(tid, action);
    }

    private void withTenant(String tenantId, Runnable action) {
        String tid = StringUtils.blankToDefault(tenantId, RpmWorkflowOutboxKeys.DEFAULT_TENANT);
        if (!tenantEnabled() || Objects.equals(tid, TenantHelper.getTenantId())) {
            action.run();
            return;
        }
        TenantHelper.dynamic(tid, action);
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
