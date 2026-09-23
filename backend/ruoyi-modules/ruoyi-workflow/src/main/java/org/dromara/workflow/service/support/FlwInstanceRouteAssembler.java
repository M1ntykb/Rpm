package org.dromara.workflow.service.support;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.UserDTO;
import org.dromara.common.core.service.DeptService;
import org.dromara.common.core.service.UserService;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.warm.flow.core.enums.NodeType;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.entity.FlowNode;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.dromara.workflow.common.RpmFlowCatalog;
import org.dromara.workflow.domain.vo.FlowInstanceRouteVo;
import org.dromara.workflow.domain.vo.FlowRouteNodeVo;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 把定义节点 + 历史/当前办理人拼成业务路由条。未到期节点只预览姓名，不写待办。
 */
@Component
@RequiredArgsConstructor
public class FlwInstanceRouteAssembler {

    public static final String NODE_SUBMIT = "submit";
    public static final String NODE_DEPT_LEADER = "dept_leader";
    public static final String NODE_ADMIN = "admin_approve";

    private final UserService userService;
    private final DeptService deptService;

    public FlowInstanceRouteVo assemble(Long instanceId, String businessId, String flowCode, String flowName,
                                        String businessTitle, String businessCode, String flowStatus,
                                        Map<String, Object> variables, List<FlowNode> definitionNodes,
                                        List<FlowHisTask> hisTasks, List<FlowTask> runningTasks,
                                        Map<Long, List<String>> runningAssigneeNames) {
        boolean skipLeader = isSkipDeptLeader(variables);
        FlowInstanceRouteVo vo = new FlowInstanceRouteVo();
        vo.setInstanceId(instanceId);
        vo.setBusinessId(businessId);
        vo.setFlowCode(flowCode);
        vo.setFlowName(flowName);
        vo.setCategoryName(RpmFlowCatalog.isRpm(flowCode) ? RpmFlowCatalog.label(flowCode) : flowName);
        vo.setBusinessTitle(businessTitle);
        vo.setBusinessCode(businessCode);
        vo.setFlowStatus(flowStatus);
        vo.setSkipDeptLeader(skipLeader);

        Map<String, FlowHisTask> lastHisByNode = lastHisByNode(hisTasks);
        Map<String, FlowTask> runningByNode = runningByNode(runningTasks);

        List<FlowNode> displayNodes = displayNodes(definitionNodes);
        List<FlowRouteNodeVo> rows = new ArrayList<>();
        for (FlowNode node : displayNodes) {
            rows.add(toRow(node, skipLeader, variables, lastHisByNode, runningByNode, runningAssigneeNames, flowStatus));
        }
        vo.setNodes(rows);
        return vo;
    }

    static boolean isSkipDeptLeader(Map<String, Object> variables) {
        if (variables == null) {
            return false;
        }
        Object raw = variables.get("skipDeptLeader");
        return "1".equals(Convert.toStr(raw)) || Boolean.TRUE.equals(raw);
    }

    private List<FlowNode> displayNodes(List<FlowNode> definitionNodes) {
        if (CollUtil.isEmpty(definitionNodes)) {
            return List.of();
        }
        List<FlowNode> rows = new ArrayList<>();
        for (FlowNode node : definitionNodes) {
            if (node == null || node.getNodeType() == null) {
                continue;
            }
            // 3 互斥网关 / 4 并行网关：路由条只展示人工节点
            Integer type = node.getNodeType();
            if (type != null && (type == 3 || type == 4)) {
                continue;
            }
            rows.add(node);
        }
        return rows;
    }

