package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.satoken.utils.LoginHelper;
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
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmProjectUpgradeWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectUpgradeServiceImplTest {

    private static final long PID = 88L;
    private static final long UID = 7L;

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
