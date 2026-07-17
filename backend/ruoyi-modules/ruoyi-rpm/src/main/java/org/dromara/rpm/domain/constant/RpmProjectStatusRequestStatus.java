package org.dromara.rpm.domain.constant;

import org.dromara.common.core.utils.StringUtils;

/**
 * 项目状态变更申请状态常量
 */
public final class RpmProjectStatusRequestStatus {

    private RpmProjectStatusRequestStatus() {
    }

    public static final String SUBMITTED = "SUBMITTED";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    public static boolean isSubmitted(String status) {
        return StringUtils.equals(SUBMITTED, status);
    }

    public static boolean isFinished(String status) {
        return StringUtils.equals(APPROVED, status) || StringUtils.equals(REJECTED, status);
    }
}

