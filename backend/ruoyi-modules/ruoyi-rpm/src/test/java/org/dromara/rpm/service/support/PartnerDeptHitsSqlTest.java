package org.dromara.rpm.service.support;

import org.dromara.common.mybatis.helper.PartnerDeptHitsSql;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
class PartnerDeptHitsSqlTest {

    @Test
    void invalidColumn_returnsNeverMatch() {
        assertEquals("1 = 0", PartnerDeptHitsSql.build("-1", List.of(1L)));
        assertEquals("1 = 0", PartnerDeptHitsSql.build("partner_dept_ids;drop", List.of(1L)));
        assertEquals("1 = 0", PartnerDeptHitsSql.build("partner_dept_ids", List.of()));
    }

    @Test
    void validColumn_emitsFindInSet() {
        String sql = PartnerDeptHitsSql.build("partner_dept_ids", List.of(103L, 104L));
        assertTrue(sql.contains("find_in_set('103' , partner_dept_ids) <> 0"));
        assertTrue(sql.contains("find_in_set('104' , partner_dept_ids) <> 0"));
        assertTrue(sql.startsWith("("));
        assertTrue(sql.endsWith(")"));
    }
}
