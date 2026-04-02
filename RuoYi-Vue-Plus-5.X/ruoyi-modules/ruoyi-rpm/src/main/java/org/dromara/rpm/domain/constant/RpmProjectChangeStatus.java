package org.dromara.rpm.domain.constant;

import org.dromara.common.core.utils.StringUtils;

/**
 * 项目字段变更申请状态常量
 */
public final class RpmProjectChangeStatus {

    private RpmProjectChangeStatus() {
    }

    public static final String DRAFT = "DRAFT";
    public static final String APPROVING = "APPROVING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    public static boolean isApproving(String status) {
        return StringUtils.equals(APPROVING, status);
    }

    public static boolean isFinished(String status) {
        return StringUtils.equals(APPROVED, status) || StringUtils.equals(REJECTED, status);
    }
}

