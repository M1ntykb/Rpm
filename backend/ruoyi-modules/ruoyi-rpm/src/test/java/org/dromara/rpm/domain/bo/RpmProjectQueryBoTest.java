package org.dromara.rpm.domain.bo;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class RpmProjectQueryBoTest {

    @Test
    void from_shouldCopyHistoricalQueryParameterNames() {
        RpmProjectBo bo = new RpmProjectBo();
        bo.setProjectNo("HKYGS2026-C1");
        bo.setProjectName("样例");
        bo.setApplyStatusEq("2");
        bo.setProjectStatusIn("CLOSED,ARCHIVED");
        bo.setExcludeHistoricalDraft(true);

        RpmProjectQueryBo q = RpmProjectQueryBo.from(bo);

        assertEquals("HKYGS2026-C1", q.getProjectNo());
        assertEquals("样例", q.getProjectName());
        assertEquals("2", q.getApplyStatusEq());
        assertEquals("CLOSED,ARCHIVED", q.getProjectStatusIn());
        assertTrue(q.getExcludeHistoricalDraft());
    }

    @Test
    void from_null_shouldReturnEmptyQuery() {
        RpmProjectQueryBo q = RpmProjectQueryBo.from(null);
        assertNull(q.getProjectNo());
        assertNull(q.getExcludeHistoricalDraft());
    }
}
