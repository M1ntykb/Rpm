package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.vo.RpmProjectChangeVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmProjectChangeSnapshotHelperTest {

    private static RpmProjectChangeSnapshotHelper newHelper() {
        return new RpmProjectChangeSnapshotHelper(new RpmProjectMemberChangeSupport(null, null) {
            @Override
            public List<org.dromara.rpm.domain.bo.RpmProjectMemberBo> loadDeclMemberBos(Long projectId) {
                return List.of();
            }

            @Override
            public boolean membersEqual(List<org.dromara.rpm.domain.bo.RpmProjectMemberBo> a,
                                        List<org.dromara.rpm.domain.bo.RpmProjectMemberBo> b) {
                return java.util.Objects.equals(a, b);
            }

            @Override
            public int memberCount(List<org.dromara.rpm.domain.bo.RpmProjectMemberBo> members) {
                return members == null ? 0 : members.size();
            }
        });
    }

    @Test
    void collectChangedItems_shouldEmitStringifiedDiffs() {
        RpmProjectChangeSnapshotHelper helper = newHelper();

        RpmProjectChangeSnapshotHelper.Snapshot before = new RpmProjectChangeSnapshotHelper.Snapshot();
        before.setLeaderUserId(1L);
        before.setUndertakingDeptId(10L);
        Date beforePlanEndDate = new Date(1_000L);
        before.setPlanEndDate(beforePlanEndDate);
        before.setTotalBudgetAmount(new BigDecimal("1.00"));
        before.setProgressPlan("A");

        RpmProjectChangeSnapshotHelper.Snapshot after = new RpmProjectChangeSnapshotHelper.Snapshot();
        after.setLeaderUserId(2L);
        after.setUndertakingDeptId(20L);
        Date afterPlanEndDate = new Date(2_000L);
        after.setPlanEndDate(afterPlanEndDate);
        after.setTotalBudgetAmount(new BigDecimal("2.00"));
        after.setProgressPlan("B");

        List<RpmProjectChangeVo.ChangeDiffItemVo> items = helper.collectChangedItems(before, after);

        assertEquals(5, items.size());
        assertAll(
            () -> assertDiff(items.get(0), "leaderUserId", "1", "2"),
            () -> assertDiff(items.get(1), "undertakingDeptId", "10", "20"),
            () -> assertDiff(items.get(2), "planEndDate", helper.str(beforePlanEndDate), helper.str(afterPlanEndDate)),
            () -> assertDiff(items.get(3), "totalBudgetAmount", "1.00", "2.00"),
            () -> assertDiff(items.get(4), "progressPlan", "A", "B")
        );
    }

    @Test
    void collectChangedItems_shouldOmitUnchangedFields() {
        RpmProjectChangeSnapshotHelper helper = newHelper();

        RpmProjectChangeSnapshotHelper.Snapshot before = new RpmProjectChangeSnapshotHelper.Snapshot();
        before.setLeaderUserId(1L);
        before.setUndertakingDeptId(10L);
        before.setPlanEndDate(new Date(1_000L));
        before.setTotalBudgetAmount(new BigDecimal("1.00"));
        before.setProgressPlan("A");

        RpmProjectChangeSnapshotHelper.Snapshot after = new RpmProjectChangeSnapshotHelper.Snapshot();
        after.setLeaderUserId(1L);
        after.setUndertakingDeptId(10L);
        after.setPlanEndDate(new Date(1_000L));
        after.setTotalBudgetAmount(new BigDecimal("1.00"));
        after.setProgressPlan("A");

        assertTrue(helper.collectChangedItems(before, after).isEmpty());
    }

    private static void assertDiff(RpmProjectChangeVo.ChangeDiffItemVo item, String fieldKey, String beforeValue, String afterValue) {
        assertEquals(fieldKey, item.getFieldKey());
        assertEquals(beforeValue, item.getBeforeValue());
        assertEquals(afterValue, item.getAfterValue());
    }
}