    private FlowRouteNodeVo toRow(FlowNode node, boolean skipLeader, Map<String, Object> variables,
                                  Map<String, FlowHisTask> lastHisByNode, Map<String, FlowTask> runningByNode,
                                  Map<Long, List<String>> runningAssigneeNames, String flowStatus) {
        FlowRouteNodeVo row = new FlowRouteNodeVo();
        row.setNodeCode(node.getNodeCode());
        row.setNodeName(StringUtils.blankToDefault(node.getNodeName(), node.getNodeCode()));

        if (NodeType.START.getKey().equals(node.getNodeType())) {
            row.setState(FlowRouteNodeVo.STATE_START);
            return row;
        }
        if (NodeType.END.getKey().equals(node.getNodeType())) {
            row.setState(isFinished(flowStatus) ? FlowRouteNodeVo.STATE_DONE : FlowRouteNodeVo.STATE_END);
            return row;
        }

        if (NODE_DEPT_LEADER.equals(node.getNodeCode()) && skipLeader) {
            row.setState(FlowRouteNodeVo.STATE_SKIPPED);
            row.getAssigneeNames().add("已跳过");
            return row;
        }

        FlowHisTask his = lastHisByNode.get(node.getNodeCode());
        FlowTask running = runningByNode.get(node.getNodeCode());
        if (running != null) {
            row.setState(FlowRouteNodeVo.STATE_CURRENT);
            List<String> names = running.getId() == null ? List.of() : runningAssigneeNames.getOrDefault(running.getId(), List.of());
            row.setAssigneeNames(new ArrayList<>(names));
            return row;
        }
        if (his != null) {
            row.setState(FlowRouteNodeVo.STATE_DONE);
            row.setMessage(his.getMessage());
            row.setFinishTime(his.getUpdateTime());
            row.setAssigneeNames(splitNames(userService.selectNicknameByIds(his.getApprover())));
            return row;
        }
        row.setState(FlowRouteNodeVo.STATE_UPCOMING);
        row.setAssigneeNames(previewAssignees(node, variables));
        return row;
    }

    private List<String> previewAssignees(FlowNode node, Map<String, Object> variables) {
        String code = node.getNodeCode();
        if (NODE_ADMIN.equals(code)) {
            List<UserDTO> users = userService.selectUsersByRoleIds(List.of(RpmFlowCatalog.ADMIN_ROLE_ID));
            List<String> names = new ArrayList<>();
            if (CollUtil.isNotEmpty(users)) {
                for (UserDTO user : users) {
                    String name = StringUtils.blankToDefault(user.getNickName(), user.getUserName());
                    if (StringUtils.isNotBlank(name)) {
                        names.add(name);
                    }
                }
            }
            return names;
        }
        if (NODE_DEPT_LEADER.equals(code)) {
            Long deptId = variables == null ? null : Convert.toLong(variables.get("undertakingDeptId"));
            if (deptId == null) {
                return List.of();
            }
            try {
                Long leaderId = deptService.selectDeptLeaderById(deptId);
                if (ObjectUtil.isNull(leaderId)) {
                    return List.of();
                }
                String name = userService.selectNicknameById(leaderId);
                return StringUtils.isBlank(name) ? List.of() : List.of(name);
            } catch (Exception ex) {
                return List.of();
            }
        }
        return List.of();
    }

    private static Map<String, FlowHisTask> lastHisByNode(List<FlowHisTask> hisTasks) {
        Map<String, FlowHisTask> map = new LinkedHashMap<>();
        if (CollUtil.isEmpty(hisTasks)) {
            return map;
        }
        for (FlowHisTask task : hisTasks) {
            if (task == null || StringUtils.isBlank(task.getNodeCode())) {
                continue;
            }
            map.putIfAbsent(task.getNodeCode(), task);
        }
        return map;
    }

    private static Map<String, FlowTask> runningByNode(List<FlowTask> runningTasks) {
        Map<String, FlowTask> map = new LinkedHashMap<>();
        if (CollUtil.isEmpty(runningTasks)) {
            return map;
        }
        for (FlowTask task : runningTasks) {
            if (task == null || StringUtils.isBlank(task.getNodeCode())) {
                continue;
            }
            map.putIfAbsent(task.getNodeCode(), task);
        }
        return map;
    }

    private static List<String> splitNames(String joined) {
        if (StringUtils.isBlank(joined)) {
            return new ArrayList<>();
        }
        List<String> names = new ArrayList<>();
        for (String part : joined.split("[,，]")) {
            if (StringUtils.isNotBlank(part)) {
                names.add(part.trim());
            }
        }
        return names;
    }

    private static boolean isFinished(String flowStatus) {
        return "finish".equals(flowStatus) || "invalid".equals(flowStatus) || "termination".equals(flowStatus);
    }
}
