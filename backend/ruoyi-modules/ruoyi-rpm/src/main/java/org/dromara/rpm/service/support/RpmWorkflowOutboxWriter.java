package org.dromara.rpm.service.support;

import cn.hutool.json.JSONUtil;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * 在 RPM 从库事务内写入 Outbox（与业务更新同事务）。
 */
@RequiredArgsConstructor
@Component
@DS("slave")
public class RpmWorkflowOutboxWriter {

    private final RpmWorkflowOutboxMapper outboxMapper;

    /**
     * 按 businessId 幂等入队：已成功则复用；处理中/待重试则复用原行；否则插入 PENDING。
     */
    public RpmWorkflowOutbox enqueue(RpmWorkflowOutboxCommand command) {
        if (command == null || StringUtils.isBlank(command.getBusinessId())) {
            throw new IllegalArgumentException("outbox businessId is required");
        }
        RpmWorkflowOutbox existing = outboxMapper.selectOne(
            Wrappers.<RpmWorkflowOutbox>lambdaQuery()
                .eq(RpmWorkflowOutbox::getBusinessId, command.getBusinessId())
                .last("LIMIT 1"));
        if (existing != null) {
            if (RpmWorkflowOutboxStatus.SUCCEEDED.equals(existing.getOutboxStatus())
                && existing.getFlowInstanceId() != null) {
                return existing;
            }
            existing.setPayloadJson(JSONUtil.toJsonStr(command.getVariables()));
            existing.setAggregateType(command.getAggregateType());
            existing.setAggregateId(command.getAggregateId());
            existing.setProjectId(command.getProjectId());
            existing.setFlowCode(command.getFlowCode());
            if (RpmWorkflowOutboxStatus.DEAD.equals(existing.getOutboxStatus())) {
                existing.setOutboxStatus(RpmWorkflowOutboxStatus.PENDING);
                existing.setNextRetryTime(new Date());
                existing.setLastError(null);
            }
            outboxMapper.updateById(existing);
            return existing;
        }
        RpmWorkflowOutbox row = new RpmWorkflowOutbox();
        row.setAggregateType(command.getAggregateType());
        row.setAggregateId(command.getAggregateId());
        row.setProjectId(command.getProjectId());
        row.setFlowCode(command.getFlowCode());
        row.setBusinessId(command.getBusinessId());
        row.setPayloadJson(command.getVariables() == null ? "{}" : JSONUtil.toJsonStr(command.getVariables()));
        row.setOutboxStatus(RpmWorkflowOutboxStatus.PENDING);
        row.setAttemptCount(0);
        row.setNextRetryTime(new Date());
        outboxMapper.insert(row);
        return row;
    }
}
