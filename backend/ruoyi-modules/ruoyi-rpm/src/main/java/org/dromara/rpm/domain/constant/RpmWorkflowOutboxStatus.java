package org.dromara.rpm.domain.constant;

import java.util.Set;

/**
 * {@code rpm_workflow_outbox.status} 存库值。
 */
public final class RpmWorkflowOutboxStatus {

    public static final String PENDING = "PENDING";
    public static final String PROCESSING = "PROCESSING";
    public static final String FAILED = "FAILED";
    public static final String SUCCEEDED = "SUCCEEDED";
    public static final String DEAD = "DEAD";
    /** 项目删除后放弃起流；保留原命令和流程关联供审计。 */
    public static final String CANCELLED = "CANCELLED";
    /** 死信后已回退业务、释放幂等键，允许重新提交。 */
    public static final String REVERTED = "REVERTED";

    /** 仍需消费者处理的打开态（不含成功、不含死信）。死信留给人工补偿。 */
    public static final Set<String> OPEN = Set.of(PENDING, PROCESSING, FAILED);

    /** 尚未成功起流或已死信，业务侧不可视为流程已挂上。 */
    public static final Set<String> UNRESOLVED = Set.of(PENDING, PROCESSING, FAILED, DEAD);

    /** 人工重试不得抢占正在消费的命令，也不得重新打开成功或已回退的命令。 */
    public static final Set<String> MANUAL_RETRYABLE = Set.of(PENDING, FAILED, DEAD);

    private RpmWorkflowOutboxStatus() {
    }
}
