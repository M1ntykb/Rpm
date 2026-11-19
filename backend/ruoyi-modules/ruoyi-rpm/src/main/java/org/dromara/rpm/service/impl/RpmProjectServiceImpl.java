package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.RpmProjectClosure;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.constant.RpmProjectAcceptanceStatus;
import org.dromara.rpm.domain.constant.RpmProjectClosureRequestStatus;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.handler.RpmProjectPreApplyWorkflowHandler;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.RpmProjectMember;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.bo.RpmProjectMemberBo;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectSaveBo;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.convert.RpmProjectCommandMapper;
import org.dromara.rpm.domain.vo.RpmDashboardSummaryVo;
import org.dromara.rpm.domain.vo.RpmDashboardTodoVo;
import org.dromara.rpm.domain.vo.RpmDashboardTrendVo;
import org.dromara.rpm.domain.vo.RpmProjectManageOverviewVo;
import org.dromara.rpm.domain.vo.RpmProjectMemberVo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectClosureMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmApprovalRoleSupport;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.service.support.RpmHistoricalArchiveConstants;
import org.dromara.rpm.service.support.RpmHistoricalArchiveErrorMessages;
import org.dromara.rpm.service.support.RpmHistoricalArchiveSupplementSessionStore;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmProjectGuardErrorMessages;
import org.dromara.rpm.service.support.RpmProjectCategoryPolicy;
import org.dromara.rpm.service.support.RpmProjectLifecycleErrorMessages;
import org.dromara.rpm.service.support.RpmProjectSpecialExtSupport;
import org.dromara.rpm.service.support.RpmProjectWorkflowDeletion;
import org.dromara.rpm.service.support.RpmApplyMaterialSupport;
import org.dromara.rpm.service.support.applyform.RpmApplyFormDataQualitySupport;
import org.dromara.rpm.service.support.RpmProjectNoGenerator;
import org.dromara.rpm.service.support.RpmProjectNoLocks;
import org.dromara.rpm.service.support.RpmProjectNoConflict;
import org.dromara.rpm.service.support.RpmProjectPartnerDeptIds;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmSysUserDeptMasterHelper;
import org.dromara.rpm.service.support.RpmWorkflowBusinessKeys;
import org.springframework.dao.DuplicateKeyException;
import org.dromara.rpm.service.support.RpmProjectStatusRequestTransitionRules;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.IRpmProjectCorrectionService;
import org.dromara.rpm.handler.RpmProjectCorrectionWorkflowHandler;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectDashboardService;
import org.dromara.rpm.service.IRpmProjectExportService;
import org.dromara.rpm.service.IRpmProjectTraceService;
import org.dromara.rpm.service.IRpmProjectWorkflowCoordinator;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpServletResponse;

import java.util.Collection;
import java.util.Date;
import java.util.Objects;
import java.util.Set;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.Year;
import java.util.ArrayList;
import java.math.BigDecimal;

/**
 * 科研项目（申报）服务实现
 */
@RequiredArgsConstructor
@Service
@Slf4j
@DS("slave")
public class RpmProjectServiceImpl implements IRpmProjectService {

    private static final String APPLY_DRAFT = "0";
    private static final String APPLY_PRE = "1";
    private static final String APPLY_FORMAL = "2";
    private static final String PROJECT_STATUS_CLOSING = RpmProjectStatus.CLOSING;
    private static final String APPROVAL_STAGE_PRE = "PRE_APPLY";
    private static final String APPROVAL_STAGE_FORMAL = "FORMAL_APPLY";
    private static final String APPROVAL_RESULT_PASS = "1";
    private static final String APPROVAL_RESULT_REJECT = "2";
    /** 项目管理卡片批量概览上限 */
    private static final int MANAGE_OVERVIEW_BATCH_MAX = 100;

    /**
     * 与 {@link #allowsInResearchBusinessRead(String)} 一致：可查在研业务读路径（里程碑列表等）的项目状态集合。
     */
    private static final Set<String> IN_RESEARCH_BUSINESS_READ_STATUSES = RpmProjectStatus.IN_RESEARCH_BUSINESS_READ;

    /** 单机 project_no 生成串行锁，提取至 {@link RpmProjectNoLocks} 供多服务共用。 */
    private static final Object PROJECT_NO_GENERATE_LOCK = RpmProjectNoLocks.PROJECT_NO_GENERATE_LOCK;

    private static final String MEMBER_ROLE_DECL = "DECL";

    /**
     * 结题申请（submitComplete）前：项目材料中须至少各 1 份，与 {@code rpm_project_doc_type.type_code} 一致
     */
    private static final List<String> CLOSURE_REQUIRED_DOC_TYPE_CODES = List.of(
        "ACCEPT_MATERIAL_LIST",
        "TECH_NOVELTY_SEARCH"
    );

    private final RpmProjectMapper baseMapper;
    private final RpmApplyMaterialSupport applyMaterialSupport;
    private final IRpmProjectCorrectionService correctionService;
    private final RpmProjectCorrectionWorkflowHandler correctionHandler;
    private final RpmApplyPlanMapper applyPlanMapper;
    private final IRpmProjectDashboardService dashboardQueryService;
    private final IRpmProjectTraceService projectTraceService;
    private final IRpmProjectExportService projectExportService;
    private final IRpmProjectWorkflowCoordinator projectWorkflowCoordinator;
    private final RpmProjectStatusLogService projectStatusLogService;
    private final RpmProjectApprovalMapper projectApprovalMapper;
    private final RpmProjectApplyMapper projectApplyMapper;
    private final RpmBudgetExecutionMapper budgetExecutionMapper;
    private final RpmProjectBudgetMapper projectBudgetMapper;
    private final RpmProjectBudgetItemMapper projectBudgetItemMapper;
    private final RpmProjectClosureMapper projectClosureMapper;
    private final RpmProjectClosureRequestMapper projectClosureRequestMapper;
    private final RpmProjectChangeMapper projectChangeMapper;
    private final RpmProjectStatusRequestMapper projectStatusRequestMapper;
    private final RpmProjectAcceptanceMapper projectAcceptanceMapper;
    private final RpmAchievementMapper achievementMapper;
    private final RpmProjectMilestoneMapper milestoneMapper;
    private final RpmProjectMemberMapper projectMemberMapper;
    private final RpmProjectFileMapper projectFileMapper;
    private final RpmProjectDocTypeMapper projectDocTypeMapper;
    private final IRpmApplyValidationService applyValidationService;
    private final RpmSlaveTransactionHelper slaveTransactionHelper;
    private final RpmHistoricalArchiveSupplementSessionStore supplementSessionStore;
    private final RpmSysUserDeptMasterHelper sysUserDeptMasterHelper;
    private final RpmProjectSpecialExtSupport specialExtSupport;
    private final RpmApplyFormDataQualitySupport applyFormDataQualitySupport;
    private final RpmProjectWorkflowDeletion workflowDeletion;

