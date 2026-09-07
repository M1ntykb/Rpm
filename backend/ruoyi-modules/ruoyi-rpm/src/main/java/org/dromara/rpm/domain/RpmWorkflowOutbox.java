package org.dromara.rpm.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tenant.core.TenantEntity;

import java.io.Serial;
import java.util.Date;

/**
 * 工作流起流 Outbox {@code rpm_workflow_outbox}（从库）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("rpm_workflow_outbox")
public class RpmWorkflowOutbox extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String AGGREGATE_PROJECT = "PROJECT";
    public static final String AGGREGATE_CLOSURE_REQUEST = "CLOSURE_REQUEST";

    @TableId(value = "outbox_id")
    private Long outboxId;

    private String aggregateType;

    private Long aggregateId;

    private Long projectId;

    private String flowCode;

    private String businessId;

    private String payloadJson;

    private String outboxStatus;

    private Integer attemptCount;

    private Date nextRetryTime;

    private String lastError;

    private Long flowInstanceId;
}
