package org.dromara.rpm.domain.constant;

/**
 * 项目结题完结申请状态
 */
public final class RpmProjectClosureRequestStatus {

    public static final String SUBMITTED = "SUBMITTED";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    private RpmProjectClosureRequestStatus() {
    }

    public static boolean isSubmitted(String status) {
        return SUBMITTED.equals(status);
    }
}
