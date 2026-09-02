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
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectTerminate;
import org.dromara.rpm.domain.bo.RpmProjectTerminateApproveBo;
import org.dromara.rpm.domain.bo.RpmProjectTerminateBo;
import org.dromara.rpm.domain.constant.RpmProjectTerminateStatus;
import org.dromara.rpm.domain.vo.RpmProjectTerminateVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.handler.RpmProjectTerminateWorkflowHandler;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectTerminateMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectTerminateService;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmApprovalRoleSupport;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmProjectTerminateWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 项目终止申请
 */
@RequiredArgsConstructor
@Slf4j
@Service
@DS("slave")
public class RpmProjectTerminateServiceImpl implements IRpmProjectTerminateService {

    private static final String ROLE_RPM_ADMIN = "rpm_admin";

    private final RpmProjectTerminateMapper terminateMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmProjectTerminateWorkflowSupport workflowSupport;
    private final IRpmProjectService projectService;
    private final RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;

    @Override
    public TableDataInfo<RpmProjectTerminateVo> queryPageList(RpmProjectTerminateBo bo, PageQuery pageQuery) {
        if (bo.getProjectId() != null) {
            projectService.ensureProjectAffiliated(bo.getProjectId());
            projectService.ensureInProgressOrCompleted(bo.getProjectId());
        }
        LambdaQueryWrapper<RpmProjectTerminate> lqw = Wrappers.lambdaQuery();
        if (bo.getProjectId() != null) {
            lqw.eq(RpmProjectTerminate::getProjectId, bo.getProjectId());
        }
        lqw.orderByDesc(RpmProjectTerminate::getSubmitTime).orderByDesc(RpmProjectTerminate::getTerminateId);
        Page<RpmProjectTerminateVo> page = terminateMapper.selectVoPage(pageQuery.build(), lqw);
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectTerminateVo queryById(Long terminateId) {
        RpmProjectTerminate row = mustGet(terminateId);
        projectService.ensureProjectAffiliated(row.getProjectId());
        projectService.ensureInProgressOrCompleted(row.getProjectId());
        RpmProjectTerminateVo vo = terminateEntityToVo(row);
        fillProjectInfo(List.of(vo));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitByBo(RpmProjectTerminateBo bo) {
        projectService.ensureInProgress(bo.getProjectId());
        RpmProject project = projectMapper.selectByIdForUpdate(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertTerminateSubmitter(project);
        long pending = terminateMapper.selectCount(Wrappers.<RpmProjectTerminate>lambdaQuery()
            .eq(RpmProjectTerminate::getProjectId, bo.getProjectId())
            .eq(RpmProjectTerminate::getTerminateStatus, RpmProjectTerminateStatus.SUBMITTED));
        if (pending > 0) {
            throw RpmApprovalErrorMessages.terminatePendingExists();
        }
        RpmProjectTerminate add = newEntityFromSubmitBo(bo);
        add.setTerminateStatus(RpmProjectTerminateStatus.SUBMITTED);
        add.setSubmitUserId(LoginHelper.getUserId());
        add.setSubmitTime(new Date());
        RpmProjectDataScopeSync.fromProject(project, add);
        boolean inserted = terminateMapper.insert(add) > 0;
        if (!inserted) {
            return false;
        }
        boolean startFlow = bo.getStartWorkflow() == null || Boolean.TRUE.equals(bo.getStartWorkflow());
        if (startFlow) {
            try {
                startTerminateFlow(add, project);
            } catch (Exception ex) {
                if (ex instanceof ServiceException se && se.getCode() != null) {
                    log.warn("项目终止审批流程发起失败，已降级为手工审批: terminateId={}, projectId={}, errMsg={}",
                        add.getTerminateId(), bo.getProjectId(), se.getMessage());
                } else {
                    log.warn("项目终止审批流程发起失败，已降级为手工审批: terminateId={}, projectId={}, error={}",
                        add.getTerminateId(), bo.getProjectId(), ex.getMessage());
                }
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean approveByBo(RpmProjectTerminateApproveBo bo) {
        RpmApprovalRoleSupport.assertManagerOrAdminForTerminateApprove();
        RpmApprovalCommonSupport.assertRejectRemarkRequired(bo.getApproved(), bo.getApproveRemark());
        RpmProjectTerminate req = mustGetForUpdate(bo.getTerminateId());
        RpmApprovalCommonSupport.assertManualApprovalAllowed(req.getFlowInstanceId());
        if (!RpmProjectTerminateStatus.isSubmitted(req.getTerminateStatus())) {
            throw RpmApprovalErrorMessages.onlySubmittedCanApprove();
        }
        return finishByWorkflow(bo.getTerminateId(), bo.getApproved(), bo.getApproveRemark(), LoginHelper.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean finishByWorkflow(Long terminateId, Boolean approved, String message, Long operatorId) {
        // 流程办结忽略 DP：审批人数据范围未必覆盖目标项目/申请行
        return DataPermissionHelper.ignore(() -> {
            RpmProjectTerminate req = mustGetForUpdate(terminateId);
            if (!RpmProjectTerminateStatus.isSubmitted(req.getTerminateStatus())) {
                return true;
            }
            Date now = new Date();
            if (Boolean.TRUE.equals(approved)) {
                projectService.applyTerminateFromWorkflow(req.getProjectId(), req.getApplyReason(), operatorId);
                req.setTerminateStatus(RpmProjectTerminateStatus.APPROVED);
            } else {
                req.setTerminateStatus(RpmProjectTerminateStatus.REJECTED);
            }
            req.setApproveRemark(RpmApprovalCommonSupport.clipRemark(message));
            req.setApproveUserId(operatorId);
            req.setFinishTime(now);
            return terminateMapper.updateById(req) > 0;
        });
    }

    private void fillProjectInfo(List<RpmProjectTerminateVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = rows.stream().map(RpmProjectTerminateVo::getProjectId).distinct().toList();
        List<RpmProjectVo> projects = projectMapper.selectVoByIds(ids);
        Map<Long, RpmProjectVo> map = projects.stream().collect(Collectors.toMap(RpmProjectVo::getProjectId, v -> v, (a, b) -> a));
        for (RpmProjectTerminateVo vo : rows) {
            RpmProjectVo p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    private RpmProjectTerminate mustGet(Long terminateId) {
        RpmProjectTerminate row = terminateMapper.selectById(terminateId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private RpmProjectTerminate mustGetForUpdate(Long terminateId) {
        RpmProjectTerminate row = terminateMapper.selectByIdForUpdate(terminateId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private static RpmProjectTerminate newEntityFromSubmitBo(RpmProjectTerminateBo bo) {
        RpmProjectTerminate row = new RpmProjectTerminate();
        row.setProjectId(bo.getProjectId());
        row.setApplyReason(bo.getApplyReason());
        // 禁止客户端伪造审计字段；交由 MetaObjectHandler 注入当前登录人
        return row;
    }

    private static RpmProjectTerminateVo terminateEntityToVo(RpmProjectTerminate row) {
        RpmProjectTerminateVo vo = new RpmProjectTerminateVo();
        vo.setTerminateId(row.getTerminateId());
        vo.setProjectId(row.getProjectId());
        vo.setApplyReason(row.getApplyReason());
        vo.setTerminateStatus(row.getTerminateStatus());
        vo.setApproveRemark(row.getApproveRemark());
        vo.setSubmitUserId(row.getSubmitUserId());
        vo.setApproveUserId(row.getApproveUserId());
        vo.setSubmitTime(row.getSubmitTime());
        vo.setFinishTime(row.getFinishTime());
        vo.setFlowInstanceId(row.getFlowInstanceId());
        vo.setRemark(row.getRemark());
        return vo;
    }

    private void assertTerminateSubmitter(RpmProject p) {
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
        throw RpmApprovalErrorMessages.terminateSubmitterForbidden();
    }

    private void startTerminateFlow(RpmProjectTerminate row, RpmProject project) {
        StartProcessDTO dto = workflowSupport.buildStartProcessDto(row, project);
        StartProcessReturnDTO ret = workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(dto);
        if (ret == null || ret.getProcessInstanceId() == null) {
            throw RpmApprovalErrorMessages.terminateFlowStartFailed(RpmProjectTerminateWorkflowHandler.FLOW_CODE);
        }
        row.setFlowInstanceId(ret.getProcessInstanceId());
        terminateMapper.updateById(row);
    }
}
