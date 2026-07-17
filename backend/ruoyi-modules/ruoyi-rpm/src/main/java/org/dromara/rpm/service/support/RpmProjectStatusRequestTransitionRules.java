package org.dromara.rpm.service.support;

import java.util.Set;

/**
 * 项目状态变更申请：允许的 from→to 与禁止作为「目标状态」的取值（与字典 rpm_project_status 对齐）。
 */
public final class RpmProjectStatusRequestTransitionRules {

    private RpmProjectStatusRequestTransitionRules() {
    }

    /**
     * 不允许作为状态变更申请「目标状态」的生命周期状态（业务上不应回退/切入筹备、立项审批中）。
     */
    public static boolean isForbiddenTargetStatus(String toStatus) {
        return "PREPARING".equals(toStatus)
            || "APPROVING".equals(toStatus)
            || "CLOSING".equals(toStatus);
    }

    private static final Set<String> ALLOWED = Set.of(
        "IN_PROGRESS|SUSPENDED",
        "SUSPENDED|IN_PROGRESS",
        "IN_PROGRESS|PENDING_ACCEPTANCE",
        "PENDING_ACCEPTANCE|IN_PROGRESS",
        "PREPARING|IN_PROGRESS",
        "PREPARING|SUSPENDED",
        "PREPARING|PENDING_ACCEPTANCE",
        "APPROVING|IN_PROGRESS",
        "APPROVING|SUSPENDED",
        "APPROVING|PENDING_ACCEPTANCE",
        "CHANGING|IN_PROGRESS",
        "CHANGING|SUSPENDED",
        "CHANGING|PENDING_ACCEPTANCE");

    public static boolean isAllowedTransition(String from, String to) {
        if (from == null || to == null) {
            return false;
        }
        if (isForbiddenTargetStatus(to)) {
            return false;
        }
        return ALLOWED.contains(from + "|" + to);
    }
}
