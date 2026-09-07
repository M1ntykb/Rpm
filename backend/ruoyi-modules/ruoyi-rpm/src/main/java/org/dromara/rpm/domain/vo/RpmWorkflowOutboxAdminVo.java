package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * Outbox 运维列表/操作回执。
 * <p>故意不包含 {@code lastError}、{@code payloadJson}：内部异常与起流快照仅允许查库，禁止经 API 回显。
 */
@Data
public class RpmWorkflowOutboxAdminVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long outboxId;

    private String tenantId;

    private String flowCode;

    private String businessId;

    private String entityType;

    private Long entityId;

    private Long projectId;

    private String status;

    private Integer attemptCount;

    private Integer maxAttempts;

    private Date nextRetryTime;

    private Long flowInstanceId;

    private Date processedTime;

    private Date createTime;

    private Date updateTime;
}
