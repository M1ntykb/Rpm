package org.dromara.rpm.domain.constant;

/**
 * {@code rpm_workflow_outbox.outbox_status} 存库值。
 */
public final class RpmWorkflowOutboxStatus {

    public static final String PENDING = "PENDING";
    public static final String PROCESSING = "PROCESSING";
    public static final String SUCCEEDED = "SUCCEEDED";
    public static final String FAILED = "FAILED";
    public static final String DEAD = "DEAD";

    private RpmWorkflowOutboxStatus() {
    }
}
