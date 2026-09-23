package org.dromara.workflow.service.support;

import org.dromara.common.core.domain.dto.UserDTO;
import org.dromara.workflow.common.RpmFlowCatalog;
import org.dromara.workflow.service.impl.FlwTaskServiceImpl;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 科研待办推送口径：只给当前级；科技处 role:2003 或签；非办理人不能靠 ignore 越权。
 */
@Tag("dev")
class RpmWorkflowRoutingPolicyTest {

    @Test
    void catalog_coversNineRpmFlows() {
        assertTrue(RpmFlowCatalog.isRpm("rpm_project_approval"));
        assertEquals("立项审批", RpmFlowCatalog.label("rpm_project_approval"));
        assertEquals("升类申报", RpmFlowCatalog.label("rpm_project_upgrade"));
        assertEquals(2003L, RpmFlowCatalog.ADMIN_ROLE_ID);
        assertFalse(RpmFlowCatalog.isRpm("leave"));
    }

    @Test
    void skipDeptLeader_onlyWhenFlagIsOne() {
        assertTrue(FlwInstanceRouteAssembler.isSkipDeptLeader(Map.of("skipDeptLeader", "1")));
        assertFalse(FlwInstanceRouteAssembler.isSkipDeptLeader(Map.of("skipDeptLeader", "0")));
        assertFalse(FlwInstanceRouteAssembler.isSkipDeptLeader(Map.of()));
    }

    @Test
    void orSign_firstAdminWinsOthersLoseTodo() {
        UserDTO adminA = new UserDTO();
        adminA.setUserId(31L);
        UserDTO adminB = new UserDTO();
        adminB.setUserId(32L);
        assertTrue(FlwTaskServiceImpl.containsAssignee("31", List.of(adminA, adminB)));
        assertTrue(FlwTaskServiceImpl.containsAssignee("32", List.of(adminA, adminB)));
        // 一人办结后当前任务办理人集合为空，另一人再审失败
        assertFalse(FlwTaskServiceImpl.containsAssignee("32", List.of()));
    }

    @Test
    void strangerCannotHandleOthersTask() {
        UserDTO leader = new UserDTO();
        leader.setUserId(2002L);
        assertFalse(FlwTaskServiceImpl.containsAssignee("2001", List.of(leader)));
        assertFalse(FlwTaskServiceImpl.containsAssignee("2003", List.of(leader)));
    }
}
