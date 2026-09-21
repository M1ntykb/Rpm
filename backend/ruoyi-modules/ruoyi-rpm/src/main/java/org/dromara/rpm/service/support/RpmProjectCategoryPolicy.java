package org.dromara.rpm.service.support;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.constant.RpmPlanPurpose;
import org.dromara.rpm.domain.constant.RpmProjectKind;

/**
 * 标准项目新建锁定 C 类；开放/合作走独立赛道。
 */
public final class RpmProjectCategoryPolicy {

    public static final String CATEGORY_A = "A";
    public static final String CATEGORY_B = "B";
    public static final String CATEGORY_C = "C";
    public static final String CATEGORY_O = "O";

    private RpmProjectCategoryPolicy() {
    }

    public static String normalizeCategory(String category) {
        return StringUtils.isBlank(category) ? "" : category.trim().toUpperCase();
    }

    public static boolean isAbcOrO(String category) {
        String c = normalizeCategory(category);
        return CATEGORY_A.equals(c) || CATEGORY_B.equals(c) || CATEGORY_C.equals(c) || CATEGORY_O.equals(c);
    }

    /**
     * 新建标准项目（非历史补录）只允许 C。
     * 已有 A/B 草稿继续保存时不走此方法。
     */
    public static void assertNewStandardApplyCategory(String category, String projectKind, String entrySource) {
        if (!RpmProjectKind.isStandard(projectKind)) {
            return;
        }
        if (RpmHistoricalArchiveConstants.ENTRY_SOURCE_HISTORICAL.equals(entrySource)) {
            return;
        }
        String c = normalizeCategory(category);
        if (StringUtils.isBlank(c) || CATEGORY_C.equals(c)) {
            return;
        }
        throw RpmProjectLifecycleErrorMessages.newStandardApplyMustBeC();
    }

    public static String defaultCategoryForKind(String projectKind, String requestedCategory) {
        if (RpmProjectKind.isSpecial(projectKind)) {
            return CATEGORY_O;
        }
        String c = normalizeCategory(requestedCategory);
        if (StringUtils.isBlank(c)) {
            return CATEGORY_C;
        }
        return c;
    }

    public static String defaultKind(String projectKind) {
        return RpmProjectKind.normalize(projectKind);
    }

    /**
     * 新建时锁定赛道：有申报计划则跟计划用途走，避免客户端把专项草稿写成 STANDARD。
     */
    public static String lockKindOnInsert(String requestedKind, String planPurpose) {
        if (StringUtils.isNotBlank(planPurpose)) {
            String purpose = RpmPlanPurpose.normalize(planPurpose);
            if (RpmPlanPurpose.OPEN_TOPIC.equals(purpose)) {
                return RpmProjectKind.OPEN_TOPIC;
            }
            if (RpmPlanPurpose.COOP_RD.equals(purpose)) {
                return RpmProjectKind.COOP_RD;
            }
            if (RpmPlanPurpose.NEW_APPLY.equals(purpose) || RpmPlanPurpose.UPGRADE.equals(purpose)) {
                return RpmProjectKind.STANDARD;
            }
        }
        return defaultKind(requestedKind);
    }
}
