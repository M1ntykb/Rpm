package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StreamUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.warm.flow.core.FlowEngine;
import org.dromara.warm.flow.core.entity.User;
import org.dromara.warm.flow.core.enums.NodeType;
import org.dromara.warm.flow.orm.entity.FlowDefinition;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.entity.FlowTask;
import org.dromara.warm.flow.orm.mapper.FlowDefinitionMapper;
import org.dromara.warm.flow.orm.mapper.FlowHisTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowTaskMapper;
import org.dromara.workflow.common.ConditionalOnEnable;
import org.springframework.stereotype.Component;

import cn.hutool.core.collection.CollUtil;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 从 Warm-Flow 主库拉取流程节点，转换为项目过程记录时间线项。
 */
@Component
@ConditionalOnEnable
@DS("master")
@RequiredArgsConstructor
@Slf4j
public class RpmProcessTraceWorkflowSupport {

    public static final String TRACE_TYPE_WORKFLOW_TASK = "WORKFLOW_TASK";

    private final FlowHisTaskMapper flowHisTaskMapper;
    private final FlowTaskMapper flowTaskMapper;
    private final FlowDefinitionMapper flowDefinitionMapper;

    /**
     * @param instanceIdToProjectId 流程实例 ID → 所属项目 ID（去重后批量查询）
     */
    public List<RpmProjectProcessTraceVo> listWorkflowTraces(Map<Long, Long> instanceIdToProjectId) {
        if (instanceIdToProjectId == null || instanceIdToProjectId.isEmpty()) {
            return List.of();
        }
        Collection<Long> instanceIds = instanceIdToProjectId.keySet();

        List<FlowHisTask> hisTasks = flowHisTaskMapper.selectList(
            Wrappers.<FlowHisTask>lambdaQuery()
                .in(FlowHisTask::getInstanceId, instanceIds)
                .eq(FlowHisTask::getNodeType, NodeType.BETWEEN.getKey())
                .orderByDesc(FlowHisTask::getUpdateTime));

        List<FlowTask> runningTasks = flowTaskMapper.selectList(
            Wrappers.<FlowTask>lambdaQuery()
                .in(FlowTask::getInstanceId, instanceIds)
                .eq(FlowTask::getNodeType, NodeType.BETWEEN.getKey()));

        Map<Long, String> flowNameByDefId = loadFlowNames(hisTasks, runningTasks);
        Map<Long, List<User>> taskAssigneeMap = loadTaskAssignees(runningTasks);

        List<RpmProjectProcessTraceVo> rows = new ArrayList<>(hisTasks.size() + runningTasks.size());
        for (FlowHisTask task : hisTasks) {
            rows.add(toHisTaskTrace(task, instanceIdToProjectId, flowNameByDefId));
        }
        for (FlowTask task : runningTasks) {
            rows.add(toRunningTaskTrace(task, instanceIdToProjectId, flowNameByDefId, taskAssigneeMap));
        }
        return rows;
    }

    private Map<Long, List<User>> loadTaskAssignees(List<FlowTask> runningTasks) {
        if (runningTasks == null || runningTasks.isEmpty()) {
            return Map.of();
        }
        try {
            List<User> associatedUsers = FlowEngine.userService()
                .getByAssociateds(StreamUtils.toList(runningTasks, FlowTask::getId));
            if (CollUtil.isEmpty(associatedUsers)) {
                return Map.of();
            }
            return StreamUtils.groupByKey(associatedUsers, User::getAssociated);
        } catch (Exception ex) {
            log.warn("Warm-Flow userService unavailable, skip pending assignee enrichment: {}", ex.getMessage());
            return Map.of();
        }
    }

    private Map<Long, String> loadFlowNames(List<FlowHisTask> hisTasks, List<FlowTask> runningTasks) {
        Set<Long> defIds = new HashSet<>();
        for (FlowHisTask task : hisTasks) {
            if (task.getDefinitionId() != null) {
                defIds.add(task.getDefinitionId());
            }
        }
        for (FlowTask task : runningTasks) {
            if (task.getDefinitionId() != null) {
                defIds.add(task.getDefinitionId());
            }
        }
        if (defIds.isEmpty()) {
            return Map.of();
        }
        List<FlowDefinition> defs = flowDefinitionMapper.selectByIds(defIds);
        Map<Long, String> map = new HashMap<>(defs.size() * 2);
        for (FlowDefinition def : defs) {
            if (def.getId() != null) {
                map.put(def.getId(), def.getFlowName());
            }
        }
        return map;
    }

