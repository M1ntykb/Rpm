package org.dromara.rpm.service.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.domain.dto.StartProcessReturnDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Outbox 最小派发器：同请求 afterCommit 立即起流；失败指数退避，超限标 DEAD。
 *
 * <p>非生产完备：单进程 {@code @Scheduled} 轮询、无跨实例锁、无指标导出、无人工补偿台。</p>
 */
@Slf4j
@RequiredArgsConstructor
@Component
@DS("slave")
public class RpmWorkflowOutboxDispatcher {

    static final int MAX_ATTEMPTS = 8;
    static final int MAX_BACKOFF_SECONDS = 300;
    static final int CLAIM_BATCH = 20;

    private final RpmWorkflowOutboxMapper outboxMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectClosureRequestMapper closureRequestMapper;
    private final RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;

    /**
     * 业务事务内调用：无事务则立即派发并返回 instanceId；有事务则 afterCommit 派发，返回已成功记录的 instanceId 或 null。
     */
    public Long dispatchAfterCommitOrNow(RpmWorkflowOutbox row) {
        if (row == null || row.getOutboxId() == null) {
            return null;
        }
        if (RpmWorkflowOutboxStatus.SUCCEEDED.equals(row.getOutboxStatus()) && row.getFlowInstanceId() != null) {
            return row.getFlowInstanceId();
        }
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            return dispatch(row.getOutboxId());
        }
        Long outboxId = row.getOutboxId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    dispatch(outboxId);
                } catch (Exception ex) {
                    log.warn("[workflow-outbox] afterCommit dispatch failed outboxId={} error={}",
                        outboxId, ex.getMessage());
                }
            }
        });
        return row.getFlowInstanceId();
    }

    public Long dispatch(Long outboxId) {
        return RpmDataPermissionIgnores.ignore("workflow-outbox:dispatch", () -> doDispatch(outboxId));
    }

    public int dispatchDue() {
        return RpmDataPermissionIgnores.ignore("workflow-outbox:retry", this::doDispatchDue);
    }

    private int doDispatchDue() {
        Date now = new Date();
        List<RpmWorkflowOutbox> due = outboxMapper.selectList(
            Wrappers.<RpmWorkflowOutbox>lambdaQuery()
                .in(RpmWorkflowOutbox::getOutboxStatus,
                    RpmWorkflowOutboxStatus.PENDING, RpmWorkflowOutboxStatus.FAILED)
                .le(RpmWorkflowOutbox::getNextRetryTime, now)
                .orderByAsc(RpmWorkflowOutbox::getNextRetryTime)
                .last("LIMIT " + CLAIM_BATCH));
        int ok = 0;
        for (RpmWorkflowOutbox row : due) {
            try {
                if (doDispatch(row.getOutboxId()) != null) {
                    ok++;
                }
            } catch (Exception ex) {
                log.warn("[workflow-outbox] retry failed outboxId={} error={}", row.getOutboxId(), ex.getMessage());
            }
        }
        return ok;
    }

    private Long doDispatch(Long outboxId) {
        RpmWorkflowOutbox row = outboxMapper.selectById(outboxId);
        if (row == null) {
            return null;
        }
        if (RpmWorkflowOutboxStatus.SUCCEEDED.equals(row.getOutboxStatus()) && row.getFlowInstanceId() != null) {
            return row.getFlowInstanceId();
        }
        if (RpmWorkflowOutboxStatus.DEAD.equals(row.getOutboxStatus())) {
            return null;
        }
        int attempts = row.getAttemptCount() == null ? 0 : row.getAttemptCount();
        row.setOutboxStatus(RpmWorkflowOutboxStatus.PROCESSING);
        row.setAttemptCount(attempts + 1);
        outboxMapper.updateById(row);

        try {
            StartProcessDTO dto = new StartProcessDTO();
            dto.setBusinessId(row.getBusinessId());
            dto.setFlowCode(row.getFlowCode());
            if (StrUtil.isNotBlank(row.getPayloadJson())) {
                JSONObject obj = JSONUtil.parseObj(row.getPayloadJson());
                Map<String, Object> vars = new HashMap<>(obj.size());
                vars.putAll(obj);
                dto.setVariables(vars);
            }
            StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(dto);
            if (ret == null || ret.getProcessInstanceId() == null) {
                throw new IllegalStateException("startWorkFlow returned no instanceId");
            }
            Long instanceId = ret.getProcessInstanceId();
            row.setFlowInstanceId(instanceId);
            row.setOutboxStatus(RpmWorkflowOutboxStatus.SUCCEEDED);
            row.setLastError(null);
            outboxMapper.updateById(row);
            linkBack(row, instanceId);
            return instanceId;
        } catch (Exception ex) {
            markFailed(row, ex);
            throw ex instanceof RuntimeException runtime ? runtime : new IllegalStateException(ex);
        }
    }

    private void markFailed(RpmWorkflowOutbox row, Exception ex) {
        int attempts = row.getAttemptCount() == null ? 1 : row.getAttemptCount();
        row.setLastError(StrUtil.sub(StrUtil.blankToDefault(ex.getMessage(), ex.getClass().getSimpleName()), 0, 500));
        if (attempts >= MAX_ATTEMPTS) {
            row.setOutboxStatus(RpmWorkflowOutboxStatus.DEAD);
            log.error("[workflow-outbox] dead-letter outboxId={} businessId={} attempts={}",
                row.getOutboxId(), row.getBusinessId(), attempts);
        } else {
            row.setOutboxStatus(RpmWorkflowOutboxStatus.FAILED);
            int delay = Math.min(MAX_BACKOFF_SECONDS, 1 << Math.min(attempts, 8));
            row.setNextRetryTime(new Date(System.currentTimeMillis() + delay * 1000L));
        }
        outboxMapper.updateById(row);
    }

    private void linkBack(RpmWorkflowOutbox row, Long instanceId) {
        if (RpmWorkflowOutbox.AGGREGATE_PROJECT.equals(row.getAggregateType()) && row.getAggregateId() != null) {
            RpmProject p = projectMapper.selectById(row.getAggregateId());
            if (p != null && p.getFlowInstanceId() == null) {
                p.setFlowInstanceId(instanceId);
                projectMapper.updateById(p);
            }
            return;
        }
        if (RpmWorkflowOutbox.AGGREGATE_CLOSURE_REQUEST.equals(row.getAggregateType()) && row.getAggregateId() != null) {
            RpmProjectClosureRequest req = closureRequestMapper.selectById(row.getAggregateId());
            if (req != null && req.getFlowInstanceId() == null) {
                req.setFlowInstanceId(instanceId);
                closureRequestMapper.updateById(req);
            }
        }
    }
}
