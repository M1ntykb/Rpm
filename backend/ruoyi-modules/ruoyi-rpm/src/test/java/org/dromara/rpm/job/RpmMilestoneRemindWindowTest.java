package org.dromara.rpm.job;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 里程碑临期窗口规则：仅 D-7/D-3/D-1。
 */
@Tag("dev")
class RpmMilestoneRemindWindowTest {

    private static final List<Integer> DAYS_BEFORE = List.of(7, 3, 1);

    private static boolean shouldRemind(LocalDate today, LocalDate planDate) {
        long days = ChronoUnit.DAYS.between(today, planDate);
        return DAYS_BEFORE.contains((int) days);
    }

    @Test
    void window_shouldMatchExactly7_3_1() {
        LocalDate today = LocalDate.of(2026, 7, 21);
        assertTrue(shouldRemind(today, today.plusDays(7)));
        assertTrue(shouldRemind(today, today.plusDays(3)));
        assertTrue(shouldRemind(today, today.plusDays(1)));
        assertFalse(shouldRemind(today, today.plusDays(2)));
        assertFalse(shouldRemind(today, today.plusDays(0)));
        assertFalse(shouldRemind(today, today.minusDays(1)));
    }
}
