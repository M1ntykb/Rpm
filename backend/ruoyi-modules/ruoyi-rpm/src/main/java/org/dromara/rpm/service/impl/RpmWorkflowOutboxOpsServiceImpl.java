package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectUpgrade;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.domain.constant.RpmProjectUpgradeStatus;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.domain.vo.RpmWorkflowOutboxAdminVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectUpgradeMapper;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.dromara.rpm.service.IRpmWorkflowOutboxOpsService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.service.support.RpmWorkflowOutboxDispatcher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.concurrent.RejectedExecutionException;

/**
 * Outbox 死信补偿：重放起流或回退业务到可再提交。
 */
@Slf4j
@DS("slave")
@Service
@RequiredArgsConstructor
public class RpmWorkflowOutboxOpsServiceImpl implements IRpmWorkflowOutboxOpsService {

    private static final String ROLE_RPM_ADMIN = "rpm_admin";
    private static final String APPLY_DRAFT = "0";
    private static final String APPLY_PRE = "1";
    private static final String APPLY_FORMAL = "2";

    private final RpmWorkflowOutboxMapper outboxMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectUpgradeMapper upgradeMapper;
    private final RpmProjectStatusLogService projectStatusLogService;
    private final RpmWorkflowOutboxDispatcher dispatcher;

