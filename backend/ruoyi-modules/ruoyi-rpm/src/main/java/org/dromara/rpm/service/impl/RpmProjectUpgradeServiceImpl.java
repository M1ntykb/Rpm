package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectUpgrade;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectUpgradeBo;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.domain.constant.RpmProjectUpgradeStatus;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.domain.vo.RpmProjectUpgradeVo;
import org.dromara.rpm.domain.vo.RpmProjectVo;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectUpgradeMapper;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectUpgradeService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmActiveProjectQueries;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmProjectCategoryPolicy;
import org.dromara.rpm.service.support.RpmProjectDataScopeSync;
import org.dromara.rpm.service.support.RpmProjectUpgradeRules;
import org.dromara.rpm.service.support.RpmProjectUpgradeWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowOutboxCommand;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 项目升级申报
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectUpgradeServiceImpl implements IRpmProjectUpgradeService {

    private static final String ROLE_RPM_ADMIN = "rpm_admin";

    private final RpmProjectUpgradeMapper upgradeMapper;
    private final RpmProjectMapper projectMapper;
    private final RpmApplyPlanMapper applyPlanMapper;
    private final IRpmProjectService projectService;
    private final IRpmApplyValidationService applyValidationService;
    private final RpmProjectUpgradeWorkflowSupport workflowSupport;
    private final RpmWorkflowOutboxPublisher workflowOutboxPublisher;
    private final RpmProjectStatusLogService projectStatusLogService;

    @Override
    public TableDataInfo<RpmProjectUpgradeVo> queryPageList(RpmProjectUpgradeBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<RpmProjectUpgrade> lqw = RpmActiveProjectQueries.lambdaQuery(RpmProjectUpgrade::getProjectId);
        lqw.eq(bo.getProjectId() != null, RpmProjectUpgrade::getProjectId, bo.getProjectId());
        lqw.eq(StringUtils.isNotBlank(bo.getUpgradeStatusEq()), RpmProjectUpgrade::getUpgradeStatus, bo.getUpgradeStatusEq());
        lqw.eq(StringUtils.isNotBlank(bo.getToCategory()), RpmProjectUpgrade::getToCategory, bo.getToCategory());
        appendUpgradeDraftVisibilityFilter(lqw);
        lqw.orderByDesc(RpmProjectUpgrade::getApplyTime).orderByDesc(RpmProjectUpgrade::getUpgradeId);
        Page<RpmProjectUpgrade> entityPage = upgradeMapper.selectPage(pageQuery.build(), lqw);
        Page<RpmProjectUpgradeVo> page = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        page.setRecords(entityPage.getRecords().stream().map(RpmProjectUpgradeServiceImpl::toVo).toList());
        fillProjectInfo(page.getRecords());
        return TableDataInfo.build(page);
    }

    @Override
    public RpmProjectUpgradeVo queryById(Long upgradeId) {
        RpmProjectUpgrade row = upgradeMapper.selectOne(RpmActiveProjectQueries.lambdaQuery(RpmProjectUpgrade::getProjectId)
            .eq(RpmProjectUpgrade::getUpgradeId, upgradeId));
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        assertUpgradeDraftAccessible(row);
        RpmProjectUpgradeVo vo = toVo(row);
        fillProjectInfo(List.of(vo));
        return vo;
    }

    @Override
    public List<RpmProjectVo> listEligible(String targetCategory) {
        String to = RpmProjectCategoryPolicy.normalizeCategory(targetCategory);
        String from = RpmProjectUpgradeRules.requiredSourceCategory(to);
        if (from == null) {
            throw RpmApprovalErrorMessages.upgradePathInvalid();
        }
        RpmProjectQueryBo query = new RpmProjectQueryBo();
        query.setProjectKind(RpmProjectKind.STANDARD);
        query.setProjectCategory(from);
        query.setApplyStatusEq("2");
        List<RpmProjectVo> rows = projectService.queryList(query);
        Set<Long> pending = pendingProjectIds();
        return rows.stream()
            .filter(v -> RpmProjectUpgradeRules.isEligibleStatus(v.getApplyStatus(), v.getProjectStatus()))
            .filter(v -> v.getProjectId() == null || !pending.contains(v.getProjectId()))
            .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long insertDraft(RpmProjectUpgradeBo bo) {
        RpmProject project = mustLockProject(bo.getProjectId());
        assertUpgradeSubmitter(project);
        fillAndValidate(project, bo, false);
        assertNoOpenUpgrade(project.getProjectId(), null);
        RpmProjectUpgrade row = newEntity(bo, project);
        row.setUpgradeStatus(RpmProjectUpgradeStatus.DRAFT);
        row.setCreateBy(null);
        row.setCreateTime(null);
        upgradeMapper.insert(row);
        return row.getUpgradeId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateDraft(RpmProjectUpgradeBo bo) {
        RpmProjectUpgrade exist = mustGetForUpdate(bo.getUpgradeId());
        if (!RpmProjectUpgradeStatus.isDraft(exist.getUpgradeStatus())) {
            throw RpmApprovalErrorMessages.upgradeDraftOnly();
        }
        RpmProject project = mustLockProject(exist.getProjectId());
        assertUpgradeSubmitter(project);
        bo.setProjectId(exist.getProjectId());
        fillAndValidate(project, bo, false);
        exist.setToCategory(RpmProjectCategoryPolicy.normalizeCategory(bo.getToCategory()));
        exist.setFromCategory(project.getProjectCategory());
        exist.setPlanId(bo.getPlanId());
        exist.setUpgradeReason(bo.getUpgradeReason());
        exist.setBeforeSnapshot(JsonUtils.toJsonString(snapshotFromProject(project)));
        exist.setAfterSnapshot(JsonUtils.toJsonString(snapshotFromBo(project, bo)));
        exist.setOldProjectNo(project.getProjectNo());
        RpmProjectDataScopeSync.fromProject(project, exist);
        return upgradeMapper.updateById(exist) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean submit(Long upgradeId) {
        RpmProjectUpgrade row = mustGetForUpdate(upgradeId);
        if (!RpmProjectUpgradeStatus.isDraft(row.getUpgradeStatus())) {
            throw RpmApprovalErrorMessages.upgradeDraftOnly();
        }
        workflowOutboxPublisher.assertNoOpenCommand(RpmWorkflowOutboxEntityType.UPGRADE, row.getUpgradeId());
        RpmProject project = mustLockProject(row.getProjectId());
        assertUpgradeSubmitter(project);
        RpmProjectUpgradeBo bo = new RpmProjectUpgradeBo();
        bo.setProjectId(row.getProjectId());
        bo.setToCategory(row.getToCategory());
        bo.setPlanId(row.getPlanId());
        bo.setUpgradeReason(row.getUpgradeReason());
        hydrateBoFromAfterSnapshot(bo, row.getAfterSnapshot());
        fillAndValidate(project, bo, true);
        assertNoOpenUpgrade(project.getProjectId(), row.getUpgradeId());
        row.setFromCategory(project.getProjectCategory());
        row.setUpgradeStatus(RpmProjectUpgradeStatus.APPROVING);
        row.setApplyUserId(LoginHelper.getUserId());
        row.setApplyTime(new Date());
        row.setBeforeSnapshot(JsonUtils.toJsonString(snapshotFromProject(project)));
        row.setOldProjectNo(project.getProjectNo());
        RpmProjectDataScopeSync.fromProject(project, row);
        StartProcessDTO dto = workflowSupport.buildStartProcessDto(row, project);
        workflowOutboxPublisher.enqueue(RpmWorkflowOutboxCommand.of(
            RpmWorkflowOutboxEntityType.UPGRADE, row.getUpgradeId(), project, dto));
        return upgradeMapper.updateById(row) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteDraft(Long upgradeId) {
        RpmProjectUpgrade row = mustGetForUpdate(upgradeId);
        assertUpgradeDraftAccessible(row);
        if (!RpmProjectUpgradeStatus.isDraft(row.getUpgradeStatus())) {
            throw RpmApprovalErrorMessages.upgradeDraftOnly();
        }
        RpmProject project = mustLockProject(row.getProjectId());
        assertUpgradeSubmitter(project);
        return upgradeMapper.deleteById(upgradeId) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean finishByWorkflow(Long upgradeId, boolean approved, String message, Long operatorId) {
        return RpmDataPermissionIgnores.ignore(() -> {
            RpmProjectUpgrade row = mustGetForUpdate(upgradeId);
            if (!RpmProjectUpgradeStatus.isApproving(row.getUpgradeStatus())) {
                return true;
            }
            Date now = new Date();
            row.setFinishTime(now);
            row.setRemark(message);
            if (!approved) {
                row.setUpgradeStatus(RpmProjectUpgradeStatus.REJECTED);
                revertCategoryOnReject(row, operatorId, now);
                return upgradeMapper.updateById(row) > 0;
            }
            RpmProject project = projectMapper.selectByIdForUpdate(row.getProjectId());
            if (project == null) {
                throw RpmApprovalErrorMessages.projectNotFound();
            }
            String beforeCategory = project.getProjectCategory();
            project.setProjectCategory(row.getToCategory());
            // 办结前再次校验 afterSnapshot 有效值，防止草稿期脏数据或内部调用绕过
            assertAfterSnapshotBeforeApply(project, row);
            applyAfterSnapshot(project, row.getAfterSnapshot());
            projectMapper.updateById(project);
            projectStatusLogService.save(
                project, "PROJECT_FIELD", "project_category", beforeCategory, row.getToCategory(),
                StringUtils.blankToDefault(row.getUpgradeReason(), "升类申报通过"),
                operatorId, now);
            row.setUpgradeStatus(RpmProjectUpgradeStatus.APPROVED);
            return upgradeMapper.updateById(row) > 0;
        });
    }

    private void fillAndValidate(RpmProject project, RpmProjectUpgradeBo bo, boolean requirePlan) {
        String to = RpmProjectCategoryPolicy.normalizeCategory(bo.getToCategory());
        RpmProjectUpgradeRules.assertEligible(project.getApplyStatus(), project.getProjectStatus(), project.getProjectKind());
        RpmProjectUpgradeRules.assertUpgradePath(project.getProjectCategory(), to);
        bo.setToCategory(to);
        assertTargetSnapshotFields(project, bo);
        if (requirePlan && bo.getPlanId() == null) {
            throw RpmApprovalErrorMessages.upgradePlanPurposeInvalid();
        }
        if (bo.getPlanId() != null) {
            RpmApplyPlan plan = applyPlanMapper.selectById(bo.getPlanId());
            // 用 afterSnapshot 有效值（BO 覆盖后的目标预算/截止日期）校验计划上限与日期，避免只验原 project
            applyValidationService.validateUpgradePlan(plan, effectiveProjectForUpgrade(project, bo), to);
        }
    }

    /**
     * 升类目标字段服务端校验（内部调用/工作流办结不可绕过 Bean Validation）。
     */
    private void assertTargetSnapshotFields(RpmProject project, RpmProjectUpgradeBo bo) {
        if (bo.getTotalBudgetAmount() != null && bo.getTotalBudgetAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw RpmApprovalErrorMessages.upgradeBudgetInvalid();
        }
        Date effectiveEnd = bo.getPlanEndDate() != null ? bo.getPlanEndDate() : project.getPlanEndDate();
        Date start = project.getPlanStartDate();
        if (effectiveEnd != null && start != null && effectiveEnd.before(start)) {
            throw RpmApprovalErrorMessages.upgradePlanEndInvalid();
        }
    }

    /** 将 BO 中的目标预算/截止日期叠到项目副本上，供计划上限校验使用。 */
    private static RpmProject effectiveProjectForUpgrade(RpmProject project, RpmProjectUpgradeBo bo) {
        RpmProject effective = new RpmProject();
        effective.setProjectId(project.getProjectId());
        effective.setTenantId(project.getTenantId());
        effective.setProjectCategory(project.getProjectCategory());
        effective.setProjectKind(project.getProjectKind());
        effective.setApplyStatus(project.getApplyStatus());
        effective.setProjectStatus(project.getProjectStatus());
        effective.setUndertakingDeptId(project.getUndertakingDeptId());
        effective.setPlanStartDate(project.getPlanStartDate());
        effective.setPlanEndDate(bo.getPlanEndDate() != null ? bo.getPlanEndDate() : project.getPlanEndDate());
        if (bo.getTotalBudgetAmount() != null) {
            effective.setTotalBudgetAmount(bo.getTotalBudgetAmount());
        } else {
            effective.setTotalBudgetAmount(project.getTotalBudgetAmount());
        }
        return effective;
    }

    private void assertNoOpenUpgrade(Long projectId, Long excludeId) {
        long cnt = upgradeMapper.selectCount(Wrappers.<RpmProjectUpgrade>lambdaQuery()
            .eq(RpmProjectUpgrade::getProjectId, projectId)
            .in(RpmProjectUpgrade::getUpgradeStatus, RpmProjectUpgradeStatus.DRAFT, RpmProjectUpgradeStatus.APPROVING)
            .ne(excludeId != null, RpmProjectUpgrade::getUpgradeId, excludeId));
        if (cnt > 0) {
            throw RpmApprovalErrorMessages.upgradePendingExists();
        }
    }

    private Set<Long> pendingProjectIds() {
        List<RpmProjectUpgrade> open = upgradeMapper.selectList(Wrappers.<RpmProjectUpgrade>lambdaQuery()
            .select(RpmProjectUpgrade::getProjectId)
            .in(RpmProjectUpgrade::getUpgradeStatus, RpmProjectUpgradeStatus.DRAFT, RpmProjectUpgradeStatus.APPROVING));
        return open.stream().map(RpmProjectUpgrade::getProjectId).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    private RpmProjectUpgrade newEntity(RpmProjectUpgradeBo bo, RpmProject project) {
        RpmProjectUpgrade row = new RpmProjectUpgrade();
        row.setProjectId(project.getProjectId());
        row.setPlanId(bo.getPlanId());
        row.setFromCategory(project.getProjectCategory());
        row.setToCategory(bo.getToCategory());
        row.setUpgradeReason(bo.getUpgradeReason());
        row.setBeforeSnapshot(JsonUtils.toJsonString(snapshotFromProject(project)));
        row.setAfterSnapshot(JsonUtils.toJsonString(snapshotFromBo(project, bo)));
        row.setOldProjectNo(project.getProjectNo());
        row.setApplyUserId(LoginHelper.getUserId());
        RpmProjectDataScopeSync.fromProject(project, row);
        return row;
    }

    private Map<String, Object> snapshotFromProject(RpmProject project) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("projectCategory", project.getProjectCategory());
        m.put("projectNo", project.getProjectNo());
        m.put("expectedTarget", project.getExpectedTarget());
        m.put("progressPlan", project.getProgressPlan());
        m.put("planEndDate", formatDate(project.getPlanEndDate()));
        m.put("totalBudgetAmount", project.getTotalBudgetAmount());
        return m;
    }

    private Map<String, Object> snapshotFromBo(RpmProject project, RpmProjectUpgradeBo bo) {
        Map<String, Object> m = snapshotFromProject(project);
        m.put("projectCategory", bo.getToCategory());
        if (StringUtils.isNotBlank(bo.getExpectedTarget())) {
            m.put("expectedTarget", bo.getExpectedTarget());
        }
        if (StringUtils.isNotBlank(bo.getProgressPlan())) {
            m.put("progressPlan", bo.getProgressPlan());
        }
        if (bo.getPlanEndDate() != null) {
            m.put("planEndDate", formatDate(bo.getPlanEndDate()));
        }
        if (bo.getTotalBudgetAmount() != null) {
            m.put("totalBudgetAmount", bo.getTotalBudgetAmount());
        }
        m.put("upgradeReason", bo.getUpgradeReason());
        return m;
    }

    private void hydrateBoFromAfterSnapshot(RpmProjectUpgradeBo bo, String afterJson) {
        if (StringUtils.isBlank(afterJson)) {
            return;
        }
        Map<String, Object> after = JsonUtils.parseMap(afterJson);
        if (after == null) {
            return;
        }
        Object budget = after.get("totalBudgetAmount");
        if (budget instanceof Number n) {
            bo.setTotalBudgetAmount(BigDecimal.valueOf(n.doubleValue()));
        } else if (budget instanceof String s && StringUtils.isNotBlank(s)) {
            try {
                bo.setTotalBudgetAmount(new BigDecimal(s.trim()));
            } catch (Exception ignored) {
                // 非法快照预算交由后续 assert 拒绝
            }
        }
        Object end = after.get("planEndDate");
        if (end instanceof String s && StringUtils.isNotBlank(s)) {
            try {
                bo.setPlanEndDate(new SimpleDateFormat("yyyy-MM-dd").parse(s));
            } catch (Exception ignored) {
                // 非法日期交由后续校验
            }
        }
        Object target = after.get("expectedTarget");
        if (target instanceof String s && StringUtils.isNotBlank(s)) {
            bo.setExpectedTarget(s);
        }
        Object progress = after.get("progressPlan");
        if (progress instanceof String s && StringUtils.isNotBlank(s)) {
            bo.setProgressPlan(s);
        }
    }

    private void assertAfterSnapshotBeforeApply(RpmProject project, RpmProjectUpgrade row) {
        RpmProjectUpgradeBo bo = new RpmProjectUpgradeBo();
        bo.setProjectId(row.getProjectId());
        bo.setToCategory(row.getToCategory());
        bo.setPlanId(row.getPlanId());
        bo.setUpgradeReason(row.getUpgradeReason());
        hydrateBoFromAfterSnapshot(bo, row.getAfterSnapshot());
        assertTargetSnapshotFields(project, bo);
        if (row.getPlanId() != null) {
            RpmApplyPlan plan = applyPlanMapper.selectById(row.getPlanId());
            // 办结：不因申报窗口已截止/关闭失败；仍验预算上限等不变量
            applyValidationService.validateUpgradePlan(
                plan, effectiveProjectForUpgrade(project, bo), row.getToCategory(), false);
        }
    }

    @SuppressWarnings("unchecked")
    private void applyAfterSnapshot(RpmProject project, String afterJson) {
        if (StringUtils.isBlank(afterJson)) {
            return;
        }
        Map<String, Object> after = JsonUtils.parseMap(afterJson);
        if (after == null) {
            return;
        }
        Object target = after.get("expectedTarget");
        if (target instanceof String s && StringUtils.isNotBlank(s)) {
            project.setExpectedTarget(s);
        }
        Object progress = after.get("progressPlan");
        if (progress instanceof String s && StringUtils.isNotBlank(s)) {
            project.setProgressPlan(s);
        }
        Object end = after.get("planEndDate");
        if (end instanceof String s && StringUtils.isNotBlank(s)) {
            try {
                project.setPlanEndDate(new SimpleDateFormat("yyyy-MM-dd").parse(s));
            } catch (Exception ignored) {
                // 快照日期无法解析时保留原截止日期
            }
        }
        Object budget = after.get("totalBudgetAmount");
        if (budget instanceof Number n) {
            project.setTotalBudgetAmount(BigDecimal.valueOf(n.doubleValue()));
        }
    }

    private void fillProjectInfo(List<RpmProjectUpgradeVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Set<Long> ids = rows.stream().map(RpmProjectUpgradeVo::getProjectId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return;
        }
        List<RpmProject> projects = projectMapper.selectList(
            Wrappers.<RpmProject>lambdaQuery().in(RpmProject::getProjectId, ids));
        Map<Long, RpmProject> map = new HashMap<>();
        for (RpmProject p : projects) {
            map.put(p.getProjectId(), p);
        }
        for (RpmProjectUpgradeVo vo : rows) {
            RpmProject p = map.get(vo.getProjectId());
            if (p != null) {
                vo.setProjectName(p.getProjectName());
                vo.setProjectNo(p.getProjectNo());
            }
        }
    }

    private static RpmProjectUpgradeVo toVo(RpmProjectUpgrade row) {
        RpmProjectUpgradeVo vo = new RpmProjectUpgradeVo();
        vo.setUpgradeId(row.getUpgradeId());
        vo.setProjectId(row.getProjectId());
        vo.setPlanId(row.getPlanId());
        vo.setFromCategory(row.getFromCategory());
        vo.setToCategory(row.getToCategory());
        vo.setUpgradeReason(row.getUpgradeReason());
        vo.setBeforeSnapshot(row.getBeforeSnapshot());
        vo.setAfterSnapshot(row.getAfterSnapshot());
        vo.setUpgradeStatus(row.getUpgradeStatus());
        vo.setFlowInstanceId(row.getFlowInstanceId());
        vo.setApplyUserId(row.getApplyUserId());
        vo.setApplyTime(row.getApplyTime());
        vo.setFinishTime(row.getFinishTime());
        vo.setOldProjectNo(row.getOldProjectNo());
        vo.setRemark(row.getRemark());
        vo.setCreateTime(row.getCreateTime());
        return vo;
    }

    private RpmProject mustLockProject(Long projectId) {
        if (projectId == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        RpmProject project = projectMapper.selectByIdForUpdate(projectId);
        if (project == null) {
            throw RpmApprovalErrorMessages.projectNotFound();
        }
        return project;
    }

    private RpmProjectUpgrade mustGetForUpdate(Long upgradeId) {
        RpmProjectUpgrade row = upgradeMapper.selectByIdForUpdate(upgradeId);
        if (row == null) {
            throw RpmApprovalErrorMessages.requestNotFound();
        }
        return row;
    }

    private void assertUpgradeSubmitter(RpmProject p) {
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
        if (Objects.equals(uid, p.getLeaderUserId())
            || Objects.equals(uid, p.getCreateBy())
            || Objects.equals(uid, p.getApplicantUserId())) {
            return;
        }
        throw RpmApprovalErrorMessages.upgradeSubmitterForbidden();
    }

    /**
     * 升级不通过：按升级单 fromCategory 回退（C→B 回 C；B→A 回 B）。from 为空时回 C。
     */
    private void revertCategoryOnReject(RpmProjectUpgrade row, Long operatorId, Date now) {
        if (row.getProjectId() == null) {
            return;
        }
        RpmProject project = projectMapper.selectByIdForUpdate(row.getProjectId());
        if (project == null) {
            return;
        }
        String revert = RpmProjectCategoryPolicy.normalizeCategory(row.getFromCategory());
        if (StringUtils.isBlank(revert)) {
            revert = RpmProjectCategoryPolicy.CATEGORY_C;
        }
        if (Objects.equals(project.getProjectCategory(), revert)) {
            return;
        }
        String before = project.getProjectCategory();
        project.setProjectCategory(revert);
        projectMapper.updateById(project);
        projectStatusLogService.save(
            project, "PROJECT_FIELD", "project_category", before, revert,
            StringUtils.blankToDefault(row.getRemark(), "升类申报不通过，类别回退"),
            operatorId, now);
    }

    private void assertUpgradeDraftAccessible(RpmProjectUpgrade row) {
        if (row == null || !RpmProjectUpgradeStatus.isDraft(row.getUpgradeStatus())) {
            return;
        }
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            throw RpmApprovalErrorMessages.notLoggedIn();
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && roles.contains(ROLE_RPM_ADMIN)) {
            return;
        }
        Long uid = loginUser.getUserId();
        if (Objects.equals(uid, row.getApplyUserId()) || Objects.equals(uid, row.getCreateBy())) {
            return;
        }
        throw RpmApprovalErrorMessages.requestNotFound();
    }

    private void appendUpgradeDraftVisibilityFilter(LambdaQueryWrapper<RpmProjectUpgrade> lqw) {
        if (!LoginHelper.isLogin() || LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (loginUser == null) {
            return;
        }
        Set<String> roles = loginUser.getRolePermission();
        if (roles != null && roles.contains(ROLE_RPM_ADMIN)) {
            return;
        }
        Long uid = loginUser.getUserId();
        lqw.and(w -> w
            .ne(RpmProjectUpgrade::getUpgradeStatus, RpmProjectUpgradeStatus.DRAFT)
            .or(o -> o.eq(RpmProjectUpgrade::getUpgradeStatus, RpmProjectUpgradeStatus.DRAFT)
                .and(a -> a.eq(RpmProjectUpgrade::getApplyUserId, uid)
                    .or()
                    .eq(RpmProjectUpgrade::getCreateBy, uid))));
    }

    private static String formatDate(Date date) {
        if (date == null) {
            return null;
        }
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }
}
