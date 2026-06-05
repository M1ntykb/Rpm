package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.constant.RpmProjectChangeKind;
import org.dromara.rpm.domain.constant.RpmProjectChangeStatus;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

/**
 * 字段变更申请审批决策引擎（审批通过/驳回后的统一处理）
 */
@Service
@DS("slave")
@RequiredArgsConstructor
public class RpmProjectChangeDecisionService {

    private static final String CHANGE_TYPE = "PROJECT_CHANGE";
    private static final String COLLECTION_TYPE = "COLLECTION_SUBMIT";

    private final RpmProjectMapper projectMapper;
    private final RpmProjectChangeMapper changeMapper;
    private final IRpmProjectService projectService;
    private final RpmProjectStatusLogService projectStatusLogService;
    private final RpmProjectChangeSnapshotHelper snapshotHelper;

    @Transactional(rollbackFor = Exception.class)
    public Boolean finishRequest(RpmProjectChange req, boolean approved, String remark, Long operatorId) {
        if (RpmProjectChangeKind.isCollectionSubmit(req.getChangeKind())) {
            return finishCollectionRequest(req, approved, remark, operatorId);
        }
        projectService.ensureEligibleForStatusRequest(req.getProjectId());
        RpmProject project = projectMapper.selectByIdForUpdate(req.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProjectChangeSnapshotHelper.Snapshot before = snapshotHelper.parseSnapshot(req.getBeforeSnapshot(), "变更前快照解析失败");
        RpmProjectChangeSnapshotHelper.Snapshot after = snapshotHelper.parseSnapshot(req.getAfterSnapshot(), "变更后快照解析失败");
        snapshotHelper.assertSnapshotConsistent(project, before);

        Date now = new Date();
        if (approved) {
            snapshotHelper.applyProjectChanges(project, after);
            projectMapper.updateById(project);
            snapshotHelper.applyMemberChanges(req.getProjectId(), after);
            projectService.refreshChildDataScopeForProject(req.getProjectId());
            writeFieldLogs(project, before, after, remark, operatorId);
            req.setChangeStatus(RpmProjectChangeStatus.APPROVED);
        } else {
            req.setChangeStatus(RpmProjectChangeStatus.REJECTED);
        }
        req.setFinishTime(now);
        req.setRemark(RpmApprovalCommonSupport.clipRemark(remark));
        return changeMapper.updateById(req) > 0;
    }

    private Boolean finishCollectionRequest(RpmProjectChange req, boolean approved, String remark, Long operatorId) {
        projectService.ensureInProgressOrCompleted(req.getProjectId());
        RpmProject project = projectMapper.selectById(req.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        Date now = new Date();
        if (approved) {
            req.setChangeStatus(RpmProjectChangeStatus.APPROVED);
            projectStatusLogService.save(project, COLLECTION_TYPE, "collection_submit",
                req.getChangeTitle(), "APPROVED",
                "归集报批通过：" + StringUtils.blankToDefault(remark, ""), operatorId, now);
        } else {
            req.setChangeStatus(RpmProjectChangeStatus.REJECTED);
        }
        req.setFinishTime(now);
        req.setRemark(RpmApprovalCommonSupport.clipRemark(remark));
        return changeMapper.updateById(req) > 0;
    }

    private void writeFieldLogs(RpmProject project, RpmProjectChangeSnapshotHelper.Snapshot before,
                                RpmProjectChangeSnapshotHelper.Snapshot after, String approveRemark, Long operatorId) {
        String reason = "字段变更申请通过：" + StringUtils.blankToDefault(approveRemark, "");
        Date now = new Date();
        projectStatusLogService.saveIfChanged(project, CHANGE_TYPE, "leader_user_id",
            snapshotHelper.str(before.getLeaderUserId()), snapshotHelper.str(after.getLeaderUserId()), reason, operatorId, now);
        projectStatusLogService.saveIfChanged(project, CHANGE_TYPE, "undertaking_dept_id",
            snapshotHelper.str(before.getUndertakingDeptId()), snapshotHelper.str(after.getUndertakingDeptId()), reason, operatorId, now);
        projectStatusLogService.saveIfChanged(project, CHANGE_TYPE, "plan_end_date",
            snapshotHelper.str(before.getPlanEndDate()), snapshotHelper.str(after.getPlanEndDate()), reason, operatorId, now);
        projectStatusLogService.saveIfChanged(project, CHANGE_TYPE, "total_budget_amount",
            snapshotHelper.str(before.getTotalBudgetAmount()), snapshotHelper.str(after.getTotalBudgetAmount()), reason, operatorId, now);
        projectStatusLogService.saveIfChanged(project, CHANGE_TYPE, "progress_plan",
            StringUtils.blankToDefault(before.getProgressPlan(), ""),
            StringUtils.blankToDefault(after.getProgressPlan(), ""), reason, operatorId, now);
        if (!snapshotHelper.memberListUnchanged(before, after)) {
            projectStatusLogService.save(project, CHANGE_TYPE, "member_list",
                String.valueOf(snapshotHelper.memberCount(before)),
                String.valueOf(snapshotHelper.memberCount(after)),
                reason + "（项目组成员已更新）", operatorId, now);
        }
    }

}

