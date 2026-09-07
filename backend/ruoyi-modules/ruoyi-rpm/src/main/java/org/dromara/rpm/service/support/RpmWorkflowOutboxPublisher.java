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

import java.util.Date;
import java.util.Objects;
import java.util.Set;

/**
 * 在 RPM 从库事务中写入起流 Outbox，提交后再由消费者在主库幂等起流。
 */
@Slf4j
@DS("slave")
@Component
public class RpmWorkflowOutboxPublisher {

    private final RpmWorkflowOutboxMapper outboxMapper;
    private final RpmWorkflowOutboxProperties properties;
    private final RpmWorkflowOutboxConsumer consumer;

    public RpmWorkflowOutboxPublisher(RpmWorkflowOutboxMapper outboxMapper,
                                      RpmWorkflowOutboxProperties properties,
                                      @Lazy RpmWorkflowOutboxConsumer consumer) {
        this.outboxMapper = outboxMapper;
        this.properties = properties;
        this.consumer = consumer;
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
        row.setNextRetryTime(new Date());
        captureInitiator(row);
        try {
            outboxMapper.insert(row);
        } catch (DuplicateKeyException ex) {
            RpmWorkflowOutbox existing = outboxMapper.selectOne(Wrappers.<RpmWorkflowOutbox>lambdaQuery()
                .eq(RpmWorkflowOutbox::getIdempotencyKey, idempotencyKey));
            if (existing == null) {
                throw ex;
            }
            log.info("[workflow-outbox] duplicate command reused outboxId={} key={}",
                existing.getOutboxId(), idempotencyKey);
            scheduleProcess(existing.getOutboxId());
            return existing.getOutboxId();
        }
        scheduleProcess(row.getOutboxId());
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

    private void scheduleProcess(Long outboxId) {
        if (outboxId == null || !properties.isEnabled()) {
            return;
        }
        Runnable task = () -> {
            try {
                consumer.processById(outboxId);
            } catch (Exception ex) {
                log.warn("[workflow-outbox] after-commit process failed outboxId={}", outboxId, ex);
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
