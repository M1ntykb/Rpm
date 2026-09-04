package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.domain.dto.StartProcessReturnDTO;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.constant.RpmProjectChangeKind;
import org.dromara.rpm.domain.constant.RpmProjectChangeStatus;
import org.dromara.rpm.handler.RpmCollectionSubmitWorkflowHandler;
import org.dromara.rpm.handler.RpmProjectChangeWorkflowHandler;
import org.dromara.rpm.domain.bo.RpmProjectChangeApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectChangeBo;
import org.dromara.rpm.domain.bo.RpmProjectCollectionSubmitBo;
import org.dromara.rpm.domain.vo.RpmProjectChangeVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectChangeService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmApprovalRoleSupport;
import org.dromara.rpm.service.support.RpmCollectionSubmitSnapshotHelper;
import org.dromara.rpm.service.support.RpmProjectChangeDecisionService;
import org.dromara.rpm.service.support.RpmProjectChangeSnapshotHelper;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmProjectChangeWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 项目字段变更申请（预算/负责人/期限/任务）
 */
@RequiredArgsConstructor
@Slf4j
@Service
@DS("slave")
public class RpmProjectChangeServiceImpl implements IRpmProjectChangeService {

    private static final String ROLE_RPM_ADMIN = "rpm_admin";

    private final RpmProjectChangeMapper changeMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectChangeSnapshotHelper snapshotHelper;
    private final RpmProjectChangeDecisionService changeDecisionService;
    private final RpmProjectChangeWorkflowSupport workflowSupport;
    private final RpmCollectionSubmitSnapshotHelper collectionSnapshotHelper;
    private final IRpmProjectService projectService;
    private final RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;

