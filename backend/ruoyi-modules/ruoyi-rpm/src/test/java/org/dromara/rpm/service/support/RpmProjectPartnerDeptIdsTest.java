package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@Tag("dev")
class RpmProjectPartnerDeptIdsTest {

    @Test
    void join_excludesHomeDepts() {
        RpmProjectMemberBo home = new RpmProjectMemberBo();
        home.setDeptId(10L);
        RpmProjectMemberBo partner = new RpmProjectMemberBo();
        partner.setDeptId(20L);
        assertEquals("20", RpmProjectPartnerDeptIds.join(10L, 11L, List.of(home, partner)));
    }

    @Test
    void join_emptyPartners_returnsNull() {
        RpmProjectMemberBo home = new RpmProjectMemberBo();
        home.setDeptId(10L);
        assertNull(RpmProjectPartnerDeptIds.join(10L, 10L, List.of(home)));
        assertNull(RpmProjectPartnerDeptIds.join(10L, 11L, List.of()));
    }
}
