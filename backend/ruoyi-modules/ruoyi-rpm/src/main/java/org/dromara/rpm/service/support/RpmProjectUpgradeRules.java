package org.dromara.rpm.service.support;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.constant.RpmProjectKind;

import java.util.Set;

/**
 * C→B、B→A 逐级升级准入。
 */
public final class RpmProjectUpgradeRules {

    private static final Set<String> ELIGIBLE_STATUSES = Set.of(
        "IN_PROGRESS", "PENDING_ACCEPTANCE", "COMPLETED");

    private static final Set<String> FORBIDDEN_STATUSES = Set.of(
        "TERMINATED", "ARCHIVED", "CLOSED");

    private RpmProjectUpgradeRules() {
    }

    public static String requiredSourceCategory(String toCategory) {
        String to = RpmProjectCategoryPolicy.normalizeCategory(toCategory);
        if (RpmProjectCategoryPolicy.CATEGORY_B.equals(to)) {
            return RpmProjectCategoryPolicy.CATEGORY_C;
        }
        if (RpmProjectCategoryPolicy.CATEGORY_A.equals(to)) {
            return RpmProjectCategoryPolicy.CATEGORY_B;
        }
        return null;
    }

    public static void assertUpgradePath(String fromCategory, String toCategory) {
        String from = RpmProjectCategoryPolicy.normalizeCategory(fromCategory);
        String to = RpmProjectCategoryPolicy.normalizeCategory(toCategory);
        String expected = requiredSourceCategory(to);
        if (expected == null || !expected.equals(from)) {
            throw RpmApprovalErrorMessages.upgradePathInvalid();
        }
    }

    public static boolean isEligibleStatus(String applyStatus, String projectStatus) {
        if (!"2".equals(applyStatus)) {
            return false;
        }
        if (StringUtils.isBlank(projectStatus) || FORBIDDEN_STATUSES.contains(projectStatus)) {
            return false;
        }
        return ELIGIBLE_STATUSES.contains(projectStatus);
    }

    public static void assertEligible(String applyStatus, String projectStatus, String projectKind) {
        if (RpmProjectKind.isSpecial(projectKind)) {
            throw RpmApprovalErrorMessages.upgradeKindForbidden();
        }
        if (!isEligibleStatus(applyStatus, projectStatus)) {
            throw RpmApprovalErrorMessages.upgradeSourceNotEligible();
        }
    }
}
