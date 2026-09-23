package org.dromara.workflow.service.support;

import org.dromara.common.core.domain.dto.UserDTO;
import org.dromara.common.core.service.DeptService;
import org.dromara.common.core.service.UserService;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.entity.FlowNode;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.dromara.workflow.domain.vo.FlowInstanceRouteVo;
import org.dromara.workflow.domain.vo.FlowRouteNodeVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class FlwInstanceRouteAssemblerTest {

    @Mock
    private UserService userService;
    @Mock
    private DeptService deptService;

    @InjectMocks
    private FlwInstanceRouteAssembler assembler;

    @Test
    void skipDeptLeader_marksSkippedAndPreviewsAdmin() {
        FlowInstanceRouteVo vo = assembler.assemble(
            1L, "biz", "rpm_project_approval", "立项审批",
            "示例项目 · 立项审批", "P-1", "waiting",
            Map.of("skipDeptLeader", "1", "undertakingDeptId", 9L),
            List.of(node(0, "start", "开始"), node(1, "submit", "申请人提交"),
                node(3, "skip_leader_gw", "网关"), node(1, "dept_leader", "承担组织负责人审批"),
                node(1, "admin_approve", "科研管理员审批"), node(2, "end", "结束")),
            List.of(his("submit", "1001")),
            List.of(running(88L, "admin_approve")),
            Map.of(88L, List.of("科技处甲", "科技处乙"))
        );

        assertTrue(vo.isSkipDeptLeader());
        assertEquals("立项审批", vo.getCategoryName());
        FlowRouteNodeVo leader = vo.getNodes().stream()
            .filter(n -> "dept_leader".equals(n.getNodeCode())).findFirst().orElseThrow();
        assertEquals(FlowRouteNodeVo.STATE_SKIPPED, leader.getState());
        assertTrue(leader.getAssigneeNames().contains("已跳过"));
        FlowRouteNodeVo admin = vo.getNodes().stream()
            .filter(n -> "admin_approve".equals(n.getNodeCode())).findFirst().orElseThrow();
        assertEquals(FlowRouteNodeVo.STATE_CURRENT, admin.getState());
        assertEquals(List.of("科技处甲", "科技处乙"), admin.getAssigneeNames());
        assertTrue(vo.getNodes().stream().noneMatch(n -> "skip_leader_gw".equals(n.getNodeCode())));
    }

    @Test
    void upcomingAdmin_previewsRoleUsersWithoutWritingTodo() {
        when(userService.selectUsersByRoleIds(anyList())).thenReturn(List.of(user(1L, "管理员A"), user(2L, "管理员B")));
        when(userService.selectNicknameByIds("1001")).thenReturn("专员张三");

        FlowInstanceRouteVo vo = assembler.assemble(
            2L, "biz", "rpm_project_approval", "立项审批",
            "主题", "P-2", "waiting",
            Map.of("skipDeptLeader", "0", "undertakingDeptId", 3L),
            List.of(node(1, "submit", "申请人提交"), node(1, "dept_leader", "承担组织负责人审批"),
                node(1, "admin_approve", "科研管理员审批")),
            List.of(his("submit", "1001")),
            List.of(running(77L, "dept_leader")),
            Map.of(77L, List.of("负责人李四"))
        );

        FlowRouteNodeVo admin = vo.getNodes().stream()
            .filter(n -> "admin_approve".equals(n.getNodeCode())).findFirst().orElseThrow();
        assertEquals(FlowRouteNodeVo.STATE_UPCOMING, admin.getState());
        assertEquals(List.of("管理员A", "管理员B"), admin.getAssigneeNames());
    }

    private static FlowNode node(int type, String code, String name) {
        FlowNode node = new FlowNode();
        node.setNodeType(type);
        node.setNodeCode(code);
        node.setNodeName(name);
        return node;
    }

    private static FlowHisTask his(String nodeCode, String approver) {
        FlowHisTask task = new FlowHisTask();
        task.setNodeCode(nodeCode);
        task.setApprover(approver);
        return task;
    }

    private static FlowTask running(Long id, String nodeCode) {
        FlowTask task = new FlowTask();
        task.setId(id);
        task.setNodeCode(nodeCode);
        return task;
    }

    private static UserDTO user(Long id, String nick) {
        UserDTO dto = new UserDTO();
        dto.setUserId(id);
        dto.setNickName(nick);
        return dto;
    }
}
