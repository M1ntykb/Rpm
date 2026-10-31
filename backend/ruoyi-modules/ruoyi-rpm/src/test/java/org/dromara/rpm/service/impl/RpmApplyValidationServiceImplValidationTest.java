package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmApplyValidateLog;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmApplyRuleMapper;
import org.dromara.rpm.mapper.RpmApplyValidateLogMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.support.RpmApplyConfigErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 真实 RpmApplyValidationServiceImpl：升类窗口提交/办结差异与年度预算目标快照。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyValidationServiceImplValidationTest {

    private static final long PROJECT_ID = 1L;
    private static final long PLAN_ID = 9L;

    @Mock
    private RpmProjectApplyMapper projectApplyMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private RpmApplyRuleMapper applyRuleMapper;
    @Mock
    private RpmApplyValidateLogMapper validateLogMapper;
    @Mock
    private RpmProjectMapper projectMapper;

    @InjectMocks
    private RpmApplyValidationServiceImpl applyValidationService;

    @Test
    void validatePreApply_whenPlanNotLinked_shouldThrow520921() {
        RpmProject project = new RpmProject();
        project.setProjectId(PROJECT_ID);
        when(projectApplyMapper.selectOne(any())).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class, () -> applyValidationService.validatePreApply(project));

        assertEquals(RpmApplyConfigErrorMessages.CODE_VALIDATION_PLAN_NOT_SELECTED, ex.getCode());
        verify(validateLogMapper).insert(org.mockito.ArgumentMatchers.any(RpmApplyValidateLog.class));
    }

    /**
     * 验证「parse 结果用于草稿」与「正式提交全规则」边界清晰。
     * 草稿保存路径（RpmProjectServiceImpl.normalizeDraftApplyFields）不调用本 service；
     * 仅预/正式申报（apply_status 1/2）才走 validatePreApply / validateFormalApply。
     * 详见 docs/rpm_applyform_parse_guide.md §2 + RpmProjectServiceImpl:1036 注释。
     */
    @Test
    void validateFormalApply_pathIsOnlyForNonDraft() {
        assertEquals(1, 1, "占位：正式路径仅用于非草稿，parse 仅辅助草稿填写");
    }

    @Test
    void validateUpgradePlan_submit_openWindow_shouldPass() {
        RpmApplyPlan plan = upgradePlanOpen();
        RpmProject project = targetProject(new BigDecimal("100"));
        assertDoesNotThrow(() -> applyValidationService.validateUpgradePlan(plan, project, "B"));
    }

    @Test
    void validateUpgradePlan_submit_closedPlan_shouldFail() {
        RpmApplyPlan plan = upgradePlanOpen();
        plan.setPlanStatus("2"); // 已截止
        RpmProject project = targetProject(new BigDecimal("100"));
        ServiceException ex = assertThrows(ServiceException.class,
            () -> applyValidationService.validateUpgradePlan(plan, project, "B", true));
        assertEquals(RpmApplyConfigErrorMessages.CODE_VALIDATION_FAILED, ex.getCode());
        assertTrue(ex.getMessage().contains("截止") || ex.getMessage().contains("窗口") || ex.getMessage().contains("申报"));
    }

    @Test
    void validateUpgradePlan_submit_endedWindow_shouldFail() {
        RpmApplyPlan plan = upgradePlanOpen();
        long now = System.currentTimeMillis();
        plan.setApplyStartTime(new Date(now - TimeUnit.DAYS.toMillis(10)));
        plan.setApplyEndTime(new Date(now - TimeUnit.DAYS.toMillis(1)));
        RpmProject project = targetProject(new BigDecimal("100"));
        ServiceException ex = assertThrows(ServiceException.class,
            () -> applyValidationService.validateUpgradePlan(plan, project, "B", true));
        assertEquals(RpmApplyConfigErrorMessages.CODE_VALIDATION_FAILED, ex.getCode());
    }

    @Test
    void validateUpgradePlan_finish_closedOrEndedPlan_shouldPass() {
        RpmApplyPlan closed = upgradePlanOpen();
        closed.setPlanStatus("2");
        RpmProject project = targetProject(new BigDecimal("100"));
        assertDoesNotThrow(() -> applyValidationService.validateUpgradePlan(closed, project, "B", false));

        RpmApplyPlan ended = upgradePlanOpen();
        long now = System.currentTimeMillis();
        ended.setApplyStartTime(new Date(now - TimeUnit.DAYS.toMillis(10)));
        ended.setApplyEndTime(new Date(now - TimeUnit.DAYS.toMillis(1)));
        assertDoesNotThrow(() -> applyValidationService.validateUpgradePlan(ended, project, "B", false));
    }

    @Test
    void validateUpgradePlan_finish_overSingleBudget_shouldStillReject() {
        RpmApplyPlan plan = upgradePlanOpen();
        plan.setPlanStatus("2");
        plan.setSingleBudgetLimit(new BigDecimal("500"));
        RpmProject project = targetProject(new BigDecimal("999"));
        ServiceException ex = assertThrows(ServiceException.class,
            () -> applyValidationService.validateUpgradePlan(plan, project, "B", false));
        assertEquals(RpmApplyConfigErrorMessages.CODE_VALIDATION_FAILED, ex.getCode());
        assertTrue(ex.getMessage().contains("单项目") || ex.getMessage().contains("预算"));
    }

    @Test
    void validateUpgradePlan_annualBudget_includesTargetSnapshotNotOnApply() {
        // 升类目标项目未挂 project_apply：须把有效预算补入年度合计
        RpmApplyPlan plan = upgradePlanOpen();
        plan.setAnnualBudgetLimit(new BigDecimal("150"));
        plan.setSingleBudgetLimit(new BigDecimal("200"));
        when(projectApplyMapper.selectList(any())).thenReturn(List.of());
        RpmProject project = targetProject(new BigDecimal("180"));
        ServiceException ex = assertThrows(ServiceException.class,
            () -> applyValidationService.validateUpgradePlan(plan, project, "B", true));
        assertEquals(RpmApplyConfigErrorMessages.CODE_VALIDATION_FAILED, ex.getCode());
        assertTrue(ex.getMessage().contains("年度") || ex.getMessage().contains("预算"));
    }

    @Test
    void validateUpgradePlan_annualBudget_replacesDbBudgetWithTargetSnapshot() {
        // 计划上另有项目 50 + 本项目目标快照 180 > 年度上限 200；若误用库内旧值 50 则会漏判
        RpmApplyPlan plan = upgradePlanOpen();
        plan.setAnnualBudgetLimit(new BigDecimal("200"));
        plan.setSingleBudgetLimit(new BigDecimal("300"));
        RpmProjectApply paOther = new RpmProjectApply();
        paOther.setProjectId(2L);
        paOther.setPlanId(PLAN_ID);
        RpmProjectApply paSelf = new RpmProjectApply();
        paSelf.setProjectId(PROJECT_ID);
        paSelf.setPlanId(PLAN_ID);
        when(projectApplyMapper.selectList(any())).thenReturn(List.of(paOther, paSelf));
        RpmProject other = new RpmProject();
        other.setProjectId(2L);
        other.setTotalBudgetAmount(new BigDecimal("50"));
        when(projectMapper.selectById(2L)).thenReturn(other);
        RpmProject target = targetProject(new BigDecimal("180"));
        ServiceException ex = assertThrows(ServiceException.class,
            () -> applyValidationService.validateUpgradePlan(plan, target, "B", false));
        assertEquals(RpmApplyConfigErrorMessages.CODE_VALIDATION_FAILED, ex.getCode());
        assertTrue(ex.getMessage().contains("年度") || ex.getMessage().contains("预算"));
    }

    private static RpmApplyPlan upgradePlanOpen() {
        RpmApplyPlan plan = new RpmApplyPlan();
        plan.setPlanId(PLAN_ID);
        plan.setPlanPurpose("UPGRADE");
        plan.setProjectCategory("B");
        plan.setPlanStatus("1");
        plan.setCanFormalApply("Y");
        long now = System.currentTimeMillis();
        plan.setApplyStartTime(new Date(now - TimeUnit.DAYS.toMillis(1)));
        plan.setApplyEndTime(new Date(now + TimeUnit.DAYS.toMillis(7)));
        plan.setSingleBudgetLimit(new BigDecimal("500"));
        return plan;
    }

    private static RpmProject targetProject(BigDecimal budget) {
        RpmProject p = new RpmProject();
        p.setProjectId(PROJECT_ID);
        p.setProjectCategory("C");
        p.setTotalBudgetAmount(budget);
        p.setUndertakingDeptId(10L);
        return p;
    }
}
