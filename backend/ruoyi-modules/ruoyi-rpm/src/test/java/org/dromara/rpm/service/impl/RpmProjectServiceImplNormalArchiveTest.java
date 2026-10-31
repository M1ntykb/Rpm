package org.dromara.rpm.service.impl;

import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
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
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmHistoricalArchiveConstants;
import org.dromara.rpm.service.support.RpmProjectLifecycleErrorMessages;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 正常 SYSTEM 项目 COMPLETED → ARCHIVED 手动确认归档回归。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplNormalArchiveTest {

    private static final long PID = 610027L;
    private static final long ADMIN_UID = 9001L;

    @Mock
    private RpmProjectMapper baseMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private org.dromara.rpm.service.IRpmProjectDashboardService dashboardQueryService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectTraceService projectTraceService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectExportService projectExportService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectWorkflowCoordinator projectWorkflowCoordinator;
    @Mock
    private RpmProjectStatusLogService projectStatusLogService;
    @Mock
    private RpmProjectApprovalMapper projectApprovalMapper;
    @Mock
    private RpmProjectApplyMapper projectApplyMapper;
    @Mock
    private RpmBudgetExecutionMapper budgetExecutionMapper;
    @Mock
    private RpmProjectBudgetMapper projectBudgetMapper;
    @Mock
    private RpmProjectBudgetItemMapper projectBudgetItemMapper;
    @Mock
    private RpmProjectClosureMapper projectClosureMapper;
    @Mock
    private RpmProjectClosureRequestMapper projectClosureRequestMapper;
    @Mock
    private RpmProjectChangeMapper projectChangeMapper;
    @Mock
    private RpmProjectStatusRequestMapper projectStatusRequestMapper;
    @Mock
    private RpmProjectAcceptanceMapper projectAcceptanceMapper;
    @Mock
    private RpmAchievementMapper achievementMapper;
    @Mock
    private RpmProjectMilestoneMapper milestoneMapper;
    @Mock
    private RpmProjectMemberMapper projectMemberMapper;
    @Mock
    private RpmProjectFileMapper projectFileMapper;
    @Mock
    private RpmProjectDocTypeMapper projectDocTypeMapper;
    @Mock
    private IRpmApplyValidationService applyValidationService;
    @Mock
    private RpmSlaveTransactionHelper slaveTransactionHelper;
    @Mock
    private org.dromara.rpm.service.support.RpmHistoricalArchiveSupplementSessionStore supplementSessionStore;
    @Mock
    private org.dromara.rpm.service.support.RpmSysUserDeptMasterHelper sysUserDeptMasterHelper;
    @Mock
    private org.dromara.rpm.service.support.RpmProjectSpecialExtSupport specialExtSupport;
    @Mock
    private org.dromara.rpm.service.support.applyform.RpmApplyFormDataQualitySupport applyFormDataQualitySupport;

    @InjectMocks
    private RpmProjectServiceImpl projectService;

    @Test
    void confirmSystemArchive_wrongStatus_shouldThrow520841() {
        RpmProject p = systemProject(RpmProjectStatus.IN_PROGRESS);
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            ServiceException ex = assertThrows(ServiceException.class, () -> projectService.confirmSystemArchive(PID));
            assertEquals(RpmProjectLifecycleErrorMessages.CODE_ARCHIVE_COMPLETED_ONLY, ex.getCode());
        }
        verify(baseMapper, never()).updateById(any(RpmProject.class));
        verify(projectStatusLogService, never()).save(any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void confirmSystemArchive_managerRole_shouldThrow520843() {
        LoginUser user = new LoginUser();
        user.setUserId(2L);
        user.setRolePermission(Set.of("rpm_manager"));
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class, () -> projectService.confirmSystemArchive(PID));
            assertEquals(RpmProjectLifecycleErrorMessages.CODE_ARCHIVE_CONFIRM_FORBIDDEN, ex.getCode());
        }
        verify(baseMapper, never()).selectByIdForUpdate(any());
    }

    @Test
    void confirmSystemArchive_missingMaterials_shouldThrow520803() {
        RpmProject p = systemProject(RpmProjectStatus.COMPLETED);
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(projectClosureRequestMapper.selectCount(any())).thenReturn(1L);
        stubDocTypesPresent();
        when(projectFileMapper.selectCount(any())).thenReturn(0L);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            ServiceException ex = assertThrows(ServiceException.class, () -> projectService.confirmSystemArchive(PID));
            assertEquals(RpmProjectLifecycleErrorMessages.CODE_CLOSURE_FILES_MISSING, ex.getCode());
        }
        verify(baseMapper, never()).updateById(any(RpmProject.class));
    }

    @Test
    void confirmSystemArchive_alreadyArchived_shouldBeIdempotent() {
        RpmProject p = systemProject(RpmProjectStatus.ARCHIVED);
        p.setArchiveConfirmBy(1L);
        p.setArchiveConfirmTime(new Date(1_700_000_000_000L));
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            assertTrue(projectService.confirmSystemArchive(PID));
        }
        verify(baseMapper, never()).updateById(any(RpmProject.class));
        verify(projectStatusLogService, never()).save(any(), any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void confirmSystemArchive_success_shouldArchiveAndWriteStatusLog() {
        RpmProject p = systemProject(RpmProjectStatus.COMPLETED);
        Date actualEnd = new Date(1_720_000_000_000L);
        p.setActualEndDate(actualEnd);
        p.setProjectNo("HKYGS2026-C88");
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(projectClosureRequestMapper.selectCount(any())).thenReturn(1L);
        stubDocTypesPresent();
        when(projectFileMapper.selectCount(any())).thenReturn(1L);
        when(baseMapper.updateById(any(RpmProject.class))).thenReturn(1);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            assertTrue(projectService.confirmSystemArchive(PID));
        }

        ArgumentCaptor<RpmProject> cap = ArgumentCaptor.forClass(RpmProject.class);
        verify(baseMapper).updateById(cap.capture());
        RpmProject saved = cap.getValue();
        assertEquals(RpmProjectStatus.ARCHIVED, saved.getProjectStatus());
        assertEquals(ADMIN_UID, saved.getArchiveConfirmBy());
        assertEquals("HKYGS2026-C88", saved.getProjectNo());
        assertEquals(RpmHistoricalArchiveConstants.ENTRY_SOURCE_SYSTEM, saved.getEntrySource());
        assertEquals(actualEnd, saved.getActualEndDate());
        assertEquals(PID, saved.getProjectId());

        verify(projectStatusLogService).save(
            any(RpmProject.class),
            eq("PROJECT_STATUS"),
            eq("project_status"),
            eq(RpmProjectStatus.COMPLETED),
            eq(RpmProjectStatus.ARCHIVED),
            any(),
            eq(ADMIN_UID),
            any(Date.class));
    }

    @Test
    void confirmSystemArchive_historicalSource_shouldThrow520842() {
        RpmProject p = systemProject(RpmProjectStatus.COMPLETED);
        p.setEntrySource(RpmHistoricalArchiveConstants.ENTRY_SOURCE_HISTORICAL);
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            ServiceException ex = assertThrows(ServiceException.class, () -> projectService.confirmSystemArchive(PID));
            assertEquals(RpmProjectLifecycleErrorMessages.CODE_ARCHIVE_HISTORICAL_FORBIDDEN, ex.getCode());
        }
    }

    @Test
    void confirmSystemArchive_noApprovedClosure_shouldThrow520844() {
        RpmProject p = systemProject(RpmProjectStatus.COMPLETED);
        when(baseMapper.selectByIdForUpdate(PID)).thenReturn(p);
        when(projectClosureRequestMapper.selectCount(any())).thenReturn(0L);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            ServiceException ex = assertThrows(ServiceException.class, () -> projectService.confirmSystemArchive(PID));
            assertEquals(RpmProjectLifecycleErrorMessages.CODE_ARCHIVE_CLOSURE_NOT_APPROVED, ex.getCode());
        }
    }

    private static RpmProject systemProject(String status) {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setProjectStatus(status);
        p.setEntrySource(RpmHistoricalArchiveConstants.ENTRY_SOURCE_SYSTEM);
        p.setTenantId("000000");
        return p;
    }

    private void stubDocTypesPresent() {
        RpmProjectDocType listType = new RpmProjectDocType();
        listType.setDocTypeId(11L);
        listType.setTypeCode("ACCEPT_MATERIAL_LIST");
        listType.setTypeName("验收材料清单");
        listType.setStatus("0");
        RpmProjectDocType novelty = new RpmProjectDocType();
        novelty.setDocTypeId(12L);
        novelty.setTypeCode("TECH_NOVELTY_SEARCH");
        novelty.setTypeName("科技查新报告");
        novelty.setStatus("0");
        when(projectDocTypeMapper.selectList(any())).thenReturn(List.of(listType, novelty));
    }

    private static void stubAdmin(MockedStatic<LoginHelper> login) {
        LoginUser user = new LoginUser();
        user.setUserId(ADMIN_UID);
        user.setRolePermission(Set.of("rpm_admin"));
        login.when(LoginHelper::isSuperAdmin).thenReturn(false);
        login.when(LoginHelper::isLogin).thenReturn(true);
        login.when(LoginHelper::getUserId).thenReturn(ADMIN_UID);
        login.when(LoginHelper::getLoginUser).thenReturn(user);
    }
}
