package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.RpmProjectBudget;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("dev")
class RpmBudgetVersionRulesTest {

    @Test
    void ensureDraft_shouldPassForDraftStatus() {
        RpmProjectBudget budget = new RpmProjectBudget();
        budget.setBudgetStatus(RpmBudgetVersionRules.STATUS_DRAFT);
        assertDoesNotThrow(() -> RpmBudgetVersionRules.ensureDraft(budget));
    }

    @Test
    void ensureDraft_shouldRejectLocked() {
        RpmProjectBudget budget = new RpmProjectBudget();
        budget.setBudgetStatus(RpmBudgetVersionRules.STATUS_LOCKED);
        var ex = assertThrows(org.dromara.common.core.exception.ServiceException.class,
            () -> RpmBudgetVersionRules.ensureDraft(budget));
        assertEquals(RpmBudgetErrorMessages.CODE_BUDGET_NOT_DRAFT, ex.getCode());
    }

    @Test
    void ensureLocked_shouldPassForLockedStatus() {
        RpmProjectBudget budget = new RpmProjectBudget();
        budget.setBudgetStatus(RpmBudgetVersionRules.STATUS_LOCKED);
        assertDoesNotThrow(() -> RpmBudgetVersionRules.ensureLocked(budget));
    }

    @Test
    void ensureSubmitted_shouldRejectDraft() {
        RpmProjectBudget budget = new RpmProjectBudget();
        budget.setBudgetStatus(RpmBudgetVersionRules.STATUS_DRAFT);
        var ex = assertThrows(org.dromara.common.core.exception.ServiceException.class,
            () -> RpmBudgetVersionRules.ensureSubmitted(budget));
        assertEquals(RpmBudgetErrorMessages.CODE_BUDGET_TRANSITION_INVALID, ex.getCode());
    }
}
