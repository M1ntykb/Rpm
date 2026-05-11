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
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.constant.RpmProjectStatusRequestStatus;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestBo;
import org.dromara.rpm.domain.vo.RpmProjectStatusRequestVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.handler.RpmProjectStatusRequestWorkflowHandler;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectStatusRequestService;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmApprovalRoleSupport;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmProjectStatusRequestTransitionRules;
import org.dromara.rpm.service.support.RpmProjectStatusRequestWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.Collectors;

/**
 * 项目状态变更申请
 */
@RequiredArgsConstructor
@Slf4j
@Service
@DS("slave")
public class RpmProjectStatusRequestServiceImpl implements IRpmProjectStatusRequestService {

    private static final String ROLE_RPM_ADMIN = "rpm_admin";

    private final RpmProjectStatusRequestMapper requestMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectStatusRequestWorkflowSupport workflowSupport;
    private final IRpmProjectService projectService;
    private final RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;

    @Override
    public TableDataInfo<RpmProjectStatusRequestVo> queryPageList(RpmProjectStatusRequestBo bo, PageQuery pageQuery) {
        if (bo.getProjectId() != null) {
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        }
        LambdaQueryWrapper<RpmProjectStatusRequest> lqw = Wrappers.lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmProjectStatusRequest::getProjectId, bo.getProjectId());
        }
        lqw.orderByDesc(RpmProjectStatusRequest::getSubmitTime).orderByDesc(RpmProjectStatusRequest::getRequestId);
        Page<RpmProjectStatusRequestVo> page = requestMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        fillAttachmentOssIdList(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectStatusRequestVo queryById(Long requestId) {
        RpmProjectStatusRequest row = mustGet(requestId);
        projectService.ensureInProgressOrCompleted(row.getProjectId());
        RpmProjectStatusRequestVo vo = statusRequestEntityToVo(row);
        fillProjectInfo(List.of(vo));
        fillAttachmentOssIdList(List.of(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitByBo(RpmProjectStatusRequestBo bo) {
        projectService.ensureEligibleForStatusRequest(bo.getProjectId());
        projectService.ensureNotCompleted(bo.getProjectId());
        RpmProject project = projectMapper.selectByIdForUpdate(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertStatusRequestSubmitter(project);
        String from = project.getProjectStatus();
        String to = bo.getToProjectStatus();
        if (RpmProjectStatusRequestTransitionRules.isForbiddenTargetStatus(to)) {
            throw RpmApprovalErrorMessages.statusTargetForbidden();
        }
        if (!isAllowedTransition(from, to)) {
            throw RpmApprovalErrorMessages.statusTransitionNotAllowed();
        }
        long pending = requestMapper.selectCount(Wrappers.<RpmProjectStatusRequest>lambdaQuery()
            .eq(RpmProjectStatusRequest::getProjectId, bo.getProjectId())
            .eq(RpmProjectStatusRequest::getRequestStatus, RpmProjectStatusRequestStatus.SUBMITTED));
        if (pending > 0) {
            throw RpmApprovalErrorMessages.statusPendingExists();
        }
        RpmProjectStatusRequest add = newEntityFromSubmitBo(bo);
        add.setFromProjectStatus(from);
        add.setToProjectStatus(to);
        add.setRequestStatus(RpmProjectStatusRequestStatus.SUBMITTED);
        add.setSubmitUserId(LoginHelper.getUserId());
        add.setSubmitTime(new Date());
        RpmProjectDataScopeSync.fromProject(project, add);
        boolean inserted = requestMapper.insert(add) > 0;
        if (!inserted) {
            return false;
        }
        boolean startFlow = bo.getStartWorkflow() == null || Boolean.TRUE.equals(bo.getStartWorkflow());
        if (startFlow) {
            try {
                startStatusRequestFlow(add, project);
            } catch (Exception ex) {
                if (ex instanceof ServiceException se && se.getCode() != null) {
                    log.warn("状态变更审批流程发起失败，已降级为手工审批: requestId={}, projectId={}, errMsg={}",
                        add.getRequestId(), bo.getProjectId(), se.getMessage());
                } else {
                    log.warn("状态变更审批流程发起失败，已降级为手工审批: requestId={}, projectId={}, error={}",
                        add.getRequestId(), bo.getProjectId(), ex.getMessage());
                }
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean approveByBo(RpmProjectStatusRequestApproveBo bo) {
        RpmApprovalRoleSupport.assertRpmAdminApprover("仅科研管理员可审批状态变更申请");
        RpmProjectStatusRequest req = mustGetForUpdate(bo.getRequestId());
        RpmApprovalCommonSupport.assertManualApprovalAllowed(req.getFlowInstanceId());
        if (!RpmProjectStatusRequestStatus.isSubmitted(req.getRequestStatus())) {
            throw RpmApprovalErrorMessages.onlySubmittedCanApprove();
        }
        projectService.ensureEligibleForStatusRequest(req.getProjectId());
        RpmProject project = projectMapper.selectByIdForUpdate(req.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!Objects.equals(req.getFromProjectStatus(), project.getProjectStatus())) {
            throw RpmApprovalErrorMessages.statusSnapshotMismatch();
        }
        Date now = new Date();
        if (Boolean.TRUE.equals(bo.getApproved())) {
            projectService.applyApprovedProjectStatusChange(
                req.getProjectId(), req.getFromProjectStatus(), req.getToProjectStatus(),
                "状态变更申请通过：" + (bo.getApproveRemark() == null ? "" : bo.getApproveRemark()));
            req.setRequestStatus(RpmProjectStatusRequestStatus.APPROVED);
        } else {
            req.setRequestStatus(RpmProjectStatusRequestStatus.REJECTED);
        }
        req.setApproveRemark(RpmApprovalCommonSupport.clipRemark(bo.getApproveRemark()));
        req.setApproveUserId(LoginHelper.getUserId());
        req.setFinishTime(now);
        return requestMapper.updateById(req) > 0;
    }

    private void fillProjectInfo(List<RpmProjectStatusRequestVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectStatusRequestVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmProjectStatusRequestVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    private void fillAttachmentOssIdList(List<RpmProjectStatusRequestVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (RpmProjectStatusRequestVo vo : rows) {
            if (StringUtils.isBlank(vo.getAttachmentOssIds())) {
                vo.setAttachmentOssIdList(List.of());
                continue;
            }
            List<Long> ids = Stream.of(vo.getAttachmentOssIds().split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .map(id -> {
                    try {
                        return Long.parseLong(id);
                    } catch (NumberFormatException ignored) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .toList();
            vo.setAttachmentOssIdList(ids);
        }
    }

    private RpmProjectStatusRequest mustGet(Long requestId) {
        RpmProjectStatusRequest row = requestMapper.selectById(requestId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private RpmProjectStatusRequest mustGetForUpdate(Long requestId) {
        RpmProjectStatusRequest row = requestMapper.selectByIdForUpdate(requestId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private static boolean isAllowedTransition(String from, String to) {
        return RpmProjectStatusRequestTransitionRules.isAllowedTransition(from, to);
    }

    /**
     * 与 {@link RpmProjectStatusRequestBo} 上 {@code @AutoMapper(target = RpmProjectStatusRequest.class)} 对齐的插入前实体构造（无 {@code MapstructUtils} 静态依赖）。
     */
    private static RpmProjectStatusRequest newEntityFromSubmitBo(RpmProjectStatusRequestBo bo) {
        RpmProjectStatusRequest row = new RpmProjectStatusRequest();
        row.setProjectId(bo.getProjectId());
        row.setToProjectStatus(bo.getToProjectStatus());
        row.setApplyReason(bo.getApplyReason());
        row.setAttachmentOssIds(bo.getAttachmentOssIds());
        row.setCreateDept(bo.getCreateDept());
        row.setCreateBy(bo.getCreateBy());
        row.setCreateTime(bo.getCreateTime());
        row.setUpdateBy(bo.getUpdateBy());
        row.setUpdateTime(bo.getUpdateTime());
        return row;
    }

    private static RpmProjectStatusRequestVo statusRequestEntityToVo(RpmProjectStatusRequest row) {
        RpmProjectStatusRequestVo vo = new RpmProjectStatusRequestVo();
        vo.setRequestId(row.getRequestId());
        vo.setProjectId(row.getProjectId());
        vo.setFromProjectStatus(row.getFromProjectStatus());
        vo.setToProjectStatus(row.getToProjectStatus());
        vo.setApplyReason(row.getApplyReason());
        vo.setAttachmentOssIds(row.getAttachmentOssIds());
        vo.setRequestStatus(row.getRequestStatus());
        vo.setApproveRemark(row.getApproveRemark());
        vo.setSubmitUserId(row.getSubmitUserId());
        vo.setApproveUserId(row.getApproveUserId());
        vo.setSubmitTime(row.getSubmitTime());
        vo.setFinishTime(row.getFinishTime());
        vo.setFlowInstanceId(row.getFlowInstanceId());
        vo.setRemark(row.getRemark());
        return vo;
    }

    private void assertStatusRequestSubmitter(RpmProject p) {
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
        throw RpmApprovalErrorMessages.statusSubmitterForbidden();
    }

    private void startStatusRequestFlow(RpmProjectStatusRequest row, RpmProject project) {
        StartProcessDTO dto = workflowSupport.buildStartProcessDto(row, project);
        StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(dto);
        if (ret == null || ret.getProcessInstanceId() == null) {
            throw RpmApprovalErrorMessages.statusFlowStartFailed(RpmProjectStatusRequestWorkflowHandler.FLOW_CODE);
        }
        row.setFlowInstanceId(ret.getProcessInstanceId());
        requestMapper.updateById(row);
    }
}