    @Override
    public RpmProjectVo queryById(Long projectId) {
        RpmProjectVo vo = baseMapper.selectVoById(projectId);
        if (vo == null) {
            return null;
        }
        assertPersonalDraftAccessible(toProjectStub(vo));
        RpmProjectApply pa = projectApplyMapper.selectOne(
            Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getProjectId, projectId));
        if (pa != null) {
            vo.setPlanId(pa.getPlanId());
        }
        vo.setMemberList(loadMemberVos(projectId));
        fillProjectOperationFlags(vo);
        specialExtSupport.fillVo(vo);
        return vo;
    }

    @Override
    public RpmProject queryForApplyCheck(Long projectId) {
        ensureProjectWriteAffiliated(projectId);
        RpmProject project = baseMapper.selectById(projectId);
        if (project == null) throw RpmApprovalErrorMessages.projectNotFound();
        return project;
    }

    @Override
    public RpmProjectManageOverviewVo getManageOverview(Long projectId) {
        RpmProject project = baseMapper.selectById(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(project);
        RpmProjectManageOverviewVo vo = new RpmProjectManageOverviewVo();
        vo.setProjectId(projectId);

        long milestoneCount = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery().eq(RpmProjectMilestone::getProjectId, projectId));
        long milestoneCompletedCount = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery()
                .eq(RpmProjectMilestone::getProjectId, projectId)
                .eq(RpmProjectMilestone::getMilestoneStatus, "2"));
        vo.setMilestoneCount(milestoneCount);
        vo.setMilestoneCompletedCount(milestoneCompletedCount);

        List<RpmBudgetExecution> executions = budgetExecutionMapper.selectList(
            Wrappers.<RpmBudgetExecution>lambdaQuery().eq(RpmBudgetExecution::getProjectId, projectId));
        vo.setBudgetExecutionCount((long) executions.size());
        BigDecimal execTotal = BigDecimal.ZERO;
        for (RpmBudgetExecution execution : executions) {
            if (execution.getAmount() != null) {
                execTotal = execTotal.add(execution.getAmount());
            }
        }
        vo.setBudgetExecutionTotalAmount(execTotal);

        long achievementCount = achievementMapper.selectCount(
            Wrappers.<RpmAchievement>lambdaQuery().eq(RpmAchievement::getProjectId, projectId));
        vo.setAchievementCount(achievementCount);
        return vo;
    }

    @Override
    public Map<Long, RpmProjectManageOverviewVo> getManageOverviewBatch(Collection<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return Map.of();
        }
        if (projectIds.size() > MANAGE_OVERVIEW_BATCH_MAX) {
            throw RpmProjectLifecycleErrorMessages.overviewBatchLimit(MANAGE_OVERVIEW_BATCH_MAX);
        }
        List<RpmProject> projects = baseMapper.selectByIds(projectIds);
        if (projects == null || projects.isEmpty()) {
            return Map.of();
        }
        List<Long> validProjectIds = projects.stream()
            .filter(RpmProjectServiceImpl::isPersonalDraftAccessible)
            .map(RpmProject::getProjectId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (validProjectIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, RpmProjectManageOverviewVo> result = new HashMap<>(validProjectIds.size());
        for (Long projectId : validProjectIds) {
            RpmProjectManageOverviewVo vo = new RpmProjectManageOverviewVo();
            vo.setProjectId(projectId);
            vo.setMilestoneCount(0L);
            vo.setMilestoneCompletedCount(0L);
            vo.setBudgetExecutionCount(0L);
            vo.setBudgetExecutionTotalAmount(BigDecimal.ZERO);
            vo.setAchievementCount(0L);
            result.put(projectId, vo);
        }

        List<RpmProjectMilestone> milestones = milestoneMapper.selectList(
            Wrappers.<RpmProjectMilestone>lambdaQuery().in(RpmProjectMilestone::getProjectId, validProjectIds));
        for (RpmProjectMilestone milestone : milestones) {
            RpmProjectManageOverviewVo vo = result.get(milestone.getProjectId());
            if (vo == null) {
                continue;
            }
            vo.setMilestoneCount((vo.getMilestoneCount() == null ? 0L : vo.getMilestoneCount()) + 1);
            if ("2".equals(milestone.getMilestoneStatus())) {
                vo.setMilestoneCompletedCount((vo.getMilestoneCompletedCount() == null ? 0L : vo.getMilestoneCompletedCount()) + 1);
            }
        }

        List<RpmBudgetExecution> executions = budgetExecutionMapper.selectList(
            Wrappers.<RpmBudgetExecution>lambdaQuery().in(RpmBudgetExecution::getProjectId, validProjectIds));
        for (RpmBudgetExecution execution : executions) {
            RpmProjectManageOverviewVo vo = result.get(execution.getProjectId());
            if (vo == null) {
                continue;
            }
            vo.setBudgetExecutionCount((vo.getBudgetExecutionCount() == null ? 0L : vo.getBudgetExecutionCount()) + 1);
            BigDecimal current = vo.getBudgetExecutionTotalAmount() == null ? BigDecimal.ZERO : vo.getBudgetExecutionTotalAmount();
            vo.setBudgetExecutionTotalAmount(current.add(execution.getAmount() == null ? BigDecimal.ZERO : execution.getAmount()));
        }

        List<RpmAchievement> achievements = achievementMapper.selectList(
            Wrappers.<RpmAchievement>lambdaQuery().in(RpmAchievement::getProjectId, validProjectIds));
        for (RpmAchievement achievement : achievements) {
            RpmProjectManageOverviewVo vo = result.get(achievement.getProjectId());
            if (vo == null) {
                continue;
            }
            vo.setAchievementCount((vo.getAchievementCount() == null ? 0L : vo.getAchievementCount()) + 1);
        }

        return result;
    }

    @Override
    public List<RpmProjectStatusLogVo> listProjectStatusLogs(RpmProjectTraceQueryBo bo) {
        return projectTraceService.listProjectStatusLogs(bo);
    }

    @Override
    public void exportProjectStatusLogs(RpmProjectTraceQueryBo bo, HttpServletResponse response) {
        projectExportService.exportProjectStatusLogs(bo, response);
    }

    @Override
    public List<RpmProjectProcessTraceVo> listProcessTrace(RpmProjectTraceQueryBo bo) {
        return projectTraceService.listProcessTrace(bo);
    }

    @Override
    public void exportProcessTrace(RpmProjectTraceQueryBo bo, HttpServletResponse response) {
        projectExportService.exportProcessTrace(bo, response);
    }

    @Override
    public TableDataInfo<RpmProjectVo> queryPageList(RpmProjectQueryBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<RpmProject> lqw = buildQueryWrapper(bo);
        Page<RpmProjectVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        List<RpmProjectVo> rows = page.getRecords();
        if (rows != null && !rows.isEmpty()) {
            for (RpmProjectVo vo : rows) {
                fillProjectOperationFlags(vo);
            }
        }
        return TableDataInfo.build(page);
    }

    @Override
    public List<RpmProjectVo> queryList(RpmProjectQueryBo bo) {
        return baseMapper.selectVoList(buildQueryWrapper(bo));
    }

    @Override
    public long countQueryList(RpmProjectQueryBo bo) {
        return baseMapper.selectCount(buildQueryWrapper(bo));
    }

    @Override
    public void exportProjectList(RpmProjectQueryBo bo, HttpServletResponse response) {
        projectExportService.exportProjectList(bo, response);
    }

    /**
     * 写命令白名单映射，见 {@link RpmProjectCommandMapper}。
     */
    private static RpmProject projectFromBo(RpmProjectSaveBo bo) {
        return RpmProjectCommandMapper.toEntity(bo);
    }

    private LambdaQueryWrapper<RpmProject> buildQueryWrapper(RpmProjectQueryBo bo) {
        LambdaQueryWrapper<RpmProject> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getProjectNo()), RpmProject::getProjectNo, bo.getProjectNo());
        lqw.like(StringUtils.isNotBlank(bo.getProjectName()), RpmProject::getProjectName, bo.getProjectName());
        lqw.eq(StringUtils.isNotBlank(bo.getApplyStatusEq()), RpmProject::getApplyStatus, bo.getApplyStatusEq());
        lqw.ne(StringUtils.isNotBlank(bo.getApplyStatusNe()), RpmProject::getApplyStatus, bo.getApplyStatusNe());
        lqw.eq(StringUtils.isNotBlank(bo.getProjectCategory()), RpmProject::getProjectCategory, bo.getProjectCategory());
        if (StringUtils.isNotBlank(bo.getProjectKind())) {
            if (RpmProjectKind.STANDARD.equals(RpmProjectKind.normalize(bo.getProjectKind()))) {
                lqw.and(w -> w.eq(RpmProject::getProjectKind, RpmProjectKind.STANDARD)
                    .or().isNull(RpmProject::getProjectKind)
                    .or().eq(RpmProject::getProjectKind, ""));
            } else {
                lqw.eq(RpmProject::getProjectKind, RpmProjectKind.normalize(bo.getProjectKind()));
            }
        }
        lqw.eq(StringUtils.isNotBlank(bo.getSubjectAttribute()), RpmProject::getSubjectAttribute, bo.getSubjectAttribute());
        lqw.eq(bo.getUndertakingDeptId() != null, RpmProject::getUndertakingDeptId, bo.getUndertakingDeptId());
        lqw.eq(bo.getLeaderUserId() != null, RpmProject::getLeaderUserId, bo.getLeaderUserId());
        lqw.eq(StringUtils.isNotBlank(bo.getEntrySourceEq()), RpmProject::getEntrySource, bo.getEntrySourceEq());
        // 默认排除历史补录草稿（HISTORICAL_DRAFT），与列表/导出口径保持一致；
        // 调用方显式传 false 时才纳入。避免「列表看不到、导出却能看到」的数据分叉。
        if (bo.getExcludeHistoricalDraft() == null) {
            bo.setExcludeHistoricalDraft(true);
        }
        if (Boolean.TRUE.equals(bo.getExcludeHistoricalDraft())) {
            lqw.ne(RpmProject::getProjectStatus, RpmHistoricalArchiveConstants.STATUS_HISTORICAL_DRAFT);
        }
        // 个人申报草稿仅申报人（applicantUserId / createBy）可见；科研管理员/超管不受限
        appendPersonalDraftVisibilityFilter(lqw);
        lqw.ge(bo.getApprovePassTimeBegin() != null, RpmProject::getApprovePassTime, bo.getApprovePassTimeBegin());
        lqw.le(bo.getApprovePassTimeEnd() != null, RpmProject::getApprovePassTime, bo.getApprovePassTimeEnd());
        if (StringUtils.isNotBlank(bo.getProjectStatusIn())) {
            List<String> inList = java.util.Arrays.stream(bo.getProjectStatusIn().split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .toList();
            if (!inList.isEmpty()) {
                lqw.in(RpmProject::getProjectStatus, inList);
            }
            lqw.orderByDesc(RpmProject::getApprovePassTime);
            lqw.orderByDesc(RpmProject::getCreateTime);
        } else {
            lqw.eq(StringUtils.isNotBlank(bo.getProjectStatusEq()), RpmProject::getProjectStatus, bo.getProjectStatusEq());
            lqw.notIn(StringUtils.isBlank(bo.getProjectStatusEq()), RpmProject::getProjectStatus, RpmProjectStatus.CLOSED, RpmProjectStatus.ARCHIVED);
            lqw.orderByDesc(RpmProject::getCreateTime);
        }
        return lqw;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(RpmProjectSaveBo bo) {
        RpmProject add = projectFromBo(bo);
        String planPurpose = null;
        if (bo.getPlanId() != null) {
            RpmApplyPlan plan = applyPlanMapper.selectById(bo.getPlanId());
            if (plan != null) {
                planPurpose = plan.getPlanPurpose();
            }
        }
        add.setProjectKind(RpmProjectCategoryPolicy.lockKindOnInsert(add.getProjectKind(), planPurpose));
        if (RpmProjectKind.isSpecial(add.getProjectKind())) {
            add.setProjectCategory(RpmProjectCategoryPolicy.CATEGORY_O);
        }
        normalizeDraftApplyFields(add);
        validEntityBeforeSave(add, true);
        // 安全：归属字段（数据权限过滤列）必须真实存在且一致，防伪造 leaderUserId/undertakingDeptId 污染归属与统计
        validateLeaderAndDept(add.getLeaderUserId(), add.getUndertakingDeptId());
        add.setApplyStatus(APPLY_DRAFT);
        if (StringUtils.isBlank(add.getProjectStatus())) {
            add.setProjectStatus(RpmProjectStatus.PREPARING);
        }
        if (add.getTotalBudgetAmount() == null) {
            add.setTotalBudgetAmount(java.math.BigDecimal.ZERO);
        }
        if (StringUtils.isBlank(add.getEntrySource())) {
            add.setEntrySource(RpmHistoricalArchiveConstants.ENTRY_SOURCE_SYSTEM);
        }
        // 禁止客户端伪造 createBy/createDept/申报人；交由 MetaObjectHandler 与当前登录人注入
        add.setCreateBy(null);
        add.setCreateDept(null);
        add.setCreateTime(null);
        add.setUpdateBy(null);
        add.setUpdateTime(null);
        add.setApplicantUserId(LoginHelper.getUserId());
        if (StringUtils.isBlank(add.getApplicantName())) {
            LoginUser loginUser = LoginHelper.getLoginUser();
            if (loginUser != null) {
                add.setApplicantName(loginUser.getNickname());
            }
        }
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setProjectId(add.getProjectId());
            saveOrUpdateProjectApply(bo.getProjectId(), bo.getPlanId());
            saveProjectMembers(bo.getProjectId(), bo.getMemberList());
            persistPartnerDeptIds(add.getProjectId(), add.getCreateDept(), add.getUndertakingDeptId(), bo.getMemberList());
            specialExtSupport.saveExt(add.getProjectId(), add.getProjectKind(), bo.getOpenExt(), bo.getCoopExt());
        }
        return flag;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(RpmProjectSaveBo bo) {
        RpmProject exist = baseMapper.selectByIdForUpdate(bo.getProjectId());
        if (exist == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(exist);
        assertEditable(exist);
        assertProjectOperator(exist);
        RpmProject update = projectFromBo(bo);
        if (APPLY_DRAFT.equals(exist.getApplyStatus())) {
            // 部分更新时前端可能不传负责人/部门；先回填再 normalize，避免被写成当前登录人
            if (update.getLeaderUserId() == null) {
                update.setLeaderUserId(exist.getLeaderUserId());
            }
            if (update.getUndertakingDeptId() == null) {
                update.setUndertakingDeptId(exist.getUndertakingDeptId());
            }
            if (StringUtils.isBlank(update.getProjectName())) {
                update.setProjectName(exist.getProjectName());
            }
            if (StringUtils.isBlank(update.getProjectCategory())) {
                update.setProjectCategory(exist.getProjectCategory());
            }
            if (StringUtils.isBlank(update.getProjectKind())) {
                update.setProjectKind(exist.getProjectKind());
            }
            normalizeDraftApplyFields(update);
        } else if (StringUtils.isBlank(update.getProjectKind())) {
            update.setProjectKind(exist.getProjectKind());
        }
        validEntityBeforeSave(update, false);
        validateLeaderAndDept(update.getLeaderUserId(), update.getUndertakingDeptId());
        update.setApplyStatus(exist.getApplyStatus());
        update.setProjectStatus(exist.getProjectStatus());
        update.setPreApplyTime(exist.getPreApplyTime());
        update.setFormalApplyTime(exist.getFormalApplyTime());
        update.setApprovePassTime(exist.getApprovePassTime());
        update.setFlowInstanceId(exist.getFlowInstanceId());
        update.setProjectNo(exist.getProjectNo());
        // 审计/归档字段不可由请求体回写（全局 updateStrategy=NOT_NULL 下非空即覆盖）
        update.setCreateBy(exist.getCreateBy());
        update.setCreateTime(exist.getCreateTime());
        update.setCreateDept(exist.getCreateDept());
        update.setApplicantUserId(exist.getApplicantUserId() != null ? exist.getApplicantUserId() : LoginHelper.getUserId());
        update.setApplicantName(StringUtils.blankToDefault(exist.getApplicantName(), update.getApplicantName()));
        update.setEntrySource(exist.getEntrySource());
        update.setArchiveConfirmTime(exist.getArchiveConfirmTime());
        update.setArchiveConfirmBy(exist.getArchiveConfirmBy());
        update.setProjectKind(exist.getProjectKind());
        boolean ok = baseMapper.updateById(update) > 0;
        if (ok) {
            if (bo.getPlanId() != null) {
                saveOrUpdateProjectApply(bo.getProjectId(), bo.getPlanId());
            }
            saveProjectMembers(bo.getProjectId(), bo.getMemberList());
            persistPartnerDeptIds(bo.getProjectId(), exist.getCreateDept(), update.getUndertakingDeptId(), bo.getMemberList());
            specialExtSupport.saveExt(bo.getProjectId(), exist.getProjectKind(), bo.getOpenExt(), bo.getCoopExt());
            RpmProject fresh = baseMapper.selectById(bo.getProjectId());
            if (fresh != null) {
                syncProjectLinkedDataScopeFields(fresh);
                applyFormDataQualitySupport.recordRevisions(fresh);
            }
        }
        return ok;
    }

    @Override
    public void refreshChildDataScopeForProject(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p != null) {
            syncProjectLinkedDataScopeFields(p);
        }
    }

    /**
     * 项目承担部门/负责人变更后，同步子表冗余字段，保证与 {@link RpmProjectMapper} 数据权限口径一致。
     */
    private void syncProjectLinkedDataScopeFields(RpmProject project) {
        if (project == null || project.getProjectId() == null) {
            return;
        }
        Long projectId = project.getProjectId();
        Long deptId = project.getUndertakingDeptId();
        Long leaderId = project.getLeaderUserId();
        projectBudgetMapper.update(null, Wrappers.<RpmProjectBudget>lambdaUpdate()
            .set(RpmProjectBudget::getUndertakingDeptId, deptId)
            .set(RpmProjectBudget::getLeaderUserId, leaderId)
            .eq(RpmProjectBudget::getProjectId, projectId));
        List<RpmProjectBudget> budgets = projectBudgetMapper.selectList(
            Wrappers.<RpmProjectBudget>lambdaQuery().eq(RpmProjectBudget::getProjectId, projectId));
        if (!budgets.isEmpty()) {
            List<Long> budgetIds = budgets.stream().map(RpmProjectBudget::getBudgetId).filter(java.util.Objects::nonNull).toList();
            if (!budgetIds.isEmpty()) {
                projectBudgetItemMapper.update(null, Wrappers.<RpmProjectBudgetItem>lambdaUpdate()
                    .set(RpmProjectBudgetItem::getUndertakingDeptId, deptId)
                    .set(RpmProjectBudgetItem::getLeaderUserId, leaderId)
                    .in(RpmProjectBudgetItem::getBudgetId, budgetIds));
            }
        }
        budgetExecutionMapper.update(null, Wrappers.<RpmBudgetExecution>lambdaUpdate()
            .set(RpmBudgetExecution::getUndertakingDeptId, deptId)
            .set(RpmBudgetExecution::getLeaderUserId, leaderId)
            .eq(RpmBudgetExecution::getProjectId, projectId));
        projectClosureMapper.update(null, Wrappers.<RpmProjectClosure>lambdaUpdate()
            .set(RpmProjectClosure::getUndertakingDeptId, deptId)
            .set(RpmProjectClosure::getLeaderUserId, leaderId)
            .eq(RpmProjectClosure::getProjectId, projectId));
        projectChangeMapper.update(null, Wrappers.<RpmProjectChange>lambdaUpdate()
            .set(RpmProjectChange::getUndertakingDeptId, deptId)
            .set(RpmProjectChange::getLeaderUserId, leaderId)
            .eq(RpmProjectChange::getProjectId, projectId));
        projectStatusRequestMapper.update(null, Wrappers.<RpmProjectStatusRequest>lambdaUpdate()
            .set(RpmProjectStatusRequest::getUndertakingDeptId, deptId)
            .set(RpmProjectStatusRequest::getLeaderUserId, leaderId)
            .eq(RpmProjectStatusRequest::getProjectId, projectId));
        projectApprovalMapper.update(null, Wrappers.<RpmProjectApproval>lambdaUpdate()
            .set(RpmProjectApproval::getUndertakingDeptId, deptId)
            .set(RpmProjectApproval::getLeaderUserId, leaderId)
            .eq(RpmProjectApproval::getProjectId, projectId));
    }

    private void saveProjectMembers(Long projectId, List<RpmProjectMemberBo> members) {
        projectMemberMapper.delete(Wrappers.<RpmProjectMember>lambdaQuery()
            .eq(RpmProjectMember::getProjectId, projectId)
            .eq(RpmProjectMember::getMemberRole, MEMBER_ROLE_DECL));
        if (members == null || members.isEmpty()) {
            return;
        }
        int sort = 0;
        for (RpmProjectMemberBo row : members) {
            if (isMemberRowEmpty(row)) {
                continue;
            }
            if (row.getDeptId() != null && !sysUserDeptMasterHelper.deptExists(row.getDeptId())) {
                throw RpmProjectLifecycleErrorMessages.memberDeptNotFound();
            }
            RpmProjectMember e = new RpmProjectMember();
            e.setProjectId(projectId);
            e.setMemberName(StringUtils.trim(row.getName()));
            e.setGender(StringUtils.trim(row.getGender()));
            e.setAge(row.getAge());
            e.setEducation(StringUtils.trim(row.getEducation()));
            e.setMajor(StringUtils.trim(row.getMajor()));
            e.setMemberTitle(StringUtils.trim(row.getTitle()));
            e.setMemberPosition(StringUtils.trim(row.getPosition()));
            e.setProjectRole(StringUtils.trim(row.getProjectRole()));
            e.setDeptId(row.getDeptId());
            e.setMemberRole(MEMBER_ROLE_DECL);
            e.setSortOrder(sort++);
            projectMemberMapper.insert(e);
        }
    }

    private void persistPartnerDeptIds(Long projectId, Long applicantDeptId, Long undertakingDeptId,
                                       List<RpmProjectMemberBo> members) {
        if (projectId == null) {
            return;
        }
        Long homeDept = applicantDeptId != null ? applicantDeptId : LoginHelper.getDeptId();
        String csv = RpmProjectPartnerDeptIds.join(homeDept, undertakingDeptId, members);
        baseMapper.update(null, Wrappers.<RpmProject>lambdaUpdate()
            .set(RpmProject::getPartnerDeptIds, csv)
            .eq(RpmProject::getProjectId, projectId));
    }

    private boolean isMemberRowEmpty(RpmProjectMemberBo row) {
        if (row == null) {
            return true;
        }
        if (row.getAge() != null || row.getDeptId() != null) {
            return false;
        }
        return StringUtils.isBlank(row.getName())
            && StringUtils.isBlank(row.getGender())
            && StringUtils.isBlank(row.getEducation())
            && StringUtils.isBlank(row.getMajor())
            && StringUtils.isBlank(row.getTitle())
            && StringUtils.isBlank(row.getPosition())
            && StringUtils.isBlank(row.getProjectRole());
    }

    private List<RpmProjectMemberVo> loadMemberVos(Long projectId) {
        List<RpmProjectMember> list = projectMemberMapper.selectList(
            Wrappers.<RpmProjectMember>lambdaQuery()
                .eq(RpmProjectMember::getProjectId, projectId)
                .eq(RpmProjectMember::getMemberRole, MEMBER_ROLE_DECL)
                .orderByAsc(RpmProjectMember::getSortOrder)
                .orderByAsc(RpmProjectMember::getMemberId));
        List<Long> deptIds = list.stream().map(RpmProjectMember::getDeptId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> deptNames = sysUserDeptMasterHelper.mapDeptNames(deptIds);
        List<RpmProjectMemberVo> vos = new ArrayList<>();
        for (RpmProjectMember m : list) {
            RpmProjectMemberVo v = new RpmProjectMemberVo();
            v.setMemberId(m.getMemberId());
            v.setName(m.getMemberName());
            v.setGender(m.getGender());
            v.setAge(m.getAge());
            v.setEducation(m.getEducation());
            v.setMajor(m.getMajor());
            v.setTitle(m.getMemberTitle());
            v.setPosition(m.getMemberPosition());
            v.setProjectRole(m.getProjectRole());
            v.setDeptId(m.getDeptId());
            v.setDeptName(m.getDeptId() == null ? null : deptNames.get(m.getDeptId()));
            vos.add(v);
        }
        return vos;
    }

    /**
     * 结题申请操作者校验：超管、科研管理员、部门负责人；或项目负责人/创建人（科研专员多为创建人）
     */
    private void assertClosureSubmitOperator(RpmProject p) {
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && (roles.contains("rpm_admin") || roles.contains("rpm_manager"))) {
            return;
        }
        Long uid = loginUser.getUserId();
        if (Objects.equals(uid, p.getLeaderUserId()) || Objects.equals(uid, p.getCreateBy())) {
            return;
        }
        throw RpmProjectLifecycleErrorMessages.closureSubmitterForbidden();
    }

    /**
     * 正式申报前必传材料：申报表（申报附件）+ 任务书 + 实施方案；
     * 类型须在租户下已配置且各至少上传 1 个附件。历史 {@code APPLY_REPORT} 可整包替代。
     */
    private void assertFormalApplyRequiredProjectFiles(Long projectId, RpmProject p) {
        applyMaterialSupport.assertFormal(p);
    }

    private void assertClosureRequiredProjectFiles(Long projectId, RpmProject p) {
        String tenantId = StringUtils.blankToDefault(p.getTenantId(), "000000");
        List<RpmProjectDocType> types = projectDocTypeMapper.selectList(
            Wrappers.<RpmProjectDocType>lambdaQuery()
                .eq(RpmProjectDocType::getTenantId, tenantId)
                .in(RpmProjectDocType::getTypeCode, CLOSURE_REQUIRED_DOC_TYPE_CODES)
                .eq(RpmProjectDocType::getStatus, "0"));
        Map<String, RpmProjectDocType> byCode = new HashMap<>(types.size());
        for (RpmProjectDocType t : types) {
            byCode.putIfAbsent(t.getTypeCode(), t);
        }
        for (String code : CLOSURE_REQUIRED_DOC_TYPE_CODES) {
            if (!byCode.containsKey(code)) {
                throw RpmProjectLifecycleErrorMessages.closureDocTypeMissing(code);
            }
        }
        List<String> missing = new ArrayList<>(CLOSURE_REQUIRED_DOC_TYPE_CODES.size());
        for (String code : CLOSURE_REQUIRED_DOC_TYPE_CODES) {
            RpmProjectDocType dt = byCode.get(code);
            long n = projectFileMapper.selectCount(
                Wrappers.<RpmProjectFile>lambdaQuery()
                    .eq(RpmProjectFile::getProjectId, projectId)
                    .eq(RpmProjectFile::getDocTypeId, dt.getDocTypeId()));
            if (n == 0) {
                missing.add(StringUtils.blankToDefault(dt.getTypeName(), code));
            }
        }
        if (!missing.isEmpty()) {
            throw RpmProjectLifecycleErrorMessages.closureFilesMissing(String.join("、", missing));
        }
    }

    /** 已完结/结题/归档：禁止申报与在研业务写入 */
    private static final Set<String> TERMINAL_FOR_BUSINESS_WRITE_STATUSES = RpmProjectStatus.TERMINAL_FOR_BUSINESS_WRITE;

    private static boolean isTerminalForBusinessWrite(String projectStatus) {
        return RpmProjectStatus.isTerminalForBusinessWrite(projectStatus);
    }

    /**
     * 允许查询在研模块列表/详情的项目状态（含结题归档后只读，及暂停/待验收）；
     * 含筹备、立项审批中(待审批)、变更审批中，与各模块项目下拉及「待审批」口径统一。
     */
    private static boolean allowsInResearchBusinessRead(String projectStatus) {
        return RpmProjectStatus.allowsInResearchBusinessRead(projectStatus);
    }

    @Override
    public List<Long> listProjectIdsForInResearchModuleRead() {
        return baseMapper.selectVoList(Wrappers.<RpmProject>lambdaQuery()
                .in(RpmProject::getProjectStatus, IN_RESEARCH_BUSINESS_READ_STATUSES))
            .stream()
            .map(RpmProjectVo::getProjectId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }

    @Override
    public List<Long> listProjectIdsForOngoingBusinessRead() {
        return baseMapper.selectVoList(Wrappers.<RpmProject>lambdaQuery()
                .notIn(RpmProject::getProjectStatus, TERMINAL_FOR_BUSINESS_WRITE_STATUSES))
            .stream()
            .map(RpmProjectVo::getProjectId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
    }

    /**
     * 正式申报之后不允许随意改关键业务字段（后续可接审批回退）
     */
    private void assertEditable(RpmProject exist) {
        if (isTerminalForBusinessWrite(exist.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.infoWriteCompleted();
        }
        if (APPLY_FORMAL.equals(exist.getApplyStatus())) {
            throw RpmProjectLifecycleErrorMessages.infoWriteFormal();
        }
    }

    /**
     * 个人申报草稿仅创建人或项目负责人可看/改；部门负责人不可窥探他人草稿；科研管理员与超管例外。
     */
    private void assertPersonalDraftAccessible(RpmProject project) {
        if (project == null || !APPLY_DRAFT.equals(project.getApplyStatus()) || isHistoricalDraft(project)) {
            return;
        }
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        if (!isPersonalDraftAccessible(project)) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
    }

    /** 列表/批量场景：不可见草稿静默排除（不抛错）。 */
    private static boolean isPersonalDraftAccessible(RpmProject project) {
        if (project == null || !APPLY_DRAFT.equals(project.getApplyStatus())) {
            return true;
        }
        if (isHistoricalDraftState(project)) {
            return true;
        }
        if (LoginHelper.isSuperAdmin()) {
            return true;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return false;
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && roles.contains("rpm_admin")) {
            return true;
        }
        Long uid = loginUser.getUserId();
        return uid != null && (Objects.equals(uid, project.getApplicantUserId())
            || Objects.equals(uid, project.getCreateBy()));
    }

    /**
     * 是否可编辑/申报该项目：项目负责人、项目创建人、申报人可操作；
     * 科研管理员（rpm_admin）与超管不受限。部门负责人仅在自己为上述角色之一时可操作，
     * 其审批权由立项/变更/结题审批流独立承载，不在此处放行。
     */
    private static boolean isProjectOperatorEditable(RpmProject project) {
        if (project == null) {
            return false;
        }
        if (LoginHelper.isSuperAdmin()) {
            return true;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return false;
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && roles.contains("rpm_admin")) {
            return true;
        }
        Long uid = loginUser.getUserId();
        return uid != null && (Objects.equals(uid, project.getCreateBy())
            || Objects.equals(uid, project.getLeaderUserId())
            || Objects.equals(uid, project.getApplicantUserId()));
    }

    /** 修改/申报等写操作的业务级归属校验：非负责人/创建人/申报人调用时抛异常。 */
    private void assertProjectOperator(RpmProject project) {
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        if (!isProjectOperatorEditable(project)) {
            throw RpmProjectLifecycleErrorMessages.projectOperatorForbidden();
        }
    }

    static void fillProjectOperationFlags(RpmProjectVo vo) {
        RpmProject project = toProjectStub(vo);
        boolean operator = isProjectOperatorEditable(project);
        vo.setEditable(operator);
        vo.setDeletable(operator && isPersonalDraftAccessible(project));
    }

    private static RpmProject toProjectStub(RpmProjectVo vo) {
        RpmProject stub = new RpmProject();
        stub.setProjectId(vo.getProjectId());
        stub.setApplyStatus(vo.getApplyStatus());
        stub.setProjectStatus(vo.getProjectStatus());
        stub.setLeaderUserId(vo.getLeaderUserId());
        stub.setApplicantUserId(vo.getApplicantUserId());
        stub.setCreateBy(vo.getCreateBy());
        stub.setEntrySource(vo.getEntrySource());
        return stub;
    }

    private void appendPersonalDraftVisibilityFilter(LambdaQueryWrapper<RpmProject> lqw) {
        if (!LoginHelper.isLogin() || LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return;
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && roles.contains("rpm_admin")) {
            return;
        }
        Long uid = loginUser.getUserId();
        lqw.and(w -> w
            .ne(RpmProject::getApplyStatus, APPLY_DRAFT)
            .or(o -> o.eq(RpmProject::getApplyStatus, APPLY_DRAFT)
                .and(a -> a.eq(RpmProject::getApplicantUserId, uid)
                    .or()
                    .eq(RpmProject::getCreateBy, uid))));
    }

    private void validEntityBeforeSave(RpmProject entity, boolean isInsert) {
        if (StringUtils.isNotBlank(entity.getProjectKind()) && !RpmProjectKind.isKnown(entity.getProjectKind())) {
            throw RpmProjectLifecycleErrorMessages.projectKindInvalid();
        }
        entity.setProjectKind(RpmProjectCategoryPolicy.defaultKind(entity.getProjectKind()));
        if (StringUtils.isNotBlank(entity.getProjectCategory())) {
            String c = entity.getProjectCategory().toUpperCase();
            if (!c.equals("A") && !c.equals("B") && !c.equals("C") && !c.equals("O")) {
                throw RpmProjectLifecycleErrorMessages.projectCategoryInvalid();
            }
            entity.setProjectCategory(c);
        }
        if (isInsert) {
            RpmProjectCategoryPolicy.assertNewStandardApplyCategory(
                entity.getProjectCategory(), entity.getProjectKind(), entity.getEntrySource());
        }
    }

    /**
     * 归属字段防伪造校验：负责人/承担部门必须真实存在且负责人归属该部门（主组织或 sys_user_dept 多组织）。
     * leaderUserId/undertakingDeptId 是 @DataPermission 过滤列，伪造可污染数据可见性与统计。
     */
    private void validateLeaderAndDept(Long leaderUserId, Long undertakingDeptId) {
        if (leaderUserId != null && !sysUserDeptMasterHelper.userExists(leaderUserId)) {
            throw RpmProjectLifecycleErrorMessages.leaderNotFound();
        }
        if (undertakingDeptId != null && !sysUserDeptMasterHelper.deptExists(undertakingDeptId)) {
            throw RpmProjectLifecycleErrorMessages.undertakingDeptNotFound();
        }
        if (leaderUserId != null && undertakingDeptId != null
            && !sysUserDeptMasterHelper.userInDept(leaderUserId, undertakingDeptId)) {
            throw RpmProjectLifecycleErrorMessages.leaderDeptMismatch();
        }
    }

    /**
     * 草稿保存：库表 NOT NULL 列在业务未填时写入占位，避免阻断「先存草稿、后补全」。
     * 提交预/正式申报时仍走 {@link org.dromara.rpm.service.IRpmApplyValidationService} 规则校验。
     */
    private void normalizeDraftApplyFields(RpmProject entity) {
        if (StringUtils.isBlank(entity.getProjectName())) {
            entity.setProjectName("未命名草稿");
        }
        entity.setProjectKind(RpmProjectCategoryPolicy.defaultKind(entity.getProjectKind()));
        if (StringUtils.isBlank(entity.getProjectCategory())) {
            entity.setProjectCategory(RpmProjectCategoryPolicy.defaultCategoryForKind(entity.getProjectKind(), null));
        } else if (RpmProjectKind.isSpecial(entity.getProjectKind())) {
            entity.setProjectCategory(RpmProjectCategoryPolicy.CATEGORY_O);
        }
        if (entity.getLeaderUserId() == null) {
            entity.setLeaderUserId(LoginHelper.getUserId());
        }
        if (entity.getUndertakingDeptId() == null) {
            entity.setUndertakingDeptId(LoginHelper.getDeptId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteByIds(Collection<Long> ids) {
        return deleteProjects(ids, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteHistoricalDraftByIds(Collection<Long> ids) {
        return deleteProjects(ids, true);
    }

    private boolean deleteProjects(Collection<Long> ids, boolean historicalDraftOnly) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(Objects::isNull)) {
            throw RpmProjectLifecycleErrorMessages.deleteForbidden();
        }
        List<Long> lockOrder = ids.stream().distinct().sorted().toList();
        List<RpmProject> projects = new ArrayList<>(lockOrder.size());
        // 同一批次先锁定并校验全部项目，再记录流程清理和执行逻辑删除。
        for (Long id : lockOrder) {
            RpmProject project = baseMapper.selectByIdForUpdate(id);
            if (project == null || !isProjectOperatorEditable(project) || !isPersonalDraftAccessible(project)) {
                throw RpmProjectLifecycleErrorMessages.deleteForbidden();
            }
            if (historicalDraftOnly && !isHistoricalDraft(project)) {
                throw RpmHistoricalArchiveErrorMessages.deleteForbidden();
            }
            projects.add(project);
        }
        projects.forEach(workflowDeletion::enqueue);
        if (baseMapper.deleteByIds(lockOrder) != lockOrder.size()) {
            throw RpmProjectLifecycleErrorMessages.deleteForbidden();
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitPreApply(Long projectId) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(p);
        if (isTerminalForBusinessWrite(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.preApplyCompleted();
        }
        if (!APPLY_DRAFT.equals(p.getApplyStatus())) {
            throw RpmProjectLifecycleErrorMessages.preApplyDraftOnly();
        }
        specialExtSupport.assertRequiredOnSubmit(projectId, p.getProjectKind());
        RpmProjectApply pa = applyValidationService.validatePreApply(p);
        String before = p.getApplyStatus();
        p.setApplyStatus(APPLY_PRE);
        p.setPreApplyTime(new Date());
        try {
            projectWorkflowCoordinator.startPreApplyFlow(p);
        } catch (Exception ex) {
            log.warn("预申报 Outbox 登记失败，将回滚预申报事务: projectId={}, error={}", projectId, ex.getMessage());
            throw RpmProjectLifecycleErrorMessages.preApplyFlowStartFailed();
        }
        baseMapper.updateById(p);
        projectStatusLogService.save(
            p, "APPLY_STATUS", "apply_status", before, APPLY_PRE,
            "提交预申报，进入预申报审批", LoginHelper.getUserId(), new Date());
        touchProjectApply(pa, APPLY_PRE);
        correctionService.markResubmitted(projectId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitFormalApply(Long projectId) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.formalApplyCompleted();
        }
        if (!APPLY_PRE.equals(p.getApplyStatus())) {
            throw RpmProjectLifecycleErrorMessages.formalApplyPreRequired();
        }
        if (p.getFlowInstanceId() != null
            || projectWorkflowCoordinator.hasUnresolvedProjectCommand(projectId)) {
            throw RpmProjectLifecycleErrorMessages.preApplyStillApproving();
        }
        // 仅项目负责人/创建人/申报人可提交正式申报（科研管理员 rpm_admin 与超管不受限）
        assertProjectOperator(p);
        specialExtSupport.assertRequiredOnSubmit(projectId, p.getProjectKind());
        RpmProjectApply pa = applyValidationService.validateFormalApply(p);
        assertFormalApplyRequiredProjectFiles(projectId, p);
        String beforeApply = p.getApplyStatus();
        String beforeProjectStatus = p.getProjectStatus();
        p.setApplyStatus(APPLY_FORMAL);
        p.setFormalApplyTime(new Date());
        p.setProjectStatus(RpmProjectStatus.APPROVING);
        try {
            projectWorkflowCoordinator.startProjectApprovalFlow(p);
        } catch (Exception ex) {
            // Outbox 登记失败：回滚从库事务，避免 APPROVING 且无待处理 Outbox。
            log.warn("立项审批 Outbox 登记失败，将回滚正式申报事务: projectId={}, error={}", projectId, ex.getMessage());
            throw RpmProjectLifecycleErrorMessages.approvalFlowStartFailed();
        }
        baseMapper.updateById(p);
        projectStatusLogService.save(
            p, "APPLY_STATUS", "apply_status", beforeApply, APPLY_FORMAL,
            "提交正式申报", LoginHelper.getUserId(), new Date());
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", beforeProjectStatus, RpmProjectStatus.APPROVING,
            "提交正式申报进入立项审批", LoginHelper.getUserId(), new Date());
        touchProjectApply(pa, APPLY_FORMAL);
        correctionService.markResubmitted(projectId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitComplete(Long projectId) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!RpmProjectStatus.IN_PROGRESS.equals(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.completeInProgressOnly();
        }
        assertClosureSubmitOperator(p);

        long milestoneCount = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery().eq(RpmProjectMilestone::getProjectId, projectId));
        if (milestoneCount == 0) {
            throw RpmProjectLifecycleErrorMessages.completeMilestoneMissing();
        }
        long unfinishedMilestoneCount = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery()
                .eq(RpmProjectMilestone::getProjectId, projectId)
                .ne(RpmProjectMilestone::getMilestoneStatus, "2"));
        if (unfinishedMilestoneCount > 0) {
            throw RpmProjectLifecycleErrorMessages.completeMilestoneIncomplete();
        }
        // 结题申请前置：须至少有一条「结题/验收报告」类且已完成的里程碑（与里程碑节点类型字典 FINAL_CLOSURE 对齐）
        long closureReportDone = milestoneMapper.selectCount(
            Wrappers.<RpmProjectMilestone>lambdaQuery()
                .eq(RpmProjectMilestone::getProjectId, projectId)
                .eq(RpmProjectMilestone::getMilestoneType, "FINAL_CLOSURE")
                .eq(RpmProjectMilestone::getMilestoneStatus, "2"));
        if (closureReportDone == 0) {
            throw RpmProjectLifecycleErrorMessages.completeClosureMilestoneRequired();
        }

        long achievementCount = achievementMapper.selectCount(
            Wrappers.<RpmAchievement>lambdaQuery().eq(RpmAchievement::getProjectId, projectId));
        if (achievementCount == 0) {
            throw RpmProjectLifecycleErrorMessages.completeAchievementEmpty();
        }

        List<Object> sumResult = budgetExecutionMapper.selectObjs(
            Wrappers.<RpmBudgetExecution>query()
                .select("COALESCE(SUM(amount), 0)")
                .eq("project_id", projectId));
        BigDecimal totalExecAmount = BigDecimal.ZERO;
        if (sumResult != null && !sumResult.isEmpty() && sumResult.get(0) != null) {
            totalExecAmount = new BigDecimal(String.valueOf(sumResult.get(0)));
        }
        BigDecimal projectBudget = p.getTotalBudgetAmount() == null ? BigDecimal.ZERO : p.getTotalBudgetAmount();
        if (totalExecAmount.compareTo(projectBudget) > 0) {
            throw RpmProjectLifecycleErrorMessages.completeBudgetExceeded();
        }

        assertClosureRequiredProjectFiles(projectId, p);

        long approvedAcceptanceCount = projectAcceptanceMapper.selectCount(
            Wrappers.<RpmProjectAcceptance>lambdaQuery()
                .eq(RpmProjectAcceptance::getProjectId, projectId)
                .eq(RpmProjectAcceptance::getAcceptanceStatus, RpmProjectAcceptanceStatus.APPROVED));
        if (approvedAcceptanceCount == 0) {
            throw RpmProjectLifecycleErrorMessages.completeAcceptanceRequired();
        }

        long pendingClosure = projectClosureRequestMapper.selectCount(
            Wrappers.<RpmProjectClosureRequest>lambdaQuery()
                .eq(RpmProjectClosureRequest::getProjectId, projectId)
                .eq(RpmProjectClosureRequest::getRequestStatus, RpmProjectClosureRequestStatus.SUBMITTED));
        if (pendingClosure > 0 || PROJECT_STATUS_CLOSING.equals(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.closurePendingExists();
        }

        RpmProjectClosureRequest req = new RpmProjectClosureRequest();
        req.setProjectId(projectId);
        req.setApplyReason("提交结题完结申请");
        req.setRequestStatus(RpmProjectClosureRequestStatus.SUBMITTED);
        req.setSubmitUserId(LoginHelper.getUserId());
        req.setSubmitTime(new Date());
        RpmProjectDataScopeSync.fromProject(p, req);
        if (projectClosureRequestMapper.insert(req) <= 0) {
            return false;
        }
        try {
            projectWorkflowCoordinator.startClosureFlow(req, p);
        } catch (Exception ex) {
            log.warn("结题完结 Outbox 登记失败，将回滚结题申请事务: projectId={}, error={}", projectId, ex.getMessage());
            throw RpmProjectLifecycleErrorMessages.closureFlowStartFailed();
        }

        String before = p.getProjectStatus();
        p.setProjectStatus(PROJECT_STATUS_CLOSING);
        baseMapper.updateById(p);
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", before, PROJECT_STATUS_CLOSING,
            "提交结题完结申请，进入结题审批", LoginHelper.getUserId(), new Date());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finishPreApplyFromWorkflow(Long projectId, boolean approved, String message, Long operatorId, Long flowInstanceId) {
        RpmDataPermissionIgnores.ignore("workflow-callback:pre-apply-finish", () -> {
            RpmProject p = baseMapper.selectByIdForUpdate(projectId);
            if (p == null || (flowInstanceId != null && !Objects.equals(p.getFlowInstanceId(), flowInstanceId))) {
                return;
            }
            if (!APPLY_PRE.equals(p.getApplyStatus())) {
                return;
            }
            Date now = new Date();
            if (approved) {
                p.setProjectStatus(RpmProjectStatus.PREPARING);
                if (StringUtils.isBlank(p.getProjectNo())) {
                    p.setProjectNo(generateProjectNo(p.getProjectCategory(), p.getProjectKind()));
                }
                p.setFlowInstanceId(null);
                updateByIdAssigningProjectNo(p);
                insertPreApplyWorkflowApprovalIfAbsent(p, true, message, operatorId, flowInstanceId);
                projectStatusLogService.save(
                    p, "APPLY_STATUS", "apply_status", APPLY_PRE, APPLY_PRE,
                    "预申报审批通过", operatorId, now);
                return;
            }
            String beforeApply = p.getApplyStatus();
            p.setApplyStatus(APPLY_DRAFT);
            p.setProjectStatus(RpmProjectStatus.PREPARING);
            p.setFlowInstanceId(null);
            baseMapper.updateById(p);
            insertPreApplyWorkflowApprovalIfAbsent(p, false, message, operatorId, flowInstanceId);
            projectStatusLogService.save(
                p, "APPLY_STATUS", "apply_status", beforeApply, APPLY_DRAFT,
                StringUtils.blankToDefault(message, "预申报审批未通过，退回草稿"), operatorId, now);
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean applyCompleteFromWorkflow(Long projectId, Long operatorId) {
        return RpmDataPermissionIgnores.ignore("workflow-callback:complete", () -> {
            RpmProject p = baseMapper.selectByIdForUpdate(projectId);
            if (p == null) {
                throw RpmApprovalErrorMessages.projectNotFound();
            }
            if (!PROJECT_STATUS_CLOSING.equals(p.getProjectStatus()) && !RpmProjectStatus.IN_PROGRESS.equals(p.getProjectStatus())) {
                return true;
            }
            String before = p.getProjectStatus();
            p.setProjectStatus(RpmProjectStatus.COMPLETED);
            if (p.getActualEndDate() == null) {
                p.setActualEndDate(new Date());
            }
            baseMapper.updateById(p);
            projectStatusLogService.save(
                p, "PROJECT_STATUS", "project_status", before, RpmProjectStatus.COMPLETED,
                "结题完结审批通过", operatorId, new Date());
            return true;
        });
    }


    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean confirmSystemArchive(Long projectId) {
        RpmApprovalRoleSupport.assertAdminForArchiveConfirm();
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        // 幂等：已归档直接成功，不重复写日志
        if (RpmProjectStatus.ARCHIVED.equals(p.getProjectStatus())) {
            return true;
        }
        if (RpmHistoricalArchiveConstants.ENTRY_SOURCE_HISTORICAL.equals(p.getEntrySource())) {
            throw RpmProjectLifecycleErrorMessages.archiveHistoricalForbidden();
        }
        if (!RpmProjectStatus.COMPLETED.equals(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.archiveCompletedOnly();
        }
        long approvedClosure = projectClosureRequestMapper.selectCount(
            Wrappers.<RpmProjectClosureRequest>lambdaQuery()
                .eq(RpmProjectClosureRequest::getProjectId, projectId)
                .eq(RpmProjectClosureRequest::getRequestStatus, RpmProjectClosureRequestStatus.APPROVED));
        if (approvedClosure == 0) {
            throw RpmProjectLifecycleErrorMessages.archiveClosureNotApproved();
        }
        // 必要验收材料仍齐全（与结题提交同一校验）
        assertClosureRequiredProjectFiles(projectId, p);

        Date now = new Date();
        String before = p.getProjectStatus();
        p.setProjectStatus(RpmProjectStatus.ARCHIVED);
        p.setArchiveConfirmTime(now);
        if (LoginHelper.isLogin()) {
            p.setArchiveConfirmBy(LoginHelper.getUserId());
        }
        // updateById 默认非空策略：不触碰 projectNo / entrySource / actualEndDate
        baseMapper.updateById(p);
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", before, RpmProjectStatus.ARCHIVED,
            "科研管理员核对材料后确认归档", LoginHelper.getUserId(), now);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean revertClosingFromWorkflow(Long projectId, Long operatorId, String message) {
        return RpmDataPermissionIgnores.ignore("workflow-callback:revert-closing", () -> {
            RpmProject p = baseMapper.selectByIdForUpdate(projectId);
            if (p == null) {
                throw RpmApprovalErrorMessages.projectNotFound();
            }
            if (!PROJECT_STATUS_CLOSING.equals(p.getProjectStatus())) {
                return true;
            }
            String before = p.getProjectStatus();
            p.setProjectStatus(RpmProjectStatus.IN_PROGRESS);
            baseMapper.updateById(p);
            String logRemark = StringUtils.isNotBlank(message)
                ? "结题完结审批未通过：" + message.trim()
                : "结题完结审批未通过，恢复在研";
            projectStatusLogService.save(
                p, "PROJECT_STATUS", "project_status", before, RpmProjectStatus.IN_PROGRESS,
                logRemark, operatorId, new Date());
            return true;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submitTerminate(Long projectId, String remark) {
        return applyTerminateFromWorkflow(projectId, remark, LoginHelper.getUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean applyTerminateFromWorkflow(Long projectId, String remark, Long operatorId) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.terminateAlreadyTerminal();
        }
        if (!RpmProjectStatus.IN_PROGRESS.equals(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.terminateInProgressOnly();
        }
        String before = p.getProjectStatus();
        p.setProjectStatus(RpmProjectStatus.TERMINATED);
        if (p.getActualEndDate() == null) {
            p.setActualEndDate(new Date());
        }
        baseMapper.updateById(p);
        String logRemark = org.dromara.common.core.utils.StringUtils.isNotBlank(remark)
            ? "在研项目终止：" + remark.trim()
            : "在研项目终止";
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", before, RpmProjectStatus.TERMINATED,
            logRemark, operatorId, new Date());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean restoreFromTerminate(Long projectId, String restoreRemark, Long operatorId) {
        RpmApprovalRoleSupport.assertManagerOrAdminForTerminateApprove();
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!RpmProjectStatus.TERMINATED.equals(p.getProjectStatus())) {
            throw RpmProjectLifecycleErrorMessages.restoreRequiresTerminated();
        }
        String before = p.getProjectStatus();
        p.setProjectStatus(RpmProjectStatus.IN_PROGRESS);
        // updateById 受全局 NOT_NULL 策略影响不会写出 actual_end_date=NULL；仅恢复路径显式清字段
        baseMapper.updateById(p);
        baseMapper.clearActualEndDate(projectId);
        String logRemark = org.dromara.common.core.utils.StringUtils.isNotBlank(restoreRemark)
            ? "恢复在研：" + restoreRemark.trim()
            : "科研管理员恢复在研";
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", before, RpmProjectStatus.IN_PROGRESS,
            logRemark, operatorId, new Date());
        return true;
    }

    @Override
    public void ensureInProgress(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!RpmProjectStatus.IN_PROGRESS.equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.notInProgress();
        }
    }

    @Override
    public void ensureInProgressOrCompleted(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!allowsInResearchBusinessRead(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.inResearchReadForbidden();
        }
    }

    @Override
    public void ensureNotCompleted(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus()) || PROJECT_STATUS_CLOSING.equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.inResearchWriteForbidden();
        }
    }

    @Override
    public void ensureEligibleForStatusRequest(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (APPLY_DRAFT.equals(p.getApplyStatus())) {
            throw RpmProjectGuardErrorMessages.statusRequestDraft();
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus()) || PROJECT_STATUS_CLOSING.equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.statusRequestTerminal();
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyApprovedProjectStatusChange(Long projectId, String fromStatus, String toStatus, String reason) {
        RpmProject p = baseMapper.selectByIdForUpdate(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (!fromStatus.equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.statusApplyStale();
        }
        if (!isAllowedProjectStatusTransition(fromStatus, toStatus)) {
            throw RpmProjectGuardErrorMessages.statusTransitionInvalid();
        }
        String before = p.getProjectStatus();
        p.setProjectStatus(toStatus);
        baseMapper.updateById(p);
        projectStatusLogService.save(
            p, "PROJECT_STATUS", "project_status", before, toStatus,
            StringUtils.blankToDefault(reason, "项目状态变更申请审批通过"),
            LoginHelper.getUserId(), new Date());
    }

    private static boolean isAllowedProjectStatusTransition(String from, String to) {
        return RpmProjectStatusRequestTransitionRules.isAllowedTransition(from, to);
    }

    @Override
    public RpmDashboardSummaryVo getDashboardSummary() {
        return dashboardQueryService.getDashboardSummary();
    }

    @Override
    public List<RpmDashboardTodoVo> getDashboardTodos() {
        return dashboardQueryService.getDashboardTodos();
    }

    @Override
    public List<RpmDashboardTrendVo> getDashboardTrends(Integer months) {
        return dashboardQueryService.getDashboardTrends(months);
    }

    private void saveOrUpdateProjectApply(Long projectId, Long planId) {
        if (planId == null) {
            return;
        }
        RpmProjectApply exist = projectApplyMapper.selectOne(
            Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getProjectId, projectId));
        if (exist != null) {
            if (!exist.getPlanId().equals(planId)) {
                exist.setPlanId(planId);
                projectApplyMapper.updateById(exist);
            }
        } else {
            RpmProjectApply pa = new RpmProjectApply();
            pa.setProjectId(projectId);
            pa.setPlanId(planId);
            pa.setSubmitCount(0);
            pa.setLatestSubmitStage(APPLY_DRAFT);
            projectApplyMapper.insert(pa);
        }
    }

    private void touchProjectApply(RpmProjectApply pa, String applyStage) {
        if (pa == null) {
            return;
        }
        RpmProjectApply fresh = projectApplyMapper.selectById(pa.getApplyId());
        if (fresh == null) {
            return;
        }
        int cnt = fresh.getSubmitCount() == null ? 0 : fresh.getSubmitCount();
        fresh.setSubmitCount(cnt + 1);
        fresh.setLatestSubmitTime(new Date());
        fresh.setLatestSubmitStage(applyStage);
        projectApplyMapper.updateById(fresh);
    }

    @EventListener(condition = "#processEvent.flowCode == '" + IRpmProjectWorkflowCoordinator.FLOW_CODE_PROJECT_APPROVAL + "'")
    public void handleProjectApprovalEvent(ProcessEvent processEvent) {
        slaveTransactionHelper.runInNewSlaveTransaction(() -> handleProjectApprovalEventOnSlave(processEvent));
    }

    private void handleProjectApprovalEventOnSlave(ProcessEvent processEvent) {
        // 流程办结由审批人触发，其数据范围未必覆盖目标项目；忽略 DP，避免流程已结束而业务表未回写
        RpmDataPermissionIgnores.ignore("workflow-callback:project-approval", () -> {
            Long projectId = RpmWorkflowBusinessKeys.parseEntityIdOrNull(processEvent.getBusinessId());
            if (projectId == null) {
                return;
            }
            RpmProject p = baseMapper.selectByIdForUpdate(projectId);
            // 回调可能重试或晚于下一轮审批到达，不能回写已离开立项审批的项目。
            if (p == null || !RpmProjectStatus.APPROVING.equals(p.getProjectStatus())
                || Boolean.TRUE.equals(processEvent.getSubmit())
                || (processEvent.getInstanceId() != null
                    && !Objects.equals(p.getFlowInstanceId(), processEvent.getInstanceId()))) {
                return;
            }
            String status = processEvent.getStatus();
            if ("finish".equals(status) || "back".equals(status)) {
                correctionHandler.onProcessEvent(processEvent);
            }
            if ("finish".equals(status)) {
                String before = p.getProjectStatus();
                p.setProjectStatus(RpmProjectStatus.IN_PROGRESS);
                p.setApprovePassTime(new Date());
                if (StringUtils.isBlank(p.getProjectNo())) {
                    p.setProjectNo(generateProjectNo(p.getProjectCategory(), p.getProjectKind()));
                }
                updateByIdAssigningProjectNo(p);
                insertFormalWorkflowApprovalPassIfAbsent(p, processEvent);
                projectStatusLogService.save(
                    p, "PROJECT_STATUS", "project_status", before, RpmProjectStatus.IN_PROGRESS,
                    "立项审批通过", LoginHelper.getUserId(), new Date());
                return;
            }
            if ("back".equals(status) || "cancel".equals(status) || "invalid".equals(status) || "termination".equals(status)) {
                String beforeApply = p.getApplyStatus();
                String beforeProject = p.getProjectStatus();
                p.setApplyStatus(APPLY_PRE);
                p.setProjectStatus(RpmProjectStatus.PREPARING);
                p.setFlowInstanceId(null);
                baseMapper.updateById(p);
                projectStatusLogService.save(
                    p, "APPLY_STATUS", "apply_status", beforeApply, APPLY_PRE,
                    "立项审批未通过，退回预申报", LoginHelper.getUserId(), new Date());
                projectStatusLogService.save(
                    p, "PROJECT_STATUS", "project_status", beforeProject, RpmProjectStatus.PREPARING,
                    "立项审批未通过，回到筹备状态", LoginHelper.getUserId(), new Date());
                log.info("项目审批流程结束且未通过，projectId={}, processStatus={}", projectId, status);
            }
        });
    }

    @Override
    public void ensureApplyBudgetReadable(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        if (isTerminalForBusinessWrite(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.applyBudgetReadCompleted();
        }
        if (!RpmProjectStatus.PREPARING.equals(p.getProjectStatus()) && !RpmProjectStatus.APPROVING.equals(p.getProjectStatus())
            && !RpmProjectStatus.IN_PROGRESS.equals(p.getProjectStatus())) {
            throw RpmProjectGuardErrorMessages.applyBudgetReadStage();
        }
    }

    @Override
    public void ensureApplyBudgetWritable(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        ensureApplyBudgetReadable(projectId);
        if (APPLY_FORMAL.equals(p.getApplyStatus())) {
            throw RpmProjectGuardErrorMessages.applyBudgetWriteFormal();
        }
    }

    @Override
    public void ensureProjectFileWritable(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isArchiveSupplementEditing(projectId)) {
            return;
        }
        String ps = p.getProjectStatus();
        if (RpmProjectStatus.CLOSED.equals(ps) || RpmProjectStatus.ARCHIVED.equals(ps)) {
            throw RpmProjectGuardErrorMessages.projectFileWriteForbidden();
        }
    }

    @Override
    public boolean isHistoricalDraft(RpmProject project) {
        return isHistoricalDraftState(project);
    }

    private static boolean isHistoricalDraftState(RpmProject project) {
        return project != null
            && RpmHistoricalArchiveConstants.ENTRY_SOURCE_HISTORICAL.equals(project.getEntrySource())
            && RpmHistoricalArchiveConstants.STATUS_HISTORICAL_DRAFT.equals(project.getProjectStatus());
    }

    @Override
    public boolean isArchiveSupplementEditing(Long projectId) {
        if (!LoginHelper.isLogin()) {
            return false;
        }
        return supplementSessionStore.isOpen(LoginHelper.getUserId(), projectId);
    }

    @Override
    public void ensureHistoricalArchiveWritable(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        throw RpmProjectGuardErrorMessages.inResearchWriteForbidden();
    }

    @Override
    public void ensureApplyFormParseAllowed(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(p);
        if (APPLY_DRAFT.equals(p.getApplyStatus())) {
            return;
        }
        if (isHistoricalDraft(p) || isArchiveSupplementEditing(projectId)) {
            return;
        }
        throw new ServiceException("仅草稿状态的项目支持从申报附件识别填充");
    }

    @Override
    public void ensureProjectAccessible(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(p);
    }

    @Override
    public void ensureProjectAffiliated(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(p);
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        // 专项只读：selectById 已过数据权限即放行（与专项列表可见性一致）；写入见 ensureProjectWriteAffiliated。
        // 注意：本方法不走 queryList 的 STANDARD 默认过滤；ensureProjectAccessible 同理仅 selectById。
        if (RpmProjectKind.isSpecial(p.getProjectKind())) {
            return;
        }
        assertMemberOrManagerForProject(p, projectId);
    }

    @Override
    public void ensureProjectWriteAffiliated(Long projectId) {
        RpmProject p = baseMapper.selectById(projectId);
        if (p == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        assertPersonalDraftAccessible(p);
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        // 专项写入与 STANDARD 同口径：成员/负责人/创建人/申报人或科研管理角色
        assertMemberOrManagerForProject(p, projectId);
    }

    private void assertMemberOrManagerForProject(RpmProject p, Long projectId) {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && (roles.contains("rpm_admin") || roles.contains("rpm_manager"))) {
            return;
        }
        Long uid = loginUser.getUserId();
        if (Objects.equals(uid, p.getLeaderUserId())
            || Objects.equals(uid, p.getCreateBy())
            || Objects.equals(uid, p.getApplicantUserId())) {
            return;
        }
        if (uid != null && projectMemberMapper.exists(Wrappers.<RpmProjectMember>lambdaQuery()
            .eq(RpmProjectMember::getProjectId, projectId)
            .eq(RpmProjectMember::getUserId, uid))) {
            return;
        }
        // 与「项目不存在」同口径，不暴露项目存在性
        throw RpmApprovalErrorMessages.projectNotFound();
    }

    @Override
    public String generateProjectNo(String projectCategory) {
        return generateProjectNoInternal(projectCategory, null, false);
    }

    @Override
    public String generateProjectNo(String projectCategory, String projectKind) {
        return generateProjectNoInternal(projectCategory, projectKind, false);
    }

    private void insertPreApplyWorkflowApprovalIfAbsent(RpmProject p, boolean approved, String message,
                                                        Long operatorId, Long flowInstanceId) {
        if (p == null || p.getProjectId() == null) {
            return;
        }
        String result = approved ? APPROVAL_RESULT_PASS : APPROVAL_RESULT_REJECT;
        long exists = projectApprovalMapper.selectCount(
            Wrappers.<RpmProjectApproval>lambdaQuery()
                .eq(RpmProjectApproval::getProjectId, p.getProjectId())
                .eq(RpmProjectApproval::getApprovalStage, APPROVAL_STAGE_PRE)
                .eq(RpmProjectApproval::getApprovalResult, result)
                .eq(flowInstanceId != null, RpmProjectApproval::getFlowInstanceId, flowInstanceId));
        if (exists > 0) {
            return;
        }
        RpmProjectApproval a = new RpmProjectApproval();
        a.setProjectId(p.getProjectId());
        RpmProjectDataScopeSync.fromProject(p, a);
        a.setTenantId(p.getTenantId());
        a.setApprovalStage(APPROVAL_STAGE_PRE);
        a.setApprovalTitle((approved ? "预申报工作流审批通过：" : "预申报工作流审批驳回：")
            + StringUtils.blankToDefault(p.getProjectName(), ""));
        a.setFlowInstanceId(flowInstanceId);
        a.setApproverUserId(operatorId);
        a.setApprovalResult(result);
        a.setApprovalOpinion(StringUtils.blankToDefault(message,
            approved
                ? "系统自动记录：预申报工作流（" + RpmProjectPreApplyWorkflowHandler.FLOW_CODE + "）办结通过"
                : "系统自动记录：预申报工作流（" + RpmProjectPreApplyWorkflowHandler.FLOW_CODE + "）未通过"));
        a.setApprovalTime(new Date());
        projectApprovalMapper.insert(a);
    }

    /**
     * 工作流办结通过时同步写入「正式申报」审批通过留痕，与审批管理模块、手工审批页口径一致。
     */
    private void insertFormalWorkflowApprovalPassIfAbsent(RpmProject p, ProcessEvent processEvent) {
        if (p == null || p.getProjectId() == null) {
            return;
        }
        long exists = projectApprovalMapper.selectCount(
            Wrappers.<RpmProjectApproval>lambdaQuery()
                .eq(RpmProjectApproval::getProjectId, p.getProjectId())
                .eq(RpmProjectApproval::getApprovalStage, APPROVAL_STAGE_FORMAL)
                .eq(RpmProjectApproval::getApprovalResult, APPROVAL_RESULT_PASS));
        if (exists > 0) {
            return;
        }
        RpmProjectApproval a = new RpmProjectApproval();
        a.setProjectId(p.getProjectId());
        RpmProjectDataScopeSync.fromProject(p, a);
        a.setTenantId(p.getTenantId());
        a.setApprovalStage(APPROVAL_STAGE_FORMAL);
        a.setApprovalTitle("立项工作流审批通过：" + StringUtils.blankToDefault(p.getProjectName(), ""));
        if (processEvent != null && processEvent.getInstanceId() != null) {
            a.setFlowInstanceId(processEvent.getInstanceId());
        }
        if (LoginHelper.isLogin()) {
            a.setApproverUserId(LoginHelper.getUserId());
        }
        a.setApprovalResult(APPROVAL_RESULT_PASS);
        a.setApprovalOpinion("系统自动记录：立项工作流（" + IRpmProjectWorkflowCoordinator.FLOW_CODE_PROJECT_APPROVAL + "）办结通过");
        a.setApprovalTime(new Date());
        projectApprovalMapper.insert(a);
    }

    private void updateByIdAssigningProjectNo(RpmProject project) {
        int retry = 0;
        while (true) {
            try {
                baseMapper.updateById(project);
                return;
            } catch (DuplicateKeyException ex) {
                if (!RpmProjectNoConflict.isProjectNoUniqueViolation(ex) || ++retry >= 8) {
                    throw RpmApprovalErrorMessages.projectNoGenerateFailed();
                }
                project.setProjectNo(generateProjectNo(project.getProjectCategory(), project.getProjectKind()));
            }
        }
    }

    /**
     * 生成项目编号：HKYGS + 年份4位 + - + 类别 + [Z专项] + 流水（不补零）。
     * 例如 {@code HKYGS2026-C1}、专项 {@code HKYGS2026-CZ1}。
     */
    private String generateProjectNoInternal(String projectCategory, String projectKind, boolean specialProject) {
        synchronized (PROJECT_NO_GENERATE_LOCK) {
            String prefix = RpmProjectNoGenerator.buildPrefix(Year.now().getValue(), projectCategory, projectKind, specialProject);
            List<RpmProject> existsList = baseMapper.selectList(
                Wrappers.<RpmProject>lambdaQuery()
                    .select(RpmProject::getProjectNo)
                    .likeRight(RpmProject::getProjectNo, prefix));
            List<String> nos = existsList.stream()
                .map(RpmProject::getProjectNo)
                .filter(StringUtils::isNotBlank)
                .toList();
            int seq = RpmProjectNoGenerator.maxSequence(nos, prefix) + 1;
            int retry = 0;
            while (retry < 8) {
                String candidate = RpmProjectNoGenerator.format(prefix, seq);
                long exists = baseMapper.selectCount(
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
