package org.dromara.rpm.service.support;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProjectBudget;

/**
 * 预算版本状态常量与守卫（RPM-EPIC-BUDVER）。
 */
public final class RpmBudgetVersionRules {

    /** 草稿 */
    public static final String STATUS_DRAFT = "0";
    /** 已提交 */
    public static final String STATUS_SUBMITTED = "1";
    /** 已锁定 */
    public static final String STATUS_LOCKED = "2";
    /** 已变更作废 */
    public static final String STATUS_OBSOLETE = "3";

    private RpmBudgetVersionRules() {
    }

    public static void ensureDraft(RpmProjectBudget budget) {
        if (budget == null || !STATUS_DRAFT.equals(budget.getBudgetStatus())) {
            throw RpmBudgetErrorMessages.budgetNotDraft();
        }
    }

    public static void ensureDraftForDelete(RpmProjectBudget budget) {
        if (budget == null || !STATUS_DRAFT.equals(budget.getBudgetStatus())) {
            throw RpmBudgetErrorMessages.budgetNotDraftForDelete();
        }
    }

    public static void ensureSubmitted(RpmProjectBudget budget) {
        if (budget == null || !STATUS_SUBMITTED.equals(budget.getBudgetStatus())) {
            throw RpmBudgetErrorMessages.budgetTransitionInvalid();
        }
    }

    public static void ensureLocked(RpmProjectBudget budget) {
        if (budget == null || !STATUS_LOCKED.equals(budget.getBudgetStatus())) {
            throw RpmBudgetErrorMessages.budgetReviseNotLocked();
        }
    }
}