    @Override
    public TableDataInfo<RpmWorkflowOutboxAdminVo> listDead(PageQuery pageQuery) {
        assertOperator();
        return TenantHelper.ignore(() -> RpmDataPermissionIgnores.ignore("workflow-outbox:list-dead", () -> {
            Page<RpmWorkflowOutbox> page = pageQuery.build();
            LambdaQueryWrapper<RpmWorkflowOutbox> q = Wrappers.lambdaQuery();
            q.eq(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.DEAD);
            q.orderByDesc(RpmWorkflowOutbox::getUpdateTime);
            q.orderByDesc(RpmWorkflowOutbox::getOutboxId);
            Page<RpmWorkflowOutbox> result = outboxMapper.selectPage(page, q);
            List<RpmWorkflowOutboxAdminVo> rows = result.getRecords().stream().map(this::toAdminVo).toList();
            Page<RpmWorkflowOutboxAdminVo> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
            voPage.setRecords(rows);
            return TableDataInfo.build(voPage);
        }));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RpmWorkflowOutboxAdminVo replay(Long outboxId, boolean resetAttemptCount) {
        assertOperator();
        if (outboxId == null) {
            throw RpmApprovalErrorMessages.outboxNotFound();
        }
        return TenantHelper.ignore(() -> RpmDataPermissionIgnores.ignore("workflow-outbox:replay", () -> {
            RpmWorkflowOutbox row = outboxMapper.selectByIdForUpdate(outboxId);
            if (row == null) {
                throw RpmApprovalErrorMessages.outboxNotFound();
            }
            if (!RpmWorkflowOutboxStatus.MANUAL_RETRYABLE.contains(row.getStatus())) {
                throw RpmApprovalErrorMessages.outboxNotRetryable();
            }
            int n = outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                .set(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.PENDING)
                .set(RpmWorkflowOutbox::getNextRetryTime, null)
                .set(RpmWorkflowOutbox::getClaimToken, null)
                .set(RpmWorkflowOutbox::getProcessedTime, null)
                .set(resetAttemptCount, RpmWorkflowOutbox::getAttemptCount, 0)
                .eq(RpmWorkflowOutbox::getOutboxId, outboxId)
                .eq(RpmWorkflowOutbox::getStatus, row.getStatus()));
            if (n <= 0) {
                throw RpmApprovalErrorMessages.outboxNotRetryable();
            }
            log.info("[workflow-outbox] replay {}->PENDING outboxId={} resetAttemptCount={} operator={}",
                row.getStatus(), outboxId, resetAttemptCount, LoginHelper.getUserId());
            scheduleReplay(outboxId);
            RpmWorkflowOutbox refreshed = outboxMapper.selectById(outboxId);
            return toAdminVo(refreshed != null ? refreshed : row);
        }));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RpmWorkflowOutboxAdminVo revertBusiness(Long outboxId) {
        assertOperator();
        if (outboxId == null) {
            throw RpmApprovalErrorMessages.outboxNotFound();
        }
        return TenantHelper.ignore(() -> RpmDataPermissionIgnores.ignore("workflow-outbox:revert", () -> {
            RpmWorkflowOutbox row = outboxMapper.selectByIdForUpdate(outboxId);
            if (row == null) {
                throw RpmApprovalErrorMessages.outboxNotFound();
            }
            if (!RpmWorkflowOutboxStatus.DEAD.equals(row.getStatus())) {
                throw RpmApprovalErrorMessages.outboxNotDead();
            }
            if (row.getFlowInstanceId() != null) {
                throw RpmApprovalErrorMessages.outboxHasFlowInstance();
            }
            revertLinkedBusiness(row);
            String releasedKey = "reverted:" + outboxId;
            int n = outboxMapper.update(null, Wrappers.<RpmWorkflowOutbox>lambdaUpdate()
                .set(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.REVERTED)
                .set(RpmWorkflowOutbox::getIdempotencyKey, releasedKey)
                .set(RpmWorkflowOutbox::getClaimToken, null)
                .set(RpmWorkflowOutbox::getNextRetryTime, null)
                .eq(RpmWorkflowOutbox::getOutboxId, outboxId)
                .eq(RpmWorkflowOutbox::getStatus, RpmWorkflowOutboxStatus.DEAD)
                .isNull(RpmWorkflowOutbox::getFlowInstanceId));
            if (n <= 0) {
                throw RpmApprovalErrorMessages.outboxNotDead();
            }
            log.info("[workflow-outbox] revert-business DEAD->REVERTED outboxId={} entityType={} entityId={} operator={}",
                outboxId, row.getEntityType(), row.getEntityId(), LoginHelper.getUserId());
            RpmWorkflowOutbox refreshed = outboxMapper.selectById(outboxId);
            return toAdminVo(refreshed != null ? refreshed : row);
        }));
    }

    private void revertLinkedBusiness(RpmWorkflowOutbox row) {
        RpmWorkflowOutboxEntityType type;
        try {
            type = RpmWorkflowOutboxEntityType.valueOf(row.getEntityType());
        } catch (RuntimeException ex) {
            throw RpmApprovalErrorMessages.outboxRevertUnsupported();
        }
        switch (type) {
            case PROJECT -> revertProject(row);
            case UPGRADE -> revertUpgrade(row);
            case CLOSURE_REQUEST, STATUS_REQUEST, CHANGE, ACCEPTANCE, TERMINATE, PROJECT_DELETE ->
                throw RpmApprovalErrorMessages.outboxRevertUnsupported();
        }
    }

    private void revertProject(RpmWorkflowOutbox row) {
        RpmProject project = projectMapper.selectByIdForUpdate(row.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        Long operatorId = LoginHelper.getUserId();
        Date now = new Date();
        if (APPLY_PRE.equals(project.getApplyStatus())) {
            String before = project.getApplyStatus();
            project.setApplyStatus(APPLY_DRAFT);
            projectMapper.updateById(project);
            projectStatusLogService.save(
                project, "APPLY_STATUS", "apply_status", before, APPLY_DRAFT,
                "Outbox 死信回退预申报至草稿，允许重新提交", operatorId, now);
            return;
        }
        if (APPLY_FORMAL.equals(project.getApplyStatus())
            && RpmProjectStatus.APPROVING.equals(project.getProjectStatus())) {
            String beforeApply = project.getApplyStatus();
            String beforeStatus = project.getProjectStatus();
            project.setApplyStatus(APPLY_PRE);
            project.setProjectStatus(RpmProjectStatus.PREPARING);
            projectMapper.updateById(project);
            projectStatusLogService.save(
                project, "APPLY_STATUS", "apply_status", beforeApply, APPLY_PRE,
                "Outbox 死信回退正式申报至预申报通过", operatorId, now);
            projectStatusLogService.save(
                project, "PROJECT_STATUS", "project_status", beforeStatus, RpmProjectStatus.PREPARING,
                "Outbox 死信回退立项审批中至筹备", operatorId, now);
            return;
        }
        throw RpmApprovalErrorMessages.outboxRevertUnsupported();
    }

    private void revertUpgrade(RpmWorkflowOutbox row) {
        RpmProjectUpgrade upgrade = upgradeMapper.selectByIdForUpdate(row.getEntityId());
        if (upgrade == null || !RpmProjectUpgradeStatus.isApproving(upgrade.getUpgradeStatus())) {
            throw RpmApprovalErrorMessages.outboxRevertUnsupported();
        }
        upgrade.setUpgradeStatus(RpmProjectUpgradeStatus.DRAFT);
        upgradeMapper.updateById(upgrade);
        RpmProject project = projectMapper.selectById(row.getProjectId());
        if (project != null) {
            projectStatusLogService.save(
                project, "PROJECT_FIELD", "upgrade_status", RpmProjectUpgradeStatus.APPROVING,
                RpmProjectUpgradeStatus.DRAFT,
                "Outbox 死信回退升类申报至草稿，允许重新提交", LoginHelper.getUserId(), new Date());
        }
    }

    private void scheduleReplay(Long outboxId) {
        try {
            dispatcher.processAfterCommit(outboxId);
        } catch (RejectedExecutionException ex) {
            log.warn("[workflow-outbox] replay async queue full, scheduler will drain outboxId={}", outboxId);
        }
    }

    private void assertOperator() {
        if (!LoginHelper.isLogin()) {
            throw RpmApprovalErrorMessages.outboxOpsForbidden();
        }
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser user = LoginHelper.getLoginUser();
        Set<String> roles = user == null ? Set.of() : user.getRolePermission();
        if (roles != null && roles.contains(ROLE_RPM_ADMIN)) {
            return;
        }
        throw RpmApprovalErrorMessages.outboxOpsForbidden();
    }

    private RpmWorkflowOutboxAdminVo toAdminVo(RpmWorkflowOutbox row) {
        if (row == null) {
            return null;
        }
        RpmWorkflowOutboxAdminVo vo = new RpmWorkflowOutboxAdminVo();
        vo.setOutboxId(row.getOutboxId());
        vo.setTenantId(row.getTenantId());
        vo.setFlowCode(row.getFlowCode());
        vo.setBusinessId(row.getBusinessId());
        vo.setEntityType(row.getEntityType());
        vo.setEntityId(row.getEntityId());
        vo.setProjectId(row.getProjectId());
        vo.setStatus(row.getStatus());
        vo.setAttemptCount(row.getAttemptCount());
        vo.setMaxAttempts(row.getMaxAttempts());
        vo.setNextRetryTime(row.getNextRetryTime());
        vo.setFlowInstanceId(row.getFlowInstanceId());
        vo.setProcessedTime(row.getProcessedTime());
        vo.setCreateTime(row.getCreateTime());
        vo.setUpdateTime(row.getUpdateTime());
        return vo;
    }
}
