package org.dromara.rpm.domain.constant;

/**
 * 项目终止申请状态
 */
public final class RpmProjectTerminateStatus {

    public static final String SUBMITTED = "SUBMITTED";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    private RpmProjectTerminateStatus() {
    }

    public static boolean isSubmitted(String status) {
        return SUBMITTED.equals(status);
    }
}
