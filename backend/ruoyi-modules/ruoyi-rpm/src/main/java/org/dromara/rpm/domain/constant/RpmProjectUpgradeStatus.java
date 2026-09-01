package org.dromara.rpm.domain.constant;

/**
 * 升级申报申请状态。
 */
public final class RpmProjectUpgradeStatus {

    public static final String DRAFT = "DRAFT";
    public static final String APPROVING = "APPROVING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    private RpmProjectUpgradeStatus() {
    }

    public static boolean isOpen(String status) {
        return DRAFT.equals(status) || APPROVING.equals(status);
    }

    public static boolean isApproving(String status) {
        return APPROVING.equals(status);
    }

    public static boolean isDraft(String status) {
        return DRAFT.equals(status);
    }

    public static boolean isFinished(String status) {
        return APPROVED.equals(status) || REJECTED.equals(status);
    }
}
