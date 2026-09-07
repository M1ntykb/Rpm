package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 工作流起流 Outbox（从库 {@code rpm_workflow_outbox}）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_workflow_outbox")
public class RpmWorkflowOutbox extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "outbox_id")
    private Long outboxId;

    private String idempotencyKey;

    private String flowCode;

    private String businessId;

    private String entityType;

    private Long entityId;

    private Long projectId;

    private String payloadJson;

    private String status;

    private Integer attemptCount;

    private Integer maxAttempts;

    private Date nextRetryTime;

    private String lastError;

    private Long flowInstanceId;

    private Long initiatorUserId;

    private Long initiatorDeptId;

    private Date processedTime;

    /** 本次领取令牌，markSucceeded/markFailed 必须带同一 token，避免多节点陈旧 PROCESSING 互相覆盖。 */
    private String claimToken;
}
