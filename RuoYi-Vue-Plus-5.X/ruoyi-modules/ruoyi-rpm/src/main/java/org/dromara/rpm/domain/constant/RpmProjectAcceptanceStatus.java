package org.dromara.rpm.domain.constant;

import org.dromara.common.core.utils.StringUtils;

/**
 * 项目验收评审申请状态常量
 */
public final class RpmProjectAcceptanceStatus {

    private RpmProjectAcceptanceStatus() {
    }

    public static final String SUBMITTED = "SUBMITTED";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    public static boolean isSubmitted(String status) {
        return StringUtils.equals(SUBMITTED, status);
    }

    public static boolean isApproved(String status) {
        return StringUtils.equals(APPROVED, status);
    }

    public static boolean isFinished(String status) {
        return StringUtils.equals(APPROVED, status) || StringUtils.equals(REJECTED, status);
    }
}
