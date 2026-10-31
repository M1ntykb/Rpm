package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectUpgrade;
import org.dromara.rpm.domain.bo.RpmProjectUpgradeBo;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.domain.constant.RpmProjectUpgradeStatus;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectUpgradeMapper;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.mapper.RpmApplyRuleMapper;
import org.dromara.rpm.mapper.RpmApplyValidateLogMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmProjectUpgradeWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import cn.hutool.extra.spring.SpringUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.context.support.GenericApplicationContext;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectUpgradeServiceImplTest {

    private static final long PID = 88L;
    private static final long UID = 7L;

    @BeforeAll
    static void initJsonUtilsObjectMapper() {
        // JsonUtils clinit 需要 Spring ObjectMapper；单测无 Boot 时预先注入
        GenericApplicationContext ctx = new GenericApplicationContext();
        ctx.registerBean("objectMapper", ObjectMapper.class, () -> new ObjectMapper());
        ctx.refresh();
        new SpringUtil().setApplicationContext(ctx);
    }

    @Mock
    private RpmProjectUpgradeMapper upgradeMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private IRpmApplyValidationService applyValidationService;
    @Mock
    private RpmProjectApplyMapper projectApplyMapperForValidation;
    @Mock
    private RpmApplyRuleMapper applyRuleMapperForValidation;
    @Mock
    private RpmApplyValidateLogMapper validateLogMapperForValidation;
    @Mock
    private RpmProjectUpgradeWorkflowSupport workflowSupport;
    @Mock
    private RpmWorkflowOutboxPublisher workflowOutboxPublisher;
    @Mock
    private RpmProjectStatusLogService projectStatusLogService;

    @InjectMocks
    private RpmProjectUpgradeServiceImpl upgradeService;

    @Test
    void insertDraft_crossLevel_shouldThrow520151() {
        RpmProject project = eligibleC();
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        RpmProjectUpgradeBo bo = new RpmProjectUpgradeBo();
        bo.setProjectId(PID);
        bo.setToCategory("A");
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> upgradeService.insertDraft(bo));
            assertEquals(RpmApprovalErrorMessages.CODE_UPGRADE_PATH_INVALID, ex.getCode());
        }
    }

    @Test
    void insertDraft_pendingExists_shouldThrow520150() {
        RpmProject project = eligibleC();
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(upgradeMapper.selectCount(any())).thenReturn(1L);
        RpmProjectUpgradeBo bo = new RpmProjectUpgradeBo();
        bo.setProjectId(PID);
        bo.setToCategory("B");
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> upgradeService.insertDraft(bo));
            assertEquals(RpmApprovalErrorMessages.CODE_UPGRADE_PENDING_EXISTS, ex.getCode());
        }
    }

    @Test
    void finishByWorkflow_pass_changesCategoryKeepsNoAndApplyStatus() {
        RpmProjectUpgrade row = new RpmProjectUpgrade();
        row.setUpgradeId(11L);
        row.setProjectId(PID);
        row.setFromCategory("C");
        row.setToCategory("B");
        row.setUpgradeStatus(RpmProjectUpgradeStatus.APPROVING);
        row.setUpgradeReason("升B");
        row.setOldProjectNo("HKYGS2026-C1");
        when(upgradeMapper.selectByIdForUpdate(11L)).thenReturn(row);
        when(upgradeMapper.updateById(any(RpmProjectUpgrade.class))).thenReturn(1);

        RpmProject project = eligibleC();
        project.setProjectNo("HKYGS2026-C1");
        project.setApplyStatus("2");
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(projectMapper.updateById(any(RpmProject.class))).thenReturn(1);

        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class);
             MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Supplier.class))).thenAnswer(inv -> {
                Supplier<?> supplier = inv.getArgument(0);
                return supplier.get();
            });
            login.when(LoginHelper::getUserId).thenReturn(UID);
            upgradeService.finishByWorkflow(11L, true, "pass", UID);
        }

        ArgumentCaptor<RpmProject> captor = ArgumentCaptor.forClass(RpmProject.class);
        verify(projectMapper).updateById(captor.capture());
        RpmProject updated = captor.getValue();
        assertEquals("B", updated.getProjectCategory());
        assertEquals("HKYGS2026-C1", updated.getProjectNo());
        assertEquals("2", updated.getApplyStatus());
        assertEquals(RpmProjectUpgradeStatus.APPROVED, row.getUpgradeStatus());
    }

    @Test
    void finishByWorkflow_reject_revertsCategoryToFrom() {
        RpmProjectUpgrade row = new RpmProjectUpgrade();
        row.setUpgradeId(12L);
        row.setProjectId(PID);
        row.setFromCategory("C");
        row.setToCategory("B");
        row.setUpgradeStatus(RpmProjectUpgradeStatus.APPROVING);
        when(upgradeMapper.selectByIdForUpdate(12L)).thenReturn(row);
        when(upgradeMapper.updateById(any(RpmProjectUpgrade.class))).thenReturn(1);

        RpmProject project = eligibleC();
        project.setProjectCategory("B");
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(projectMapper.updateById(any(RpmProject.class))).thenReturn(1);

        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Supplier.class))).thenAnswer(inv -> {
                Supplier<?> supplier = inv.getArgument(0);
                return supplier.get();
            });
            upgradeService.finishByWorkflow(12L, false, "驳回", UID);
        }
        assertEquals(RpmProjectUpgradeStatus.REJECTED, row.getUpgradeStatus());
        ArgumentCaptor<RpmProject> captor = ArgumentCaptor.forClass(RpmProject.class);
        verify(projectMapper).updateById(captor.capture());
        assertEquals("C", captor.getValue().getProjectCategory());
        assertEquals("2", captor.getValue().getApplyStatus());
    }

    @Test
    void submit_whenOpenOutbox_throwsBeforeEnqueue() {
        RpmProjectUpgrade row = new RpmProjectUpgrade();
        row.setUpgradeId(11L);
        row.setUpgradeStatus(RpmProjectUpgradeStatus.DRAFT);
        when(upgradeMapper.selectByIdForUpdate(11L)).thenReturn(row);
        doThrow(RpmApprovalErrorMessages.manualApprovalForbiddenByFlow())
            .when(workflowOutboxPublisher).assertNoOpenCommand(RpmWorkflowOutboxEntityType.UPGRADE, 11L);

        ServiceException ex = assertThrows(ServiceException.class, () -> upgradeService.submit(11L));
        assertEquals(RpmApprovalErrorMessages.CODE_MANUAL_APPROVAL_FORBIDDEN_BY_FLOW, ex.getCode());
        verify(workflowOutboxPublisher, never()).enqueue(any());
    }

    @Test
    void deleteDraft_nonDraft_shouldThrow520156() {
        RpmProjectUpgrade row = new RpmProjectUpgrade();
        row.setUpgradeId(11L);
        row.setProjectId(PID);
        row.setUpgradeStatus(RpmProjectUpgradeStatus.APPROVING);
        when(upgradeMapper.selectByIdForUpdate(11L)).thenReturn(row);
        ServiceException ex = assertThrows(ServiceException.class, () -> upgradeService.deleteDraft(11L));
        assertEquals(RpmApprovalErrorMessages.CODE_UPGRADE_DRAFT_ONLY, ex.getCode());
        verify(upgradeMapper, never()).deleteById(11L);
    }

    @Test
    void deleteDraft_ok_deletesRow() {
        RpmProjectUpgrade row = new RpmProjectUpgrade();
        row.setUpgradeId(11L);
        row.setProjectId(PID);
        row.setUpgradeStatus(RpmProjectUpgradeStatus.DRAFT);
        row.setApplyUserId(UID);
        when(upgradeMapper.selectByIdForUpdate(11L)).thenReturn(row);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(eligibleC());
        when(upgradeMapper.deleteById(11L)).thenReturn(1);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::isLogin).thenReturn(true);
            org.junit.jupiter.api.Assertions.assertTrue(upgradeService.deleteDraft(11L));
        }
        verify(upgradeMapper).deleteById(11L);
    }


    @Test
    void insertDraft_negativeBudget_shouldThrow520165() {
        RpmProject project = eligibleC();
        project.setTotalBudgetAmount(new BigDecimal("100"));
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        RpmProjectUpgradeBo bo = new RpmProjectUpgradeBo();
        bo.setProjectId(PID);
        bo.setToCategory("B");
        bo.setUpgradeReason("测试");
        bo.setTotalBudgetAmount(new BigDecimal("-1"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(UID);
            ServiceException ex = assertThrows(ServiceException.class, () -> upgradeService.insertDraft(bo));
            assertEquals(RpmApprovalErrorMessages.CODE_UPGRADE_BUDGET_INVALID, ex.getCode());
        }
        verify(upgradeMapper, never()).insert(any(RpmProjectUpgrade.class));
    }

    @Test
    void insertDraft_budgetOverPlanLimit_shouldReject() {
        RpmProject project = eligibleC();
        project.setTotalBudgetAmount(new BigDecimal("100"));
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        RpmApplyPlan plan = new RpmApplyPlan();
        plan.setPlanId(9L);
        plan.setPlanPurpose("UPGRADE");
        plan.setProjectCategory("B");
        plan.setPlanStatus("1");
        plan.setSingleBudgetLimit(new BigDecimal("500"));
        when(applyPlanMapper.selectById(9L)).thenReturn(plan);
        doThrow(new ServiceException("项目预算超过计划单项目上限", 520923))
            .when(applyValidationService).validateUpgradePlan(any(), any(), eq("B"));

        RpmProjectUpgradeBo bo = new RpmProjectUpgradeBo();
        bo.setProjectId(PID);
        bo.setToCategory("B");
        bo.setPlanId(9L);
        bo.setUpgradeReason("测试");
        bo.setTotalBudgetAmount(new BigDecimal("999"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(UID);
            ServiceException ex = assertThrows(ServiceException.class, () -> upgradeService.insertDraft(bo));
            assertEquals(520923, ex.getCode());
        }
        // 校验传入的是目标预算有效值而非原 project 预算
        org.mockito.ArgumentCaptor<RpmProject> cap = org.mockito.ArgumentCaptor.forClass(RpmProject.class);
        verify(applyValidationService).validateUpgradePlan(any(), cap.capture(), eq("B"));
        assertEquals(0, new BigDecimal("999").compareTo(cap.getValue().getTotalBudgetAmount()));
        verify(upgradeMapper, never()).insert(any(RpmProjectUpgrade.class));
    }

    @Test
    void insertDraft_nullBudget_keepsOriginalAndPassesValidation() {
        RpmProject project = eligibleC();
        project.setTotalBudgetAmount(new BigDecimal("200"));
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(upgradeMapper.selectCount(any())).thenReturn(0L);
        RpmApplyPlan plan = new RpmApplyPlan();
        plan.setPlanId(9L);
        when(applyPlanMapper.selectById(9L)).thenReturn(plan);
        doNothing().when(applyValidationService).validateUpgradePlan(any(), any(), eq("B"));
        when(upgradeMapper.insert(any(RpmProjectUpgrade.class))).thenAnswer(inv -> {
            RpmProjectUpgrade row = inv.getArgument(0);
            row.setUpgradeId(77L);
            return 1;
        });

        RpmProjectUpgradeBo bo = new RpmProjectUpgradeBo();
        bo.setProjectId(PID);
        bo.setToCategory("B");
        bo.setPlanId(9L);
        bo.setUpgradeReason("合法升类");
        // totalBudgetAmount 不设：沿用原值
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(UID);
            Long id = upgradeService.insertDraft(bo);
            assertEquals(77L, id);
        }
        org.mockito.ArgumentCaptor<RpmProject> cap = org.mockito.ArgumentCaptor.forClass(RpmProject.class);
        verify(applyValidationService).validateUpgradePlan(any(), cap.capture(), eq("B"));
        assertEquals(0, new BigDecimal("200").compareTo(cap.getValue().getTotalBudgetAmount()));
        org.mockito.ArgumentCaptor<RpmProjectUpgrade> rowCap = org.mockito.ArgumentCaptor.forClass(RpmProjectUpgrade.class);
        verify(upgradeMapper).insert(rowCap.capture());
        org.junit.jupiter.api.Assertions.assertTrue(rowCap.getValue().getAfterSnapshot().contains("200"));
        org.junit.jupiter.api.Assertions.assertFalse(rowCap.getValue().getAfterSnapshot().contains("-1"));
    }

    @Test
    void insertDraft_planEndBeforeStart_shouldThrow520166() {
        RpmProject project = eligibleC();
        project.setPlanStartDate(new Date(1_800_000_000_000L));
        project.setPlanEndDate(new Date(1_900_000_000_000L));
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        RpmProjectUpgradeBo bo = new RpmProjectUpgradeBo();
        bo.setProjectId(PID);
        bo.setToCategory("B");
        bo.setUpgradeReason("测试");
        bo.setPlanEndDate(new Date(1_700_000_000_000L));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(UID);
            ServiceException ex = assertThrows(ServiceException.class, () -> upgradeService.insertDraft(bo));
            assertEquals(RpmApprovalErrorMessages.CODE_UPGRADE_PLAN_END_INVALID, ex.getCode());
        }
        verify(upgradeMapper, never()).insert(any(RpmProjectUpgrade.class));
    }

    @Test
    void finishByWorkflow_negativeAfterSnapshot_shouldThrow520165() {
        RpmProjectUpgrade row = new RpmProjectUpgrade();
        row.setUpgradeId(11L);
        row.setProjectId(PID);
        row.setFromCategory("C");
        row.setToCategory("B");
        row.setUpgradeStatus(RpmProjectUpgradeStatus.APPROVING);
        row.setUpgradeReason("脏快照");
        row.setAfterSnapshot("{\"totalBudgetAmount\":-1}");
        when(upgradeMapper.selectByIdForUpdate(11L)).thenReturn(row);

        RpmProject project = eligibleC();
        project.setTotalBudgetAmount(new BigDecimal("100"));
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);

        try (MockedStatic<org.dromara.common.mybatis.helper.DataPermissionHelper> dp =
                 Mockito.mockStatic(org.dromara.common.mybatis.helper.DataPermissionHelper.class);
             MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            dp.when(() -> org.dromara.common.mybatis.helper.DataPermissionHelper.ignore(any(Supplier.class)))
                .thenAnswer(inv -> ((Supplier<?>) inv.getArgument(0)).get());
            login.when(LoginHelper::getUserId).thenReturn(UID);
            ServiceException ex = assertThrows(ServiceException.class,
                () -> upgradeService.finishByWorkflow(11L, true, "pass", UID));
            assertEquals(RpmApprovalErrorMessages.CODE_UPGRADE_BUDGET_INVALID, ex.getCode());
        }
        verify(projectMapper, never()).updateById(any(RpmProject.class));
    }


    @Test
    void finishByWorkflow_closedPlan_withRealValidation_shouldSucceed() {
        // 真实校验服务：计划已截止仍可办结（requireOpenWindow=false）
        RpmApplyValidationServiceImpl realValidation = new RpmApplyValidationServiceImpl(
            projectApplyMapperForValidation, applyPlanMapper, applyRuleMapperForValidation,
            validateLogMapperForValidation, projectMapper, null);
        ReflectionTestUtils.setField(upgradeService, "applyValidationService", realValidation);

        RpmProjectUpgrade row = new RpmProjectUpgrade();
        row.setUpgradeId(11L);
        row.setProjectId(PID);
        row.setPlanId(9L);
        row.setFromCategory("C");
        row.setToCategory("B");
        row.setUpgradeStatus(RpmProjectUpgradeStatus.APPROVING);
        row.setUpgradeReason("窗口内提交");
        row.setAfterSnapshot("{\"totalBudgetAmount\":120}");
        when(upgradeMapper.selectByIdForUpdate(11L)).thenReturn(row);
        when(upgradeMapper.updateById(any(RpmProjectUpgrade.class))).thenReturn(1);

        RpmApplyPlan plan = new RpmApplyPlan();
        plan.setPlanId(9L);
        plan.setPlanPurpose("UPGRADE");
        plan.setProjectCategory("B");
        plan.setPlanStatus("2"); // 已截止
        plan.setSingleBudgetLimit(new BigDecimal("500"));
        long now = System.currentTimeMillis();
        plan.setApplyStartTime(new Date(now - TimeUnit.DAYS.toMillis(20)));
        plan.setApplyEndTime(new Date(now - TimeUnit.DAYS.toMillis(1)));
        when(applyPlanMapper.selectById(9L)).thenReturn(plan);

        RpmProject project = eligibleC();
        project.setTotalBudgetAmount(new BigDecimal("100"));
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(projectMapper.updateById(any(RpmProject.class))).thenReturn(1);

        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class);
             MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Supplier.class))).thenAnswer(inv -> ((Supplier<?>) inv.getArgument(0)).get());
            login.when(LoginHelper::getUserId).thenReturn(UID);
            assertDoesNotThrow(() -> upgradeService.finishByWorkflow(11L, true, "pass", UID));
        }
        assertEquals(RpmProjectUpgradeStatus.APPROVED, row.getUpgradeStatus());
        verify(projectMapper).updateById(any(RpmProject.class));
    }

    @Test
    void finishByWorkflow_disabledPlan_withRealValidation_shouldSucceed() {
        RpmApplyValidationServiceImpl realValidation = new RpmApplyValidationServiceImpl(
            projectApplyMapperForValidation, applyPlanMapper, applyRuleMapperForValidation,
            validateLogMapperForValidation, projectMapper, null);
        ReflectionTestUtils.setField(upgradeService, "applyValidationService", realValidation);

        RpmProjectUpgrade row = new RpmProjectUpgrade();
        row.setUpgradeId(13L);
        row.setProjectId(PID);
        row.setPlanId(9L);
        row.setFromCategory("C");
        row.setToCategory("B");
        row.setUpgradeStatus(RpmProjectUpgradeStatus.APPROVING);
        row.setAfterSnapshot("{\"totalBudgetAmount\":80}");
        when(upgradeMapper.selectByIdForUpdate(13L)).thenReturn(row);
        when(upgradeMapper.updateById(any(RpmProjectUpgrade.class))).thenReturn(1);

        RpmApplyPlan plan = new RpmApplyPlan();
        plan.setPlanId(9L);
        plan.setPlanPurpose("UPGRADE");
        plan.setProjectCategory("B");
        plan.setPlanStatus("3"); // 停用/关闭
        plan.setSingleBudgetLimit(new BigDecimal("500"));
        when(applyPlanMapper.selectById(9L)).thenReturn(plan);

        RpmProject project = eligibleC();
        project.setTotalBudgetAmount(new BigDecimal("80"));
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(projectMapper.updateById(any(RpmProject.class))).thenReturn(1);

        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class);
             MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Supplier.class))).thenAnswer(inv -> ((Supplier<?>) inv.getArgument(0)).get());
            login.when(LoginHelper::getUserId).thenReturn(UID);
            assertDoesNotThrow(() -> upgradeService.finishByWorkflow(13L, true, "pass", UID));
        }
        assertEquals(RpmProjectUpgradeStatus.APPROVED, row.getUpgradeStatus());
    }

    @Test
    void insertDraft_withRealValidation_openWindow_shouldPass() {
        RpmApplyValidationServiceImpl realValidation = new RpmApplyValidationServiceImpl(
            projectApplyMapperForValidation, applyPlanMapper, applyRuleMapperForValidation,
            validateLogMapperForValidation, projectMapper, null);
        ReflectionTestUtils.setField(upgradeService, "applyValidationService", realValidation);

        RpmProject project = eligibleC();
        project.setTotalBudgetAmount(new BigDecimal("100"));
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(upgradeMapper.selectCount(any())).thenReturn(0L);

        RpmApplyPlan plan = new RpmApplyPlan();
        plan.setPlanId(9L);
        plan.setPlanPurpose("UPGRADE");
        plan.setProjectCategory("B");
        plan.setPlanStatus("1");
        plan.setCanFormalApply("Y");
        plan.setSingleBudgetLimit(new BigDecimal("500"));
        long now = System.currentTimeMillis();
        plan.setApplyStartTime(new Date(now - TimeUnit.DAYS.toMillis(1)));
        plan.setApplyEndTime(new Date(now + TimeUnit.DAYS.toMillis(7)));
        when(applyPlanMapper.selectById(9L)).thenReturn(plan);
        when(upgradeMapper.insert(any(RpmProjectUpgrade.class))).thenAnswer(inv -> {
            RpmProjectUpgrade row = inv.getArgument(0);
            row.setUpgradeId(88L);
            return 1;
        });

        RpmProjectUpgradeBo bo = new RpmProjectUpgradeBo();
        bo.setProjectId(PID);
        bo.setToCategory("B");
        bo.setPlanId(9L);
        bo.setUpgradeReason("窗口内提交");
        bo.setTotalBudgetAmount(new BigDecimal("120"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            login.when(LoginHelper::getUserId).thenReturn(UID);
            assertEquals(88L, upgradeService.insertDraft(bo));
        }
    }

    private static RpmProject eligibleC() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setProjectCategory("C");
        p.setProjectKind(RpmProjectKind.STANDARD);
        p.setApplyStatus("2");
        p.setProjectStatus("IN_PROGRESS");
        p.setLeaderUserId(UID);
        p.setCreateBy(UID);
        return p;
    }
}
