package org.dromara.rpm.service.support;

import org.dromara.common.core.utils.StringUtils;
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
}
