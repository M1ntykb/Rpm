package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmApplyBudgetSubjectRulesTest {

    @Test
    void otherFamily_acceptsBaseAndSuffix() {
        assertTrue(RpmApplyBudgetSubjectRules.isOtherFamilyCode("D16_OTHER"));
        assertTrue(RpmApplyBudgetSubjectRules.isOtherFamilyCode("D16_OTHER_2"));
        assertTrue(RpmApplyBudgetSubjectRules.isOtherFamilyCode("I03_OTHER_3"));
        assertFalse(RpmApplyBudgetSubjectRules.isOtherFamilyCode("D16"));
        assertFalse(RpmApplyBudgetSubjectRules.isOtherFamilyCode("D16_OTHER_01")); // 禁止前导 0
        assertEquals("D16_OTHER", RpmApplyBudgetSubjectRules.otherFamilyBase("D16_OTHER_2"));
    }

    @Test
    void recomputeParent_includesAllOtherFamilyRows() {
        List<RpmProjectBudgetItem> items = new ArrayList<>();
        items.add(item("D16", "五", "0"));
        items.add(item("D17", "软件", "10000"));
        items.add(item("D18", "专利权", "0"));
        items.add(item("D19", "非专利", "0"));
        items.add(item("D16_OTHER", "自定义A", "20000"));
        items.add(item("D16_OTHER_2", "自定义B", "5000"));
        RpmApplyBudgetSubjectRules.recomputeParentAmountsYuan(items);
        assertEquals(0, new BigDecimal("35000").compareTo(
            items.stream().filter(i -> "D16".equals(i.getSubjectCode())).findFirst().orElseThrow().getAmount()));
    }

    @Test
    void countsTowardExpense_includesOtherFamilyLeaves() {
        assertTrue(RpmApplyBudgetSubjectRules.countsTowardExpenseTotal("D16_OTHER_2"));
        assertFalse(RpmApplyBudgetSubjectRules.countsTowardExpenseTotal("D16"));
        assertFalse(RpmApplyBudgetSubjectRules.countsTowardExpenseTotal("I03_OTHER"));
    }

    private static RpmProjectBudgetItem item(String code, String name, String amountYuan) {
        RpmProjectBudgetItem row = new RpmProjectBudgetItem();
        row.setSubjectCode(code);
        row.setSubjectName(name);
        row.setAmount(new BigDecimal(amountYuan));
        return row;
    }
}
