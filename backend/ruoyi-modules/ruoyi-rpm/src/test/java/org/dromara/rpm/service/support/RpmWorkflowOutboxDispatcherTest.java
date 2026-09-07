package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.dto.StartProcessReturnDTO;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmWorkflowOutboxDispatcherTest {

    @Mock
    private RpmWorkflowOutboxMapper outboxMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectClosureRequestMapper closureRequestMapper;
    @Mock
    private RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;

    @InjectMocks
    private RpmWorkflowOutboxDispatcher dispatcher;

    @Test
    void dispatchAfterCommitOrNow_withoutTx_shouldStartImmediately() {
        RpmWorkflowOutbox row = pendingRow(1L, 0);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        StartProcessReturnDTO ret = new StartProcessReturnDTO();
        ret.setProcessInstanceId(88001L);
        when(workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(any())).thenReturn(ret);
        RpmProject project = new RpmProject();
        project.setProjectId(101L);
        when(projectMapper.selectById(101L)).thenReturn(project);

        Long instanceId;
        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Supplier.class))).thenAnswer(inv ->
                inv.getArgument(0, Supplier.class).get());
            instanceId = dispatcher.dispatchAfterCommitOrNow(row);
        }

        assertEquals(88001L, instanceId);
        assertEquals(RpmWorkflowOutboxStatus.SUCCEEDED, row.getOutboxStatus());
        assertEquals(88001L, row.getFlowInstanceId());
        assertEquals(88001L, project.getFlowInstanceId());
    }

    @Test
    void dispatch_alreadySucceeded_shouldSkipStart() {
        RpmWorkflowOutbox row = new RpmWorkflowOutbox();
        row.setOutboxId(2L);
        row.setOutboxStatus(RpmWorkflowOutboxStatus.SUCCEEDED);
        row.setFlowInstanceId(9L);
        when(outboxMapper.selectById(2L)).thenReturn(row);

        Long instanceId;
        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Supplier.class))).thenAnswer(inv ->
                inv.getArgument(0, Supplier.class).get());
            instanceId = dispatcher.dispatch(2L);
        }

        assertEquals(9L, instanceId);
        verify(workflowMasterTransactionHelper, never()).startWorkFlowInNewMasterTransaction(any());
    }

    @Test
    void dispatch_startFailed_shouldMarkFailedWithBackoff() {
        RpmWorkflowOutbox row = pendingRow(3L, 0);
        when(outboxMapper.selectById(3L)).thenReturn(row);
        when(workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(any()))
            .thenThrow(new IllegalStateException("wf down"));

        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Supplier.class))).thenAnswer(inv ->
                inv.getArgument(0, Supplier.class).get());
            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> dispatcher.dispatch(3L));
            assertEquals("wf down", ex.getMessage());
        }

        assertEquals(RpmWorkflowOutboxStatus.FAILED, row.getOutboxStatus());
        assertEquals(1, row.getAttemptCount());
    }

    @Test
    void dispatch_maxAttempts_shouldDeadLetter() {
        RpmWorkflowOutbox row = pendingRow(4L, 7);
        when(outboxMapper.selectById(4L)).thenReturn(row);
        when(workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(any()))
            .thenThrow(new IllegalStateException("wf down"));

        try (MockedStatic<DataPermissionHelper> dp = Mockito.mockStatic(DataPermissionHelper.class)) {
            dp.when(() -> DataPermissionHelper.ignore(any(Supplier.class))).thenAnswer(inv ->
                inv.getArgument(0, Supplier.class).get());
            assertThrows(IllegalStateException.class, () -> dispatcher.dispatch(4L));
        }

        assertEquals(RpmWorkflowOutboxStatus.DEAD, row.getOutboxStatus());
        assertEquals(8, row.getAttemptCount());
    }

    private static RpmWorkflowOutbox pendingRow(long id, int attempts) {
        RpmWorkflowOutbox row = new RpmWorkflowOutbox();
        row.setOutboxId(id);
        row.setAggregateType(RpmWorkflowOutbox.AGGREGATE_PROJECT);
        row.setAggregateId(101L);
        row.setProjectId(101L);
        row.setFlowCode("rpm_project_pre_apply");
        row.setBusinessId("101:rpm_project_pre_apply:1");
        row.setPayloadJson("{\"projectId\":101}");
        row.setOutboxStatus(RpmWorkflowOutboxStatus.PENDING);
        row.setAttemptCount(attempts);
        return row;
    }
}
