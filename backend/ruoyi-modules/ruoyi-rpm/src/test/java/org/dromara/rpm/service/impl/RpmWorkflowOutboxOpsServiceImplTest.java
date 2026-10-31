package org.dromara.rpm.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.domain.model.LoginUser;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectUpgrade;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.domain.constant.RpmProjectUpgradeStatus;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.domain.vo.RpmWorkflowOutboxAdminVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectUpgradeMapper;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmWorkflowOutboxDispatcher;
import org.dromara.rpm.support.RpmMybatisPlusLambdaTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RpmWorkflowOutboxOpsServiceImplTest {

    @Mock
    private RpmWorkflowOutboxMapper outboxMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectUpgradeMapper upgradeMapper;
    @Mock
    private RpmProjectStatusLogService projectStatusLogService;
    @Mock
    private RpmWorkflowOutboxDispatcher dispatcher;

    @InjectMocks
    private RpmWorkflowOutboxOpsServiceImpl opsService;

    @BeforeAll
    static void initLambdaCache() {
        RpmMybatisPlusLambdaTestSupport.init(RpmWorkflowOutbox.class, RpmProject.class, RpmProjectUpgrade.class);
    }

    @BeforeEach
    void stubUpdate() {
        when(outboxMapper.update(isNull(), any())).thenReturn(1);
        when(projectMapper.updateById(any(RpmProject.class))).thenReturn(1);
        when(upgradeMapper.updateById(any(RpmProjectUpgrade.class))).thenReturn(1);
    }

    @Test
    void adminVo_doesNotExposeLastErrorOrPayload() {
        Set<String> names = Arrays.stream(RpmWorkflowOutboxAdminVo.class.getDeclaredFields())
            .map(Field::getName)
            .collect(java.util.stream.Collectors.toSet());
        assertFalse(names.contains("lastError"));
        assertFalse(names.contains("payloadJson"));
        assertFalse(names.contains("claimToken"));
    }

    @Test
    void replay_deadToPending_resetsAttemptsAndDispatches() {
        RpmWorkflowOutbox dead = deadRow();
        dead.setLastError("IllegalStateException: boom");
        when(outboxMapper.selectByIdForUpdate(9L)).thenReturn(dead);
        RpmWorkflowOutbox pending = deadRow();
        pending.setStatus(RpmWorkflowOutboxStatus.PENDING);
        pending.setAttemptCount(0);
        pending.setLastError("should-not-leak");
        when(outboxMapper.selectById(9L)).thenReturn(pending);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            RpmWorkflowOutboxAdminVo vo = opsService.replay(9L, true);
            assertEquals(RpmWorkflowOutboxStatus.PENDING, vo.getStatus());
            assertNull(getFieldIfPresent(vo, "lastError"));
        }

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Wrapper<RpmWorkflowOutbox>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(outboxMapper).update(isNull(), captor.capture());
        String sqlSet = ((com.baomidou.mybatisplus.core.conditions.AbstractWrapper<?, ?, ?>) captor.getValue()).getSqlSet();
        assertTrue(sqlSet.contains("status"));
        verify(dispatcher).processAfterCommit(9L);
    }

    @Test
    void replay_processingCommandCannotBeStolen() {
        RpmWorkflowOutbox row = deadRow();
        row.setStatus(RpmWorkflowOutboxStatus.PROCESSING);
        when(outboxMapper.selectByIdForUpdate(9L)).thenReturn(row);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            ServiceException ex = assertThrows(ServiceException.class, () -> opsService.replay(9L, true));
            assertEquals(RpmApprovalErrorMessages.CODE_OUTBOX_NOT_DEAD, ex.getCode());
        }
        verify(dispatcher, never()).processAfterCommit(any());
    }

    @Test
    void replay_failedCommandPreservesExistingFlowAndSchedulesWriteBack() {
        RpmWorkflowOutbox row = deadRow();
        row.setStatus(RpmWorkflowOutboxStatus.FAILED);
        row.setFlowInstanceId(901L);
        when(outboxMapper.selectByIdForUpdate(9L)).thenReturn(row);
        when(outboxMapper.selectById(9L)).thenReturn(row);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            opsService.replay(9L, false);
        }
        assertEquals(901L, row.getFlowInstanceId());
        verify(dispatcher).processAfterCommit(9L);
        verify(projectMapper, never()).updateById(any(RpmProject.class));
    }

    @Test
    void replay_pendingCommandCanRecoverMissedInitialDispatch() {
        RpmWorkflowOutbox row = deadRow();
        row.setStatus(RpmWorkflowOutboxStatus.PENDING);
        row.setAttemptCount(0);
        when(outboxMapper.selectByIdForUpdate(9L)).thenReturn(row);
        when(outboxMapper.selectById(9L)).thenReturn(row);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            opsService.replay(9L, false);
        }
        verify(dispatcher).processAfterCommit(9L);
    }

    @Test
    void replay_successfulCommandMustNotReopen() {
        RpmWorkflowOutbox row = deadRow();
        row.setStatus(RpmWorkflowOutboxStatus.SUCCEEDED);
        when(outboxMapper.selectByIdForUpdate(9L)).thenReturn(row);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            assertThrows(ServiceException.class, () -> opsService.replay(9L, true));
        }
        verify(dispatcher, never()).processAfterCommit(any());
    }

    @Test
    void revert_preApply_returnsToDraftAndReleasesKey() {
        RpmWorkflowOutbox dead = deadRow();
        when(outboxMapper.selectByIdForUpdate(9L)).thenReturn(dead);
        RpmProject project = new RpmProject();
        project.setProjectId(10L);
        project.setApplyStatus("1");
        when(projectMapper.selectByIdForUpdate(10L)).thenReturn(project);
        RpmWorkflowOutbox reverted = deadRow();
        reverted.setStatus(RpmWorkflowOutboxStatus.REVERTED);
        when(outboxMapper.selectById(9L)).thenReturn(reverted);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            RpmWorkflowOutboxAdminVo vo = opsService.revertBusiness(9L);
            assertEquals(RpmWorkflowOutboxStatus.REVERTED, vo.getStatus());
        }
        assertEquals("0", project.getApplyStatus());
        verify(projectStatusLogService).save(eq(project), eq("APPLY_STATUS"), eq("apply_status"),
            eq("1"), eq("0"), any(), any(), any());
    }

    @Test
    void revert_formalApply_returnsToPreAndPreparing() {
        RpmWorkflowOutbox dead = deadRow();
        when(outboxMapper.selectByIdForUpdate(9L)).thenReturn(dead);
        RpmProject project = new RpmProject();
        project.setProjectId(10L);
        project.setApplyStatus("2");
        project.setProjectStatus(RpmProjectStatus.APPROVING);
        when(projectMapper.selectByIdForUpdate(10L)).thenReturn(project);
        when(outboxMapper.selectById(9L)).thenReturn(dead);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            opsService.revertBusiness(9L);
        }
        assertEquals("1", project.getApplyStatus());
        assertEquals(RpmProjectStatus.PREPARING, project.getProjectStatus());
    }

    @Test
    void revert_upgradeApproving_returnsToDraft() {
        RpmWorkflowOutbox dead = deadRow();
        dead.setEntityType(RpmWorkflowOutboxEntityType.UPGRADE.name());
        dead.setEntityId(44L);
        when(outboxMapper.selectByIdForUpdate(9L)).thenReturn(dead);
        RpmProjectUpgrade upgrade = new RpmProjectUpgrade();
        upgrade.setUpgradeId(44L);
        upgrade.setUpgradeStatus(RpmProjectUpgradeStatus.APPROVING);
        when(upgradeMapper.selectByIdForUpdate(44L)).thenReturn(upgrade);
        when(projectMapper.selectById(10L)).thenReturn(new RpmProject());
        when(outboxMapper.selectById(9L)).thenReturn(dead);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            opsService.revertBusiness(9L);
        }
        assertEquals(RpmProjectUpgradeStatus.DRAFT, upgrade.getUpgradeStatus());
    }

    @Test
    void revert_whenFlowInstancePresent_throws520163() {
        RpmWorkflowOutbox dead = deadRow();
        dead.setFlowInstanceId(99L);
        when(outboxMapper.selectByIdForUpdate(9L)).thenReturn(dead);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            ServiceException ex = assertThrows(ServiceException.class, () -> opsService.revertBusiness(9L));
            assertEquals(RpmApprovalErrorMessages.CODE_OUTBOX_HAS_FLOW_INSTANCE, ex.getCode());
        }
    }

    @Test
    void forbiddenUser_throws520164() {
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isLogin).thenReturn(true);
            login.when(LoginHelper::isSuperAdmin).thenReturn(false);
            LoginUser user = new LoginUser();
            user.setRolePermission(Set.of("rpm_manager"));
            login.when(LoginHelper::getLoginUser).thenReturn(user);
            ServiceException ex = assertThrows(ServiceException.class, () -> opsService.replay(9L, true));
            assertEquals(RpmApprovalErrorMessages.CODE_OUTBOX_OPS_FORBIDDEN, ex.getCode());
        }
    }

    @Test
    void listDead_mapsWithoutLastError() {
        RpmWorkflowOutbox dead = deadRow();
        dead.setLastError("secret-stack");
        Page<RpmWorkflowOutbox> page = new Page<>(1, 10, 1);
        page.setRecords(List.of(dead));
        when(outboxMapper.selectPage(any(IPage.class), any())).thenReturn(page);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            stubAdmin(login);
            var table = opsService.listDead(new PageQuery(10, 1));
            assertEquals(1, table.getRows().size());
            assertEquals(9L, table.getRows().get(0).getOutboxId());
            assertNull(getFieldIfPresent(table.getRows().get(0), "lastError"));
        }
    }

    private static void stubAdmin(MockedStatic<LoginHelper> login) {
        login.when(LoginHelper::isLogin).thenReturn(true);
        login.when(LoginHelper::isSuperAdmin).thenReturn(true);
        login.when(LoginHelper::getUserId).thenReturn(1L);
    }

    private static Object getFieldIfPresent(Object target, String name) {
        try {
            Field f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (NoSuchFieldException ex) {
            return null;
        } catch (IllegalAccessException ex) {
            throw new RuntimeException(ex);
        }
    }

    private static RpmWorkflowOutbox deadRow() {
        RpmWorkflowOutbox row = new RpmWorkflowOutbox();
        row.setOutboxId(9L);
        row.setProjectId(10L);
        row.setEntityId(10L);
        row.setEntityType(RpmWorkflowOutboxEntityType.PROJECT.name());
        row.setStatus(RpmWorkflowOutboxStatus.DEAD);
        row.setAttemptCount(8);
        row.setLastError("internal");
        row.setPayloadJson("{}");
        return row;
    }
}