    @Override
    public TableDataInfo<RpmProjectChangeVo> queryPageList(RpmProjectChangeBo bo, PageQuery pageQuery) {
        if (bo.getProjectId() != null) {
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        }
        LambdaQueryWrapper<RpmProjectChange> lqw = Wrappers.lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmProjectChange::getProjectId, bo.getProjectId());
        }
        if (org.dromara.common.core.utils.StringUtils.isNotBlank(bo.getChangeKind())) {
            lqw.eq(RpmProjectChange::getChangeKind, bo.getChangeKind());
        }
        lqw.orderByDesc(RpmProjectChange::getApplyTime).orderByDesc(RpmProjectChange::getChangeId);
        Page<RpmProjectChangeVo> page = changeMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        fillSnapshotDiffs(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectChangeVo queryById(Long changeId) {
        RpmProjectChange row = mustGet(changeId);
        projectService.ensureInProgressOrCompleted(row.getProjectId());
        RpmProjectChangeVo vo = changeEntityToVo(row);
        fillProjectInfo(List.of(vo));
        fillSnapshotDiffs(List.of(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitByBo(RpmProjectChangeBo bo) {
        projectService.ensureEligibleForStatusRequest(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmProject project = projectMapper.selectByIdForUpdate(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertChangeSubmitter(project);
        long pending = changeMapper.selectCount(Wrappers.<RpmProjectChange>lambdaQuery()
            .eq(RpmProjectChange::getProjectId, bo.getProjectId())
            .eq(RpmProjectChange::getChangeStatus, RpmProjectChangeStatus.APPROVING));
        if (pending > 0) {
            throw RpmApprovalErrorMessages.changePendingExists();
        }

        RpmProjectChangeSnapshotHelper.Snapshot before = snapshotHelper.fromProject(project);
        RpmProjectChangeSnapshotHelper.Snapshot after = snapshotHelper.fromBoWithFallback(bo, before);
        assertNoBudgetFieldChange(before, after);
        List<String> changedLabels = snapshotHelper.collectChangedLabels(before, after);
        if (changedLabels.isEmpty()) {
            throw RpmApprovalErrorMessages.changeNoEffectiveDiff();
        }
        assertOverdueExtensionRules(project, before, after, bo);

        Date now = new Date();
        RpmProjectChange add = newEntityFromSubmitBo(bo);
        add.setChangeKind(RpmProjectChangeKind.FIELD_CHANGE);
        add.setChangeTitle("字段变更申请：" + String.join("、", changedLabels));
        add.setIsOverdueExtension(Boolean.TRUE.equals(bo.getIsOverdueExtension()) ? "1" : "0");
        add.setOverdueReason(bo.getOverdueReason());
        add.setBeforeSnapshot(JsonUtils.toJsonString(before));
        add.setAfterSnapshot(JsonUtils.toJsonString(after));
        add.setChangeStatus(RpmProjectChangeStatus.APPROVING);
        add.setApplyUserId(LoginHelper.getUserId());
        add.setApplyTime(now);
        RpmProjectDataScopeSync.fromProject(project, add);
        boolean inserted = changeMapper.insert(add) > 0;
        if (!inserted) {
            return false;
        }
        boolean startFlow = bo.getStartWorkflow() == null || Boolean.TRUE.equals(bo.getStartWorkflow());
        if (startFlow) {
            startChangeFlow(add, project);
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitCollectionByBo(RpmProjectCollectionSubmitBo bo) {
        projectService.ensureInProgressOrCompleted(bo.getProjectId());
        RpmProject project = projectMapper.selectByIdForUpdate(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertChangeSubmitter(project);
        long pending = changeMapper.selectCount(Wrappers.<RpmProjectChange>lambdaQuery()
            .eq(RpmProjectChange::getProjectId, bo.getProjectId())
            .eq(RpmProjectChange::getChangeStatus, RpmProjectChangeStatus.APPROVING));
        if (pending > 0) {
            throw RpmApprovalErrorMessages.changePendingExists();
        }
        String collectionType = bo.getCollectionType().trim().toUpperCase();
        if (!Set.of("BUDGET", "ACHIEVEMENT", "BOTH").contains(collectionType)) {
            throw new ServiceException("归集类型仅支持 BUDGET、ACHIEVEMENT、BOTH");
        }
        RpmCollectionSubmitSnapshotHelper.Snapshot snap =
            collectionSnapshotHelper.build(bo.getProjectId(), collectionType, bo.getExportOssId());
        String typeLabel = switch (collectionType) {
            case "BUDGET" -> "经费归集";
            case "ACHIEVEMENT" -> "成果归集";
            default -> "经费与成果归集";
        };
        Date now = new Date();
        RpmProjectChange add = new RpmProjectChange();
        add.setProjectId(bo.getProjectId());
        add.setChangeKind(RpmProjectChangeKind.COLLECTION_SUBMIT);
        add.setChangeTitle("归集报批申请：" + typeLabel);
        add.setChangeContent(org.dromara.common.core.utils.StringUtils.blankToDefault(bo.getApplyReason(), snap.getSummaryText()));
        add.setBeforeSnapshot("{}");
        add.setAfterSnapshot(JsonUtils.toJsonString(snap));
        add.setChangeStatus(RpmProjectChangeStatus.APPROVING);
        add.setApplyUserId(LoginHelper.getUserId());
        add.setApplyTime(now);
        RpmProjectDataScopeSync.fromProject(project, add);
        boolean inserted = changeMapper.insert(add) > 0;
        if (!inserted) {
            return false;
        }
        boolean startFlow = bo.getStartWorkflow() == null || Boolean.TRUE.equals(bo.getStartWorkflow());
        if (startFlow) {
            startCollectionFlow(add, project);
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean approveByBo(RpmProjectChangeApproveBo bo) {
        RpmApprovalRoleSupport.assertManagerOrAdminForChangeApprove();
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        RpmProjectChange req = mustGetForUpdate(bo.getChangeId());
        RpmApprovalCommonSupport.assertManualApprovalAllowed(req.getFlowInstanceId());
        if (!RpmProjectChangeStatus.isApproving(req.getChangeStatus())) {
            throw RpmApprovalErrorMessages.onlySubmittedCanApprove();
        }
        return changeDecisionService.finishRequest(req, Boolean.TRUE.equals(bo.getApproved()), bo.getApproveRemark(), LoginHelper.getUserId());
    }

    @Transactional(rollbackFor = Exception.class)
    public Boolean finishByWorkflow(Long changeId, Boolean approved, String message, Long operatorId) {
        // 流程办结忽略 DP：审批人数据范围未必覆盖目标项目/申请行
        return RpmDataPermissionIgnores.ignore(() -> {
            RpmProjectChange req = mustGetForUpdate(changeId);
            if (!RpmProjectChangeStatus.isApproving(req.getChangeStatus())) {
                return true;
            }
            return changeDecisionService.finishRequest(req, Boolean.TRUE.equals(approved), message, operatorId);
        });
    }

    private void fillProjectInfo(List<RpmProjectChangeVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectChangeVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream()
            .collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmProjectChangeVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    private void fillSnapshotDiffs(List<RpmProjectChangeVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (RpmProjectChangeVo vo : rows) {
            try {
                RpmProjectChangeSnapshotHelper.Snapshot before = snapshotHelper.parseSnapshot(vo.getBeforeSnapshot(), "变更前快照解析失败");
                RpmProjectChangeSnapshotHelper.Snapshot after = snapshotHelper.parseSnapshot(vo.getAfterSnapshot(), "变更后快照解析失败");
                vo.setSnapshotDiffs(snapshotHelper.collectChangedItems(before, after));
                vo.setSnapshotDiffsDegraded(false);
            } catch (Exception ex) {
                log.warn("change snapshot diff degraded changeId={} projectId={}", vo.getChangeId(), vo.getProjectId(), ex);
                vo.setSnapshotDiffs(List.of());
                vo.setSnapshotDiffsDegraded(true);
            }
        }
    }

    private RpmProjectChange mustGet(Long changeId) {
        RpmProjectChange row = changeMapper.selectById(changeId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private RpmProjectChange mustGetForUpdate(Long changeId) {
        RpmProjectChange row = changeMapper.selectByIdForUpdate(changeId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private void assertChangeSubmitter(RpmProject p) {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && (roles.contains(ROLE_RPM_ADMIN) || roles.contains("rpm_manager"))) {
            return;
        }
        Long uid = loginUser.getUserId();
        if (Objects.equals(uid, p.getLeaderUserId()) || Objects.equals(uid, p.getCreateBy())) {
            return;
        }
        throw RpmApprovalErrorMessages.changeSubmitterForbidden();
    }

    /**
     * 与 {@link RpmProjectChangeBo} 上 {@code @AutoMapper} 对齐；避免 {@code MapstructUtils} 静态依赖。
     */
    private static RpmProjectChange newEntityFromSubmitBo(RpmProjectChangeBo bo) {
        RpmProjectChange row = new RpmProjectChange();
        row.setProjectId(bo.getProjectId());
        row.setChangeContent(bo.getChangeContent());
        // 禁止客户端伪造审计字段；交由 MetaObjectHandler 注入当前登录人
        return row;
    }

    private static RpmProjectChangeVo changeEntityToVo(RpmProjectChange row) {
        RpmProjectChangeVo vo = new RpmProjectChangeVo();
        vo.setChangeId(row.getChangeId());
        vo.setProjectId(row.getProjectId());
        vo.setChangeTitle(row.getChangeTitle());
        vo.setChangeContent(row.getChangeContent());
        vo.setBeforeSnapshot(row.getBeforeSnapshot());
        vo.setAfterSnapshot(row.getAfterSnapshot());
        vo.setChangeStatus(row.getChangeStatus());
        vo.setFlowInstanceId(row.getFlowInstanceId());
        vo.setApplyUserId(row.getApplyUserId());
        vo.setApplyTime(row.getApplyTime());
        vo.setFinishTime(row.getFinishTime());
        vo.setRemark(row.getRemark());
        vo.setIsOverdueExtension(row.getIsOverdueExtension());
        vo.setOverdueReason(row.getOverdueReason());
        vo.setChangeKind(row.getChangeKind());
        return vo;
    }

    private void assertNoBudgetFieldChange(RpmProjectChangeSnapshotHelper.Snapshot before,
                                           RpmProjectChangeSnapshotHelper.Snapshot after) {
        if (boBudgetDiffers(before.getTotalBudgetAmount(), after.getTotalBudgetAmount())) {
            throw RpmApprovalErrorMessages.changeBudgetUseVersionFlow();
        }
    }

    private static boolean boBudgetDiffers(java.math.BigDecimal before, java.math.BigDecimal after) {
        if (before == null && after == null) {
            return false;
        }
        if (before == null || after == null) {
            return true;
        }
        return before.compareTo(after) != 0;
    }

    private void assertOverdueExtensionRules(RpmProject project, RpmProjectChangeSnapshotHelper.Snapshot before,
                                             RpmProjectChangeSnapshotHelper.Snapshot after, RpmProjectChangeBo bo) {
        if (samePlanEndDate(before.getPlanEndDate(), after.getPlanEndDate())) {
            return;
        }
        Date planEnd = before.getPlanEndDate();
        if (planEnd == null) {
            return;
        }
        LocalDate endLocal = planEnd.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate today = LocalDate.now();
        if (!endLocal.isBefore(today)) {
            return;
        }
        if (!Boolean.TRUE.equals(bo.getIsOverdueExtension())) {
            throw RpmApprovalErrorMessages.changeOverdueExtensionRequired();
        }
        if (org.dromara.common.core.utils.StringUtils.isBlank(bo.getOverdueReason())) {
            throw RpmApprovalErrorMessages.changeOverdueReasonRequired();
        }
        if (after.getPlanEndDate() == null || !after.getPlanEndDate().after(planEnd)) {
            throw RpmApprovalErrorMessages.changeOverdueTargetMustExtend();
        }
    }

    private static boolean samePlanEndDate(Date a, Date b) {
        if (a == null && b == null) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        return a.getTime() == b.getTime();
    }

    private void startChangeFlow(RpmProjectChange row, RpmProject project) {
        if (row.getFlowInstanceId() != null) {
            return;
        }
        try {
            StartProcessDTO dto = workflowSupport.buildStartProcessDto(row, project);
            StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(dto);
            if (ret == null || ret.getProcessInstanceId() == null) {
                throw RpmApprovalErrorMessages.changeFlowStartFailed(RpmProjectChangeWorkflowHandler.FLOW_CODE);
            }
            row.setFlowInstanceId(ret.getProcessInstanceId());
            changeMapper.updateById(row);
        } catch (ServiceException se) {
            throw se;
        } catch (Exception ex) {
            log.warn("字段变更审批流程发起失败: changeId={}, projectId={}", row.getChangeId(), project.getProjectId(), ex);
            throw RpmApprovalErrorMessages.changeFlowStartFailed(RpmProjectChangeWorkflowHandler.FLOW_CODE);
        }
    }

    private void startCollectionFlow(RpmProjectChange row, RpmProject project) {
        if (row.getFlowInstanceId() != null) {
            return;
        }
        try {
            StartProcessDTO dto = workflowSupport.buildCollectionStartProcessDto(row, project);
            StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(dto);
            if (ret == null || ret.getProcessInstanceId() == null) {
                throw RpmApprovalErrorMessages.collectionFlowStartFailed(RpmCollectionSubmitWorkflowHandler.FLOW_CODE);
            }
            row.setFlowInstanceId(ret.getProcessInstanceId());
            changeMapper.updateById(row);
        } catch (ServiceException se) {
            throw se;
        } catch (Exception ex) {
            log.warn("归集报批审批流程发起失败: changeId={}, projectId={}", row.getChangeId(), project.getProjectId(), ex);
            throw RpmApprovalErrorMessages.collectionFlowStartFailed(RpmCollectionSubmitWorkflowHandler.FLOW_CODE);
        }
    }

}

