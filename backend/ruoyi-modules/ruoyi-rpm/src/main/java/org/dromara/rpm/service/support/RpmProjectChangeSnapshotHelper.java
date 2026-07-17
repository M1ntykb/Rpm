package org.dromara.rpm.service.support;

import lombok.Data;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmProjectChangeBo;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.vo.RpmProjectChangeVo;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 项目字段变更快照能力（构建/解析/一致性校验/差异计算）
 */
@Component
public class RpmProjectChangeSnapshotHelper {

    private final RpmProjectMemberChangeSupport memberChangeSupport;

    public RpmProjectChangeSnapshotHelper(RpmProjectMemberChangeSupport memberChangeSupport) {
        this.memberChangeSupport = memberChangeSupport;
    }

    public Snapshot fromProject(RpmProject p) {
        Snapshot s = new Snapshot();
        s.setLeaderUserId(p.getLeaderUserId());
        s.setUndertakingDeptId(p.getUndertakingDeptId());
        s.setPlanEndDate(p.getPlanEndDate());
        s.setTotalBudgetAmount(p.getTotalBudgetAmount());
        s.setProgressPlan(p.getProgressPlan());
        s.setMemberList(memberChangeSupport.loadDeclMemberBos(p.getProjectId()));
        return s;
    }

    public Snapshot fromBoWithFallback(RpmProjectChangeBo bo, Snapshot fallback) {
        Snapshot s = new Snapshot();
        s.setLeaderUserId(bo.getTargetLeaderUserId() == null ? fallback.getLeaderUserId() : bo.getTargetLeaderUserId());
        s.setUndertakingDeptId(bo.getTargetUndertakingDeptId() == null ? fallback.getUndertakingDeptId() : bo.getTargetUndertakingDeptId());
        s.setPlanEndDate(bo.getTargetPlanEndDate() == null ? fallback.getPlanEndDate() : bo.getTargetPlanEndDate());
        s.setTotalBudgetAmount(bo.getTargetTotalBudgetAmount() == null ? fallback.getTotalBudgetAmount() : bo.getTargetTotalBudgetAmount());
        s.setProgressPlan(bo.getTargetProgressPlan() == null ? fallback.getProgressPlan() : bo.getTargetProgressPlan());
        s.setMemberList(bo.getTargetMemberList() == null ? fallback.getMemberList() : bo.getTargetMemberList());
        return s;
    }

    public Snapshot parseSnapshot(String json, String failMsg) {
        Snapshot snap = JsonUtils.parseObject(json, Snapshot.class);
        if (snap == null) {
            throw RpmApprovalErrorMessages.changeSnapshotParseFailed(failMsg);
        }
        return snap;
    }

    public void assertSnapshotConsistent(RpmProject project, Snapshot before) {
        if (!Objects.equals(project.getLeaderUserId(), before.getLeaderUserId())
            || !Objects.equals(project.getUndertakingDeptId(), before.getUndertakingDeptId())
            || !sameDate(project.getPlanEndDate(), before.getPlanEndDate())
            || !sameAmount(project.getTotalBudgetAmount(), before.getTotalBudgetAmount())
            || !StringUtils.equals(project.getProgressPlan(), before.getProgressPlan())
            || !memberChangeSupport.membersEqual(memberChangeSupport.loadDeclMemberBos(project.getProjectId()), before.getMemberList())) {
            throw RpmApprovalErrorMessages.changeSnapshotMismatch();
        }
    }

    public void applyProjectChanges(RpmProject project, Snapshot after) {
        project.setLeaderUserId(after.getLeaderUserId());
        project.setUndertakingDeptId(after.getUndertakingDeptId());
        project.setPlanEndDate(after.getPlanEndDate());
        project.setTotalBudgetAmount(after.getTotalBudgetAmount());
        project.setProgressPlan(after.getProgressPlan());
    }

    public void applyMemberChanges(Long projectId, Snapshot after) {
        memberChangeSupport.replaceDeclMembers(projectId, after.getMemberList());
    }

    public boolean memberListUnchanged(Snapshot before, Snapshot after) {
        return memberChangeSupport.membersEqual(before.getMemberList(), after.getMemberList());
    }

    public int memberCount(Snapshot snapshot) {
        return memberChangeSupport.memberCount(snapshot.getMemberList());
    }

    public List<String> collectChangedLabels(Snapshot before, Snapshot after) {
        List<String> labels = new ArrayList<>(6);
        if (!Objects.equals(before.getLeaderUserId(), after.getLeaderUserId())) {
            labels.add("负责人");
        }
        if (!Objects.equals(before.getUndertakingDeptId(), after.getUndertakingDeptId())) {
            labels.add("承担部门");
        }
        if (!sameDate(before.getPlanEndDate(), after.getPlanEndDate())) {
            labels.add("计划截止日期");
        }
        if (!sameAmount(before.getTotalBudgetAmount(), after.getTotalBudgetAmount())) {
            labels.add("预算总额");
        }
        if (!StringUtils.equals(before.getProgressPlan(), after.getProgressPlan())) {
            labels.add("任务安排");
        }
        if (!memberChangeSupport.membersEqual(before.getMemberList(), after.getMemberList())) {
            labels.add("项目组成员");
        }
        return labels;
    }

    public String str(Object obj) {
        return obj == null ? "" : obj.toString();
    }

    public List<RpmProjectChangeVo.ChangeDiffItemVo> collectChangedItems(Snapshot before, Snapshot after) {
        List<RpmProjectChangeVo.ChangeDiffItemVo> items = new ArrayList<>(5);
        addIfChanged(items, "leaderUserId", str(before.getLeaderUserId()), str(after.getLeaderUserId()));
        addIfChanged(items, "undertakingDeptId", str(before.getUndertakingDeptId()), str(after.getUndertakingDeptId()));
        addIfChanged(items, "planEndDate", str(before.getPlanEndDate()), str(after.getPlanEndDate()));
        addIfChanged(items, "totalBudgetAmount", str(before.getTotalBudgetAmount()), str(after.getTotalBudgetAmount()));
        addIfChanged(items, "progressPlan", str(before.getProgressPlan()), str(after.getProgressPlan()));
        addIfChanged(items, "memberList",
            String.valueOf(memberChangeSupport.memberCount(before.getMemberList())),
            String.valueOf(memberChangeSupport.memberCount(after.getMemberList())));
        return items;
    }

    private static void addIfChanged(List<RpmProjectChangeVo.ChangeDiffItemVo> items, String fieldKey, String beforeValue, String afterValue) {
        if (Objects.equals(beforeValue, afterValue)) {
            return;
        }
        RpmProjectChangeVo.ChangeDiffItemVo item = new RpmProjectChangeVo.ChangeDiffItemVo();
        item.setFieldKey(fieldKey);
        item.setBeforeValue(beforeValue);
        item.setAfterValue(afterValue);
        items.add(item);
    }

    private static boolean sameAmount(BigDecimal a, BigDecimal b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.compareTo(b) == 0;
    }

    private static boolean sameDate(Date a, Date b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.getTime() == b.getTime();
    }

    @Data
    public static class Snapshot {
        private Long leaderUserId;
        private Long undertakingDeptId;
        private Date planEndDate;
        private BigDecimal totalBudgetAmount;
        private String progressPlan;
        private List<RpmProjectMemberBo> memberList;
    }
}

