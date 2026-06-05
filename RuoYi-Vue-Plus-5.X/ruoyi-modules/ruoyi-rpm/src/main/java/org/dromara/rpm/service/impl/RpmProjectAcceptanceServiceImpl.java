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
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.constant.RpmProjectAcceptanceStatus;
import org.dromara.rpm.domain.bo.RpmProjectAcceptanceApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectAcceptanceBo;
import org.dromara.rpm.domain.vo.RpmProjectAcceptanceVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.handler.RpmProjectAcceptanceWorkflowHandler;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectAcceptanceService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmApprovalRoleSupport;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmProjectAcceptanceWorkflowSupport;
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
 * 项目验收评审申请
 */
@RequiredArgsConstructor
@Slf4j
@Service
@DS("slave")
public class RpmProjectAcceptanceServiceImpl implements IRpmProjectAcceptanceService {

    private static final String ROLE_RPM_ADMIN = "rpm_admin";

    private final RpmProjectAcceptanceMapper acceptanceMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectAcceptanceWorkflowSupport workflowSupport;
    private final IRpmProjectService projectService;
    private final RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;

    @Override
    public TableDataInfo<RpmProjectAcceptanceVo> queryPageList(RpmProjectAcceptanceBo bo, PageQuery pageQuery) {
        if (bo.getProjectId() != null) {
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        }
        LambdaQueryWrapper<RpmProjectAcceptance> lqw = Wrappers.lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmProjectAcceptance::getProjectId, bo.getProjectId());
        }
        lqw.orderByDesc(RpmProjectAcceptance::getSubmitTime).orderByDesc(RpmProjectAcceptance::getAcceptanceId);
        Page<RpmProjectAcceptanceVo> page = acceptanceMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        fillAttachmentOssIdList(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectAcceptanceVo queryById(Long acceptanceId) {
        RpmProjectAcceptance row = mustGet(acceptanceId);
        projectService.ensureInProgressOrCompleted(row.getProjectId());
        RpmProjectAcceptanceVo vo = acceptanceEntityToVo(row);
        fillProjectInfo(List.of(vo));
        fillAttachmentOssIdList(List.of(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitByBo(RpmProjectAcceptanceBo bo) {
        projectService.ensureInProgress(bo.getProjectId());
        RpmProject project = projectMapper.selectByIdForUpdate(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertAcceptanceSubmitter(project);
        long pending = acceptanceMapper.selectCount(Wrappers.<RpmProjectAcceptance>lambdaQuery()
            .eq(RpmProjectAcceptance::getProjectId, bo.getProjectId())
            .eq(RpmProjectAcceptance::getAcceptanceStatus, RpmProjectAcceptanceStatus.SUBMITTED));
        if (pending > 0) {
            throw RpmApprovalErrorMessages.acceptancePendingExists();
        }
        RpmProjectAcceptance add = newEntityFromSubmitBo(bo);
        add.setAcceptanceStatus(RpmProjectAcceptanceStatus.SUBMITTED);
        add.setSubmitUserId(LoginHelper.getUserId());
        add.setSubmitTime(new Date());
        RpmProjectDataScopeSync.fromProject(project, add);
        boolean inserted = acceptanceMapper.insert(add) > 0;
        if (!inserted) {
            return false;
        }
        boolean startFlow = bo.getStartWorkflow() == null || Boolean.TRUE.equals(bo.getStartWorkflow());
        if (startFlow) {
            try {
                startAcceptanceFlow(add, project);
            } catch (Exception ex) {
                if (ex instanceof ServiceException se && se.getCode() != null) {
                    log.warn("验收评审审批流程发起失败，已降级为手工审批: acceptanceId={}, projectId={}, errMsg={}",
                        add.getAcceptanceId(), bo.getProjectId(), se.getMessage());
                } else {
                    log.warn("验收评审审批流程发起失败，已降级为手工审批: acceptanceId={}, projectId={}, error={}",
                        add.getAcceptanceId(), bo.getProjectId(), ex.getMessage());
                }
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean approveByBo(RpmProjectAcceptanceApproveBo bo) {
        RpmApprovalRoleSupport.assertRpmAdminForAcceptanceApprove();
        RpmProjectAcceptance req = mustGetForUpdate(bo.getAcceptanceId());
        RpmApprovalCommonSupport.assertManualApprovalAllowed(req.getFlowInstanceId());
        if (!RpmProjectAcceptanceStatus.isSubmitted(req.getAcceptanceStatus())) {
            throw RpmApprovalErrorMessages.onlySubmittedCanApprove();
        }
        projectService.ensureInProgress(req.getProjectId());
        Date now = new Date();
        if (Boolean.TRUE.equals(bo.getApproved())) {
            req.setAcceptanceStatus(RpmProjectAcceptanceStatus.APPROVED);
        } else {
            req.setAcceptanceStatus(RpmProjectAcceptanceStatus.REJECTED);
        }
        req.setApproveRemark(RpmApprovalCommonSupport.clipRemark(bo.getApproveRemark()));
        req.setApproveUserId(LoginHelper.getUserId());
        req.setFinishTime(now);
        return acceptanceMapper.updateById(req) > 0;
    }

    private void fillProjectInfo(List<RpmProjectAcceptanceVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectAcceptanceVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmProjectAcceptanceVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    private void fillAttachmentOssIdList(List<RpmProjectAcceptanceVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        for (RpmProjectAcceptanceVo vo : rows) {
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

    private RpmProjectAcceptance mustGet(Long acceptanceId) {
        RpmProjectAcceptance row = acceptanceMapper.selectById(acceptanceId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private RpmProjectAcceptance mustGetForUpdate(Long acceptanceId) {
        RpmProjectAcceptance row = acceptanceMapper.selectByIdForUpdate(acceptanceId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private static RpmProjectAcceptance newEntityFromSubmitBo(RpmProjectAcceptanceBo bo) {
        RpmProjectAcceptance row = new RpmProjectAcceptance();
        row.setProjectId(bo.getProjectId());
        row.setApplyReason(bo.getApplyReason());
        row.setAttachmentOssIds(bo.getAttachmentOssIds());
        row.setCreateDept(bo.getCreateDept());
        row.setCreateBy(bo.getCreateBy());
        row.setCreateTime(bo.getCreateTime());
        row.setUpdateBy(bo.getUpdateBy());
        row.setUpdateTime(bo.getUpdateTime());
        return row;
    }

    private static RpmProjectAcceptanceVo acceptanceEntityToVo(RpmProjectAcceptance row) {
        RpmProjectAcceptanceVo vo = new RpmProjectAcceptanceVo();
        vo.setAcceptanceId(row.getAcceptanceId());
        vo.setProjectId(row.getProjectId());
        vo.setApplyReason(row.getApplyReason());
        vo.setAttachmentOssIds(row.getAttachmentOssIds());
        vo.setAcceptanceStatus(row.getAcceptanceStatus());
        vo.setApproveRemark(row.getApproveRemark());
        vo.setSubmitUserId(row.getSubmitUserId());
        vo.setApproveUserId(row.getApproveUserId());
        vo.setSubmitTime(row.getSubmitTime());
        vo.setFinishTime(row.getFinishTime());
        vo.setFlowInstanceId(row.getFlowInstanceId());
        vo.setRemark(row.getRemark());
        return vo;
    }

    private void assertAcceptanceSubmitter(RpmProject p) {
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
        throw RpmApprovalErrorMessages.acceptanceSubmitterForbidden();
    }

    private void startAcceptanceFlow(RpmProjectAcceptance row, RpmProject project) {
        StartProcessDTO dto = workflowSupport.buildStartProcessDto(row, project);
        StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(dto);
        if (ret == null || ret.getProcessInstanceId() == null) {
            throw RpmApprovalErrorMessages.acceptanceFlowStartFailed(RpmProjectAcceptanceWorkflowHandler.FLOW_CODE);
        }
        row.setFlowInstanceId(ret.getProcessInstanceId());
        acceptanceMapper.updateById(row);
    }
}
