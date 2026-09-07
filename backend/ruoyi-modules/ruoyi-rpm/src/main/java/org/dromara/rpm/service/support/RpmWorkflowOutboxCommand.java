package org.dromara.rpm.service.support;

import lombok.Builder;
import lombok.Value;

import java.util.Map;

/**
 * Outbox 入队命令（同事务写入，不直接起流）。
 */
@Value
@Builder
public class RpmWorkflowOutboxCommand {

    String aggregateType;
    Long aggregateId;
    Long projectId;
    String flowCode;
    String businessId;
    Map<String, Object> variables;
}