    private static RpmProjectProcessTraceVo toHisTaskTrace(
        FlowHisTask task, Map<Long, Long> instanceIdToProjectId, Map<Long, String> flowNameByDefId) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_WORKFLOW_TASK);
        vo.setRefId(task.getId());
        vo.setOccurTime(task.getUpdateTime() != null ? task.getUpdateTime() : task.getCreateTime());
        vo.setTitle(buildTitle(flowNameByDefId.get(task.getDefinitionId()), task.getNodeName(), false));
        vo.setSummary(buildSummary(task.getSkipType(), task.getMessage(), task.getFlowStatus()));
        vo.setOperatorUserId(parseOperatorUserId(task.getApprover()));
        vo.setFlowInstanceId(task.getInstanceId());
        vo.setWorkflowWaiting(false);
        Long projectId = instanceIdToProjectId.get(task.getInstanceId());
        vo.setProjectId(projectId);
        return vo;
    }

    private static RpmProjectProcessTraceVo toRunningTaskTrace(
        FlowTask task, Map<Long, Long> instanceIdToProjectId, Map<Long, String> flowNameByDefId,
        Map<Long, List<User>> taskAssigneeMap) {
        RpmProjectProcessTraceVo vo = new RpmProjectProcessTraceVo();
        vo.setTraceType(TRACE_TYPE_WORKFLOW_TASK);
        vo.setRefId(task.getId());
        vo.setOccurTime(task.getCreateTime());
        vo.setTitle(buildTitle(flowNameByDefId.get(task.getDefinitionId()), task.getNodeName(), true));
        vo.setFlowInstanceId(task.getInstanceId());
        vo.setWorkflowWaiting(true);
        List<User> assignees = taskAssigneeMap.get(task.getId());
        if (CollUtil.isNotEmpty(assignees)) {
            String approverIds = StreamUtils.join(assignees, User::getProcessedBy);
            vo.setOperatorUserId(parseOperatorUserId(approverIds));
            vo.setSummary(buildWaitingSummary(assignees.size()));
        } else {
            vo.setSummary("状态：待办");
        }
        Long projectId = instanceIdToProjectId.get(task.getInstanceId());
        vo.setProjectId(projectId);
        return vo;
    }

    static String buildWaitingSummary(int assigneeCount) {
        if (assigneeCount > 1) {
            return "状态：待办；待办人数：" + assigneeCount;
        }
        return "状态：待办";
    }

    private static String buildTitle(String flowName, String nodeName, boolean waiting) {
        String base = StringUtils.isNotBlank(flowName)
            ? flowName + " · " + StringUtils.blankToDefault(nodeName, "节点")
            : StringUtils.blankToDefault(nodeName, "流程节点");
        return waiting ? base + "（待办）" : base;
    }

    private static String buildSummary(String skipType, String message, String flowStatus) {
        StringBuilder sb = new StringBuilder();
        sb.append("动作：").append(skipTypeLabel(skipType));
        if (StringUtils.isNotBlank(flowStatus)) {
            sb.append("；流程状态：").append(flowStatus);
        }
        if (StringUtils.isNotBlank(message)) {
            sb.append("；意见：").append(message);
        }
        return sb.toString();
    }

    private static String skipTypeLabel(String skipType) {
        if ("PASS".equals(skipType)) {
            return "通过";
        }
        if ("REJECT".equals(skipType)) {
            return "退回";
        }
        if ("NONE".equals(skipType)) {
            return "无动作";
        }
        return StringUtils.blankToDefault(skipType, "-");
    }

    static Long parseOperatorUserId(String approver) {
        if (StringUtils.isBlank(approver)) {
            return null;
        }
        String first = approver.split(",")[0].trim();
        try {
            return Long.parseLong(first);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
