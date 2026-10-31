package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.bo.RpmApprovalManageBo;
import org.dromara.rpm.domain.bo.RpmApprovalSubmitBo;
import org.dromara.rpm.domain.vo.RpmApprovalManageVo;
import org.dromara.rpm.domain.vo.RpmProjectApprovalVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmApprovalManageService;
import org.dromara.rpm.service.IRpmProjectCorrectionService;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.support.RpmProjectNoConflict;
import org.dromara.rpm.service.support.RpmProjectNoGenerator;
import org.dromara.rpm.service.support.RpmProjectNoLocks;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import org.dromara.workflow.service.IFlwInstanceService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 审批管理服务实现。
 * <p>数据源：与项目/审批留痕表一致，使用从库 {@code slave}（rpm_research_project）。
 * Warm-Flow 的 flow_* 表仍在默认主库；若页面报错，优先检查菜单是否将本页挂在「审批管理」顶级目录下、以及从库是否存在 rpm_project / rpm_project_approval 表。</p>
 */
@Slf4j
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmApprovalManageServiceImpl implements IRpmApprovalManageService {

    private static final String APPLY_PRE = "1";
    private static final String APPLY_FORMAL = "2";
    private static final String APPROVAL_STAGE_PRE = "PRE_APPLY";
    private static final String APPROVAL_STAGE_FORMAL = "FORMAL_APPLY";
    private static final String APPROVAL_RESULT_PENDING = "0";
    private static final String APPROVAL_RESULT_PASS = "1";
    private static final String APPROVAL_RESULT_REJECT = "2";
    private static final String ROLE_RPM_MANAGER = "rpm_manager";
    private static final String ROLE_RPM_ADMIN = "rpm_admin";

    /** 单机 project_no 生成串行锁，提取至 {@link RpmProjectNoLocks} 供多服务共用。 */
    private static final Object PROJECT_NO_GENERATE_LOCK = RpmProjectNoLocks.PROJECT_NO_GENERATE_LOCK;

    private final RpmProjectMapper projectMapper;
    private final RpmProjectApprovalMapper approvalMapper;
    private final ObjectProvider<IFlwInstanceService> flwInstanceServiceProvider;
    private final RpmWorkflowOutboxPublisher workflowOutboxPublisher;
    private final IRpmProjectCorrectionService correctionService;

    @Override
    public TableDataInfo<RpmApprovalManageVo> queryPageList(RpmApprovalManageBo bo, PageQuery pageQuery) {
        String applyStatusForQuery = resolveApplyStatusForList(bo.getApplyStatusEq());
        if (applyStatusForQuery == null) {
            return new TableDataInfo<>(List.of(), 0);
        }

        String projectName = bo.getProjectName();
        String applyStatusEq = applyStatusForQuery.isEmpty() ? null : applyStatusForQuery;

        LambdaQueryWrapper<RpmProject> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(projectName), RpmProject::getProjectName, projectName);
        lqw.eq(StringUtils.isNotBlank(applyStatusEq), RpmProject::getApplyStatus, applyStatusEq);
        lqw.in(StringUtils.isBlank(applyStatusEq), RpmProject::getApplyStatus, APPLY_PRE, APPLY_FORMAL);
        lqw.notIn(RpmProject::getProjectStatus, "CLOSED", "ARCHIVED");
        applyApproveStatusSqlFilter(lqw, bo.getApproveStatusEq());
        lqw.orderByDesc(RpmProject::getFormalApplyTime).orderByDesc(RpmProject::getCreateTime);

        Page<RpmProjectVo> page = projectMapper.selectVoPage(pageQuery.build(), lqw);
        List<RpmApprovalManageVo> rows = fillApprovalInfo(page.getRecords());
        return new TableDataInfo<>(rows, page.getTotal());
    }

    @Override
    public RpmApprovalManageVo queryDetail(Long projectId) {
        RpmProjectVo project = projectMapper.selectVoById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!APPLY_PRE.equals(project.getApplyStatus()) && !APPLY_FORMAL.equals(project.getApplyStatus())) {
            throw RpmApprovalErrorMessages.projectNotInApprovalList();
        }
        assertRoleCanViewApprovalList(project.getApplyStatus());
        RpmApprovalManageVo vo = convertProject(project);
        RpmProjectApproval latest = queryLatestApproval(projectId, stageByApplyStatus(project.getApplyStatus()));
        mergeApproval(latest, vo, project);
        return vo;
    }

    @Override
    public List<RpmProjectApprovalVo> listApprovalHistory(Long projectId) {
        RpmProjectVo project = projectMapper.selectVoById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!APPLY_PRE.equals(project.getApplyStatus()) && !APPLY_FORMAL.equals(project.getApplyStatus())) {
            throw RpmApprovalErrorMessages.projectNotInApprovalList();
        }
        assertRoleCanViewApprovalList(project.getApplyStatus());
        return approvalMapper.selectVoList(
            Wrappers.<RpmProjectApproval>lambdaQuery()
                .eq(RpmProjectApproval::getProjectId, projectId)
                .in(RpmProjectApproval::getApprovalStage, APPROVAL_STAGE_PRE, APPROVAL_STAGE_FORMAL)
                .orderByDesc(RpmProjectApproval::getApprovalTime)
                .orderByDesc(RpmProjectApproval::getApprovalId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean approve(RpmApprovalSubmitBo bo) {
        RpmProject project = projectMapper.selectByIdForUpdate(bo.getProjectId());
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!APPLY_PRE.equals(project.getApplyStatus()) && !APPLY_FORMAL.equals(project.getApplyStatus())) {
            throw RpmApprovalErrorMessages.projectNotInApprovalStage();
        }
        if (LoginHelper.getUserId() == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        assertRoleCanApprove(project.getApplyStatus());
        String result = normalizeApproveResult(bo.getApproveResult());
        // 驳回强制填写理由（批量与单条同口径）：理由写入审批意见并进入通知，减少驳回-追问来回
        if (!"PASS".equals(result)
            && StringUtils.isBlank(bo.getRemark())
            && StringUtils.isBlank(joinOpinions(bo))) {
            throw new ServiceException("驳回时必须填写驳回理由或审批意见");
        }
        // 预申报/正式申报已挂流程时：非超管禁止审批页手工「通过」（应走流程中心）
        if (APPLY_PRE.equals(project.getApplyStatus()) || APPLY_FORMAL.equals(project.getApplyStatus())) {
            RpmApprovalCommonSupport.assertManualPassAllowedWhenFlowLinked(project.getFlowInstanceId(), result);
            if ("PASS".equals(result)) {
                workflowOutboxPublisher.assertNoOpenCommand(RpmWorkflowOutboxEntityType.PROJECT, project.getProjectId());
            }
        }
        String stage = stageByApplyStatus(project.getApplyStatus());

        RpmProjectApproval approval = new RpmProjectApproval();
        approval.setProjectId(project.getProjectId());
        RpmProjectDataScopeSync.fromProject(project, approval);
        approval.setApprovalStage(stage);
        approval.setApprovalTitle(RpmApprovalCommonSupport.clipApprovalTitle(
            "项目" + ("PASS".equals(result) ? "审批通过" : "审批驳回") + "：" + project.getProjectName()));
        approval.setApproverUserId(LoginHelper.getUserId());
        approval.setApprovalResult("PASS".equals(result) ? APPROVAL_RESULT_PASS : APPROVAL_RESULT_REJECT);
        approval.setApprovalOpinion(RpmApprovalCommonSupport.clipOpinion(joinOpinions(bo)));
        approval.setUnitOpinion(RpmApprovalCommonSupport.clipOpinion(bo.getUnitOpinion()));
        approval.setCommitteeOpinion(RpmApprovalCommonSupport.clipOpinion(bo.getCommitteeOpinion()));
        approval.setCommitteeDirectorOpinion(RpmApprovalCommonSupport.clipOpinion(bo.getCommitteeDirectorOpinion()));
        approval.setApprovalTime(new Date());
        approval.setRemark(RpmApprovalCommonSupport.clipRemark(bo.getRemark()));
        approvalMapper.insert(approval);

        if ("REJECT".equals(result)) {
            correctionService.recordReject(project, stage, "APPROVAL_PAGE", "approval:" + approval.getApprovalId(),
                project.getFlowInstanceId(), null, joinOpinions(bo), bo.getCorrectionItems());
        } else {
            correctionService.closeOutstanding(project.getProjectId());
        }

        if (APPLY_PRE.equals(project.getApplyStatus())) {
            if ("PASS".equals(result)) {
                project.setProjectStatus("PREPARING");
                // 预申报通过即分配编号，便于正式申报前编制「带项目编号的任务书」
                if (StringUtils.isBlank(project.getProjectNo())) {
                    project.setProjectNo(generateProjectNo(project.getProjectCategory()));
                }
                project.setFlowInstanceId(null);
            } else {
                Long preFlowInstId = project.getFlowInstanceId();
                if (preFlowInstId != null) {
                    terminateFormalWorkflowForReject(preFlowInstId, bo);
                }
                project.setApplyStatus("0");
                project.setProjectStatus("PREPARING");
                project.setFlowInstanceId(null);
            }
        } else {
            if ("PASS".equals(result)) {
                project.setProjectStatus("IN_PROGRESS");
                project.setApprovePassTime(new Date());
                if (StringUtils.isBlank(project.getProjectNo())) {
                    project.setProjectNo(generateProjectNo(project.getProjectCategory()));
                }
            } else {
                Long flowInstId = project.getFlowInstanceId();
                if (flowInstId != null) {
                    terminateFormalWorkflowForReject(flowInstId, bo);
                }
                project.setApplyStatus(APPLY_PRE);
                project.setProjectStatus("PREPARING");
                // 仅清空当前被驳回项目上的实例关联，不影响其他项目或流程数据
                project.setFlowInstanceId(null);
            }
        }
        return updateProjectAssigningNo(project);
    }

    private boolean updateProjectAssigningNo(RpmProject project) {
        int retry = 0;
        while (true) {
            try {
                return projectMapper.updateById(project) > 0;
            } catch (DuplicateKeyException ex) {
                if (!RpmProjectNoConflict.isProjectNoUniqueViolation(ex) || ++retry >= 8) {
                    throw RpmApprovalErrorMessages.projectNoGenerateFailed();
                }
                project.setProjectNo(generateProjectNo(project.getProjectCategory()));
            }
        }
    }

    /**
     * 正式申报驳回：终止 Warm-Flow 中与该项目关联的那一条实例（按实例 ID），不写库删其他业务表。
     */
    private void terminateFormalWorkflowForReject(Long flowInstanceId, RpmApprovalSubmitBo bo) {
        IFlwInstanceService svc = flwInstanceServiceProvider.getIfAvailable();
        if (svc == null) {
            log.warn("未装配流程实例服务（例如 warm-flow.enabled=false），跳过实例终止，仍清空项目 flow_instance_id，instanceId={}", flowInstanceId);
            return;
        }
        String comment = RpmApprovalCommonSupport.clipOpinion(joinOpinions(bo));
        if (StringUtils.isBlank(comment)) {
            comment = "审批管理：正式申报驳回，终止流程";
        }
        // 本方法上游已通过 assertRoleCanApprove 完成业务角色校验，操作者（负责人/科研管理员）
        // 通常并非流程发起人，因此走内部终止通道，避免被实例归属校验误拦截（BE-02 次生修复）
        svc.terminateInstanceInternal(flowInstanceId, comment);
    }

    /**
     * 后端强校验：负责人审批预申报；科研管理员审批正式申报。
     * 若用户同时具备两类角色，则两个阶段都允许。
     */
    private void assertRoleCanApprove(String applyStatus) {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roleSet = loginUser.getRolePermission();
        boolean isManager = roleSet != null && roleSet.contains(ROLE_RPM_MANAGER);
        boolean isAdmin = roleSet != null && roleSet.contains(ROLE_RPM_ADMIN);
        if (APPLY_PRE.equals(applyStatus) && !isManager && !isAdmin) {
            throw RpmApprovalErrorMessages.roleCannotApprovePre();
        }
        if (APPLY_FORMAL.equals(applyStatus) && !isAdmin) {
            throw RpmApprovalErrorMessages.roleCannotApproveFormal();
        }
    }

    /**
     * 列表/详情可见性与审批动作一致：负责人仅可见预申报；科研管理员可见预申报+正式申报；超级管理员不受限。
     *
     * @param requestedApplyStatus 前端传入的 applyStatusEq，可为空
     * @return 实际用于查询的申报阶段；单值时非空；需查两阶段时返回空串（由外层 in 处理）；无权访问时返回 null（列表应返回空分页）
     */
    private String resolveApplyStatusForList(String requestedApplyStatus) {
        if (LoginHelper.isSuperAdmin()) {
            return normalizeRequestedApplyStatusForAdmin(requestedApplyStatus);
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        Set<String> roleSet = loginUser == null ? null : loginUser.getRolePermission();
        boolean isManager = roleSet != null && roleSet.contains(ROLE_RPM_MANAGER);
        boolean isAdmin = roleSet != null && roleSet.contains(ROLE_RPM_ADMIN);
        if (!isManager && !isAdmin) {
            return null;
        }
        if (isAdmin) {
            return normalizeRequestedApplyStatusForAdmin(requestedApplyStatus);
        }
        // 仅部门负责人：强制预申报，忽略篡改的正式申报参数
        return APPLY_PRE;
    }

    /**
     * 有科研管理员（或超管调用前已分支）时：未筛选则查两阶段；有筛选则校验为 1 或 2。
     */
    private String normalizeRequestedApplyStatusForAdmin(String requestedApplyStatus) {
        if (StringUtils.isBlank(requestedApplyStatus)) {
            return "";
        }
        String s = requestedApplyStatus.trim();
        if (!APPLY_PRE.equals(s) && !APPLY_FORMAL.equals(s)) {
            throw RpmApprovalErrorMessages.applyStatusParamInvalid();
        }
        return s;
    }

    /**
     * 详情可见：负责人不能查看正式申报阶段项目的审批详情（防绕过列表直访问口）。
     */
    private void assertRoleCanViewApprovalList(String applyStatus) {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roleSet = loginUser.getRolePermission();
        boolean isManager = roleSet != null && roleSet.contains(ROLE_RPM_MANAGER);
        boolean isAdmin = roleSet != null && roleSet.contains(ROLE_RPM_ADMIN);
        if (!isManager && !isAdmin) {
            throw RpmApprovalErrorMessages.approvalDetailForbidden();
        }
        if (APPLY_FORMAL.equals(applyStatus) && !isAdmin) {
            throw RpmApprovalErrorMessages.formalApprovalDetailForbidden();
        }
    }

    private String normalizeApproveResult(String result) {
        String normalized = StringUtils.trim(result);
        if (!"PASS".equalsIgnoreCase(normalized) && !"REJECT".equalsIgnoreCase(normalized)) {
            throw RpmApprovalErrorMessages.approveResultInvalid();
        }
        return normalized.toUpperCase();
    }

    private String stageByApplyStatus(String applyStatus) {
        if (APPLY_PRE.equals(applyStatus)) {
            return APPROVAL_STAGE_PRE;
        }
        return APPROVAL_STAGE_FORMAL;
    }

    private List<RpmApprovalManageVo> fillApprovalInfo(List<RpmProjectVo> records) {
        List<RpmApprovalManageVo> result = new ArrayList<>(records.size());
        if (records.isEmpty()) {
            return result;
        }
        List<Long> projectIds = records.stream().map(RpmProjectVo::getProjectId).toList();
        List<RpmProjectApproval> approvals = approvalMapper.selectList(
            Wrappers.<RpmProjectApproval>lambdaQuery()
                .in(RpmProjectApproval::getProjectId, projectIds)
                .in(RpmProjectApproval::getApprovalStage, APPROVAL_STAGE_PRE, APPROVAL_STAGE_FORMAL)
                .orderByDesc(RpmProjectApproval::getApprovalTime)
                .orderByDesc(RpmProjectApproval::getApprovalId));
        Map<String, RpmProjectApproval> latestMap = new HashMap<>(approvals.size());
        for (RpmProjectApproval approval : approvals) {
            String key = approval.getProjectId() + "_" + approval.getApprovalStage();
            latestMap.putIfAbsent(key, approval);
        }
        for (RpmProjectVo project : records) {
            RpmApprovalManageVo vo = convertProject(project);
            String stage = stageByApplyStatus(project.getApplyStatus());
            mergeApproval(latestMap.get(project.getProjectId() + "_" + stage), vo, project);
            result.add(vo);
        }
        return result;
    }

    /**
     * 按「当前申报阶段对应审批阶段」的最新一条记录状态过滤，在分页 SQL 层完成，避免先分页再内存过滤导致条数错误。
     * <p>片段为固定模板，仅拼接白名单校验后的枚举与常量；禁止将用户输入拼入 {@code apply}，以免引入 SQL 注入。</p>
     */
    private void applyApproveStatusSqlFilter(LambdaQueryWrapper<RpmProject> lqw, String approveStatusEq) {
        if (StringUtils.isBlank(approveStatusEq)) {
            return;
        }
        String eq = approveStatusEq.trim().toUpperCase();
        if (!"PENDING".equals(eq) && !"APPROVED".equals(eq) && !"REJECTED".equals(eq)) {
            throw RpmApprovalErrorMessages.approveStatusParamInvalid();
        }
        String stageExpr = "(CASE rpm_project.apply_status WHEN '1' THEN 'PRE_APPLY' WHEN '2' THEN 'FORMAL_APPLY' END)";
        String tenantLink = " AND a.tenant_id = rpm_project.tenant_id ";
        String latestNoNewer = " AND NOT EXISTS (SELECT 1 FROM rpm_project_approval a2 WHERE a2.project_id = a.project_id"
            + tenantLink
            + " AND a2.approval_stage = a.approval_stage AND a2.del_flag = '0'"
            + " AND (a2.approval_time > a.approval_time OR (a2.approval_time = a.approval_time AND a2.approval_id > a.approval_id)))";
        if ("PENDING".equals(eq)) {
            // 正式申报：工作流办结可能未写入 rpm_project_approval，需与 project 状态一致排除「实已通过」
            lqw.apply("NOT EXISTS (SELECT 1 FROM rpm_project_approval a WHERE a.project_id = rpm_project.project_id"
                + tenantLink
                + " AND a.approval_stage = " + stageExpr
                + " AND a.del_flag = '0')"
                + " AND NOT (rpm_project.apply_status = '2' AND (rpm_project.approve_pass_time IS NOT NULL OR "
                + "rpm_project.project_status IN ('IN_PROGRESS','SUSPENDED','PENDING_ACCEPTANCE','COMPLETED','CLOSED','ARCHIVED')))");
            return;
        }
        String result = "APPROVED".equals(eq) ? APPROVAL_RESULT_PASS : APPROVAL_RESULT_REJECT;
        if ("APPROVED".equals(eq)) {
            lqw.apply("(EXISTS (SELECT 1 FROM rpm_project_approval a WHERE a.project_id = rpm_project.project_id"
                + tenantLink
                + " AND a.approval_stage = " + stageExpr
                + " AND a.approval_result = {0}"
                + " AND a.del_flag = '0'"
                + latestNoNewer + ") OR (rpm_project.apply_status = '2' AND (rpm_project.approve_pass_time IS NOT NULL OR "
                + "rpm_project.project_status IN ('IN_PROGRESS','SUSPENDED','PENDING_ACCEPTANCE','COMPLETED','CLOSED','ARCHIVED'))))",
                result);
            return;
        }
        lqw.apply("EXISTS (SELECT 1 FROM rpm_project_approval a WHERE a.project_id = rpm_project.project_id"
            + tenantLink
            + " AND a.approval_stage = " + stageExpr
            + " AND a.approval_result = {0}"
            + " AND a.del_flag = '0'"
            + latestNoNewer + ")", result);
    }

    /**
     * 正式申报阶段：工作流已通过时项目已「在研」等，但可能缺少 rpm_project_approval 行，与项目管理展示对齐为已通过。
     */
    private boolean isFormalEffectivelyApprovedByProject(RpmProjectVo project) {
        if (project == null || !APPLY_FORMAL.equals(project.getApplyStatus())) {
            return false;
        }
        if (project.getApprovePassTime() != null) {
            return true;
        }
        String ps = project.getProjectStatus();
        return "IN_PROGRESS".equals(ps)
            || "SUSPENDED".equals(ps)
            || "PENDING_ACCEPTANCE".equals(ps)
            || "COMPLETED".equals(ps)
            || "CLOSED".equals(ps)
            || "ARCHIVED".equals(ps);
    }

    private void mergeApproval(RpmProjectApproval latest, RpmApprovalManageVo vo, RpmProjectVo project) {
        if (latest == null) {
            if (isFormalEffectivelyApprovedByProject(project)) {
                vo.setApproveStatus("APPROVED");
            } else {
                vo.setApproveStatus("PENDING");
            }
            RpmApprovalCommonSupport.applyFormalWorkflowHints(vo, APPLY_FORMAL);
            return;
        }
        vo.setApproveStatus(toApproveStatus(latest.getApprovalResult()));
        vo.setApprovalTime(latest.getApprovalTime());
        vo.setApprovalOpinion(latest.getApprovalOpinion());
        vo.setUnitOpinion(latest.getUnitOpinion());
        vo.setCommitteeOpinion(latest.getCommitteeOpinion());
        vo.setCommitteeDirectorOpinion(latest.getCommitteeDirectorOpinion());
        vo.setRemark(latest.getRemark());
        RpmApprovalCommonSupport.applyFormalWorkflowHints(vo, APPLY_FORMAL);
    }

    private String toApproveStatus(String approvalResult) {
        if (APPROVAL_RESULT_PASS.equals(approvalResult)) {
            return "APPROVED";
        }
        if (APPROVAL_RESULT_REJECT.equals(approvalResult)) {
            return "REJECTED";
        }
        return "PENDING";
    }

    private RpmProjectApproval queryLatestApproval(Long projectId, String stage) {
        return approvalMapper.selectOne(Wrappers.<RpmProjectApproval>lambdaQuery()
            .eq(RpmProjectApproval::getProjectId, projectId)
            .eq(RpmProjectApproval::getApprovalStage, stage)
            .orderByDesc(RpmProjectApproval::getApprovalTime)
            .orderByDesc(RpmProjectApproval::getApprovalId)
            .last("limit 1"));
    }

    private RpmApprovalManageVo convertProject(RpmProjectVo project) {
        RpmApprovalManageVo vo = new RpmApprovalManageVo();
        vo.setProjectId(project.getProjectId());
        vo.setProjectNo(project.getProjectNo());
        vo.setProjectName(project.getProjectName());
        vo.setProjectCategory(project.getProjectCategory());
        vo.setApplyStatus(project.getApplyStatus());
        vo.setProjectStatus(project.getProjectStatus());
        vo.setFlowInstanceId(project.getFlowInstanceId());
        vo.setLeaderUserId(project.getLeaderUserId());
        vo.setLeaderNickName(project.getLeaderNickName());
        vo.setUndertakingDeptId(project.getUndertakingDeptId());
        vo.setUndertakingDeptName(project.getUndertakingDeptName());
        vo.setFormalApplyTime(project.getFormalApplyTime());
        return vo;
    }

    private String joinOpinions(RpmApprovalSubmitBo bo) {
        StringBuilder sb = new StringBuilder(256);
        if (StringUtils.isNotBlank(bo.getUnitOpinion())) {
            sb.append("【申报单位意见】").append(bo.getUnitOpinion()).append("；");
        }
        if (StringUtils.isNotBlank(bo.getCommitteeOpinion())) {
            sb.append("【专家组意见】").append(bo.getCommitteeOpinion()).append("；");
        }
        if (StringUtils.isNotBlank(bo.getCommitteeDirectorOpinion())) {
            sb.append("【主任意见】").append(bo.getCommitteeDirectorOpinion()).append("；");
        }
        if (StringUtils.isNotBlank(bo.getRemark())) {
            sb.append("【备注】").append(bo.getRemark());
        }
        return sb.toString();
    }

    /**
     * 生成项目编号：HKYGS + 年份4位 + - + 类别 + 流水（不补零），如 HKYGS2026-C1。
     */
    private String generateProjectNo(String projectCategory) {
        synchronized (PROJECT_NO_GENERATE_LOCK) {
            String prefix = RpmProjectNoGenerator.buildPrefix(Year.now().getValue(), projectCategory, false);
            List<RpmProject> existsList = projectMapper.selectList(
                Wrappers.<RpmProject>lambdaQuery()
                    .select(RpmProject::getProjectNo)
                    .likeRight(RpmProject::getProjectNo, prefix));
            List<String> nos = new ArrayList<>(existsList.size());
            for (RpmProject row : existsList) {
                if (StringUtils.isNotBlank(row.getProjectNo())) {
                    nos.add(row.getProjectNo());
                }
            }
            int seq = RpmProjectNoGenerator.maxSequence(nos, prefix) + 1;
            int retry = 0;
            while (retry < 8) {
                String candidate = RpmProjectNoGenerator.format(prefix, seq);
                long exists = projectMapper.selectCount(
                    Wrappers.<RpmProject>lambdaQuery().eq(RpmProject::getProjectNo, candidate));
                if (exists == 0) {
                    return candidate;
                }
                retry++;
                seq++;
            }
            throw RpmApprovalErrorMessages.projectNoGenerateFailed();
        }
    }
}
