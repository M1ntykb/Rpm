package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.config.RpmWorkflowOutboxProperties;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;

/**
 * 在 RPM 从库事务中写入起流 Outbox，提交后再异步由消费者在主库幂等起流。
 */
@Slf4j
@DS("slave")
@Component
public class RpmWorkflowOutboxPublisher {

    private final RpmWorkflowOutboxMapper outboxMapper;
    private final RpmWorkflowOutboxProperties properties;
    private final RpmWorkflowOutboxDispatcher dispatcher;

    public RpmWorkflowOutboxPublisher(RpmWorkflowOutboxMapper outboxMapper,
                                      RpmWorkflowOutboxProperties properties,
                                      @Lazy RpmWorkflowOutboxDispatcher dispatcher) {
        this.outboxMapper = outboxMapper;
        this.properties = properties;
        this.dispatcher = dispatcher;
    }

    public Long enqueue(RpmWorkflowOutboxCommand command) {
        Objects.requireNonNull(command, "outbox command is required");
        Objects.requireNonNull(command.entityType(), "entityType is required");
        StartProcessDTO dto = command.startProcess();
        if (dto == null || StringUtils.isBlank(dto.getBusinessId()) || StringUtils.isBlank(dto.getFlowCode())) {
            throw new IllegalArgumentException("outbox command requires businessId and flowCode");
        }
        if (command.entityId() == null || command.projectId() == null) {
            throw new IllegalArgumentException("outbox command requires entityId and projectId");
        }
        String tenantId = StringUtils.blankToDefault(command.tenantId(), RpmWorkflowOutboxKeys.DEFAULT_TENANT);
        String idempotencyKey = RpmWorkflowOutboxKeys.compose(tenantId, dto.getBusinessId());
        RpmWorkflowOutbox row = new RpmWorkflowOutbox();
        row.setTenantId(tenantId);
        row.setIdempotencyKey(idempotencyKey);
        row.setFlowCode(dto.getFlowCode());
        row.setBusinessId(dto.getBusinessId());
        row.setEntityType(command.entityType().name());
        row.setEntityId(command.entityId());
        row.setProjectId(command.projectId());
        row.setPayloadJson(RpmWorkflowOutboxPayloadCodec.encode(dto));
        row.setStatus(RpmWorkflowOutboxStatus.PENDING);
        row.setAttemptCount(0);
        row.setMaxAttempts(properties.getMaxAttempts());
        // 首次投递立即可认领。DATETIME(0) 会把毫秒舍入到下一秒，
        // 写入当前时间可能让 after-commit 首次认领误判为尚未到期。
        row.setNextRetryTime(null);
        captureInitiator(row);
        try {
            outboxMapper.insert(row);
        } catch (DuplicateKeyException ex) {
            return handleDuplicate(idempotencyKey, ex);
        }
        scheduleProcess(row.getOutboxId(), command.entityType() == RpmWorkflowOutboxEntityType.PROJECT_DELETE);
        return row.getOutboxId();
    }

    public void assertNoOpenCommand(RpmWorkflowOutboxEntityType entityType, Long entityId) {
        if (hasCommandIn(entityType, entityId, RpmWorkflowOutboxStatus.OPEN)) {
            throw RpmApprovalErrorMessages.manualApprovalForbiddenByFlow();
        }
    }

    public boolean hasUnresolvedCommand(RpmWorkflowOutboxEntityType entityType, Long entityId) {
        return hasCommandIn(entityType, entityId, RpmWorkflowOutboxStatus.UNRESOLVED);
    }

    private Long handleDuplicate(String idempotencyKey, DuplicateKeyException ex) {
        RpmWorkflowOutbox existing = outboxMapper.selectOne(Wrappers.<RpmWorkflowOutbox>lambdaQuery()
            .eq(RpmWorkflowOutbox::getIdempotencyKey, idempotencyKey));
        if (existing == null) {
            throw ex;
        }
        String status = existing.getStatus();
        if (RpmWorkflowOutboxStatus.SUCCEEDED.equals(status)) {
            log.info("[workflow-outbox] duplicate command already succeeded outboxId={} key={}",
                existing.getOutboxId(), idempotencyKey);
            return existing.getOutboxId();
        }
        if (RpmWorkflowOutboxStatus.DEAD.equals(status) || RpmWorkflowOutboxStatus.REVERTED.equals(status)) {
            throw RpmApprovalErrorMessages.outboxDeadNeedsReplay();
        }
        if (RpmWorkflowOutboxStatus.OPEN.contains(status)) {
            log.info("[workflow-outbox] duplicate open command reused outboxId={} status={} key={}",
                existing.getOutboxId(), status, idempotencyKey);
            scheduleProcess(existing.getOutboxId(),
                RpmWorkflowOutboxEntityType.PROJECT_DELETE.name().equals(existing.getEntityType()));
            return existing.getOutboxId();
        }
        throw RpmApprovalErrorMessages.outboxDeadNeedsReplay();
    }

    private boolean hasCommandIn(RpmWorkflowOutboxEntityType entityType, Long entityId, Set<String> statuses) {
        if (entityType == null || entityId == null || statuses == null || statuses.isEmpty()) {
            return false;
        }
        Long cnt = outboxMapper.selectCount(Wrappers.<RpmWorkflowOutbox>lambdaQuery()
            .eq(RpmWorkflowOutbox::getEntityType, entityType.name())
            .eq(RpmWorkflowOutbox::getEntityId, entityId)
            .in(RpmWorkflowOutbox::getStatus, statuses));
        return cnt != null && cnt > 0;
    }

    private void captureInitiator(RpmWorkflowOutbox row) {
        try {
            if (!LoginHelper.isLogin()) {
                return;
            }
            row.setInitiatorUserId(LoginHelper.getUserId());
            row.setInitiatorDeptId(LoginHelper.getDeptId());
        } catch (RuntimeException ex) {
            log.debug("[workflow-outbox] skip initiator capture: {}", ex.getMessage());
        }
    }

    private void scheduleProcess(Long outboxId, boolean projectDeletion) {
        if (outboxId == null || !properties.isEnabled()) {
            return;
        }
        Runnable task = () -> {
            try {
                if (projectDeletion) {
                    dispatcher.processDeletionAfterCommit(outboxId);
                } else {
                    dispatcher.processAfterCommit(outboxId);
                }
            } catch (RejectedExecutionException ex) {
                log.warn("[workflow-outbox] async queue full, scheduler will drain outboxId={}", outboxId);
            } catch (Exception ex) {
                log.warn("[workflow-outbox] after-commit dispatch failed outboxId={}", outboxId, ex);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()
            && TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
            return;
        }
        task.run();
    }
}
