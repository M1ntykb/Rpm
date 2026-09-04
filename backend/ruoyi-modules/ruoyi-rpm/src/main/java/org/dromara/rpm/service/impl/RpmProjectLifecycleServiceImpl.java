package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectStatusLog;
import org.dromara.rpm.domain.vo.RpmProjectLifecycleNodeVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.service.IRpmProjectLifecycleService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 项目生命周期时间轴：主线阶段 = 申报准备 → 立项审批 → 在研执行 → 结题验收 → 完结 → 归档。
 * 各阶段达成时间从状态履历（PROJECT_STATUS/project_status）与项目字段推断；
 * 中止（SUSPENDED）/终止（TERMINATED）作为当前节点的备注分支呈现。
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectLifecycleServiceImpl implements IRpmProjectLifecycleService {

    private static final String CHANGE_TYPE_PROJECT_STATUS = "PROJECT_STATUS";
    private static final String FIELD_PROJECT_STATUS = "project_status";

    private static final String NODE_REACHED = "REACHED";
    private static final String NODE_CURRENT = "CURRENT";
    private static final String NODE_PENDING = "PENDING";

    private final RpmProjectMapper projectMapper;
    private final RpmProjectStatusLogMapper statusLogMapper;
    private final IRpmProjectService projectService;

    @Override
    public List<RpmProjectLifecycleNodeVo> listLifecycleNodes(Long projectId) {
        projectService.ensureProjectAffiliated(projectId);
        RpmProject project = RpmDataPermissionIgnores.ignore(() -> projectMapper.selectById(projectId));
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        List<RpmProjectStatusLog> statusLogs = RpmDataPermissionIgnores.ignore(() -> statusLogMapper.selectList(
            Wrappers.<RpmProjectStatusLog>lambdaQuery()
                .eq(RpmProjectStatusLog::getProjectId, projectId)
                .eq(RpmProjectStatusLog::getChangeType, CHANGE_TYPE_PROJECT_STATUS)
                .eq(RpmProjectStatusLog::getFieldCode, FIELD_PROJECT_STATUS)
                .orderByAsc(RpmProjectStatusLog::getOperateTime)
                .orderByAsc(RpmProjectStatusLog::getLogId)));

        List<RpmProjectLifecycleNodeVo> nodes = new ArrayList<>();
        nodes.add(node("DRAFT", "申报准备", project.getCreateTime(), null));
        nodes.add(node("APPROVAL", "立项审批", firstReachTime(statusLogs, "IN_PROGRESS", project.getApprovePassTime()), null));
        nodes.add(node("IN_PROGRESS", "在研执行", firstReachTime(statusLogs, "IN_PROGRESS", project.getApprovePassTime()), null));
        nodes.add(node("ACCEPTANCE", "结题验收", firstReachTimeAny(statusLogs, "PENDING_ACCEPTANCE", "CLOSING"), null));
        nodes.add(node("COMPLETED", "完结", firstReachTimeAny(statusLogs, "COMPLETED", "CLOSED"), null));
        nodes.add(node("ARCHIVED", "归档", firstReachTimeAny(statusLogs, "ARCHIVED") != null
            ? firstReachTimeAny(statusLogs, "ARCHIVED") : project.getArchiveConfirmTime(), null));

        int currentIndex = currentStageIndex(project.getProjectStatus(), nodes);
        for (int i = 0; i < nodes.size(); i++) {
            RpmProjectLifecycleNodeVo n = nodes.get(i);
            if (i < currentIndex) {
                n.setNodeStatus(NODE_REACHED);
            } else if (i == currentIndex) {
                n.setNodeStatus(NODE_CURRENT);
                // 当前卡点备注：中止/终止/待验收停留原因
                n.setNote(currentStageNote(project));
            } else {
                n.setNodeStatus(NODE_PENDING);
            }
        }
        return nodes;
    }

    private static RpmProjectLifecycleNodeVo node(String key, String name, Date occurTime, String note) {
        RpmProjectLifecycleNodeVo vo = new RpmProjectLifecycleNodeVo();
        vo.setStageKey(key);
        vo.setStageName(name);
        vo.setOccurTime(occurTime);
        vo.setNote(note);
        return vo;
    }

    /** 履历中首次变更为目标状态的时间；无履历回退 fallback。 */
    private static Date firstReachTime(List<RpmProjectStatusLog> logs, String afterValue, Date fallback) {
        Date hit = firstReachTimeAny(logs, afterValue);
        return hit != null ? hit : fallback;
    }

    private static Date firstReachTimeAny(List<RpmProjectStatusLog> logs, String... afterValues) {
        for (RpmProjectStatusLog log : logs) {
            for (String after : afterValues) {
                if (after.equals(log.getAfterValue())) {
                    return log.getOperateTime();
                }
            }
        }
        return null;
    }

    /** 当前 projectStatus 映射到主线阶段下标（终态分支映射到最近主线节点）。 */
    private static int currentStageIndex(String projectStatus, List<RpmProjectLifecycleNodeVo> nodes) {
        String s = StringUtils.blankToDefault(projectStatus, "");
        return switch (s) {
            case "PREPARING" -> 0;
            case "APPROVING" -> 1;
            case "IN_PROGRESS" -> 2;
            case "PENDING_ACCEPTANCE", "CLOSING" -> 3;
            case "COMPLETED", "CLOSED" -> 4;
            case "ARCHIVED" -> 5;
            // 中止/终止视为在研阶段的分支卡点
            case "SUSPENDED", "TERMINATED" -> 2;
            default -> {
                // 未知状态：以最后一个有达成时间的节点为当前
                int idx = 0;
                for (int i = 0; i < nodes.size(); i++) {
                    if (nodes.get(i).getOccurTime() != null) {
                        idx = i;
                    }
                }
                yield idx;
            }
        };
    }

    private static String currentStageNote(RpmProject project) {
        String s = project.getProjectStatus();
        if ("SUSPENDED".equals(s)) {
            return "项目已中止（可申请恢复）";
        }
        if ("TERMINATED".equals(s)) {
            return "项目已终止";
        }
        if ("PENDING_ACCEPTANCE".equals(s)) {
            return "等待验收评审";
        }
        if ("CLOSING".equals(s)) {
            return "结题办理中";
        }
        return null;
    }
}
