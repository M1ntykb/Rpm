package org.dromara.rpm.service.support;

import com.baomidou.mybatisplus.core.conditions.AbstractWrapper;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.plugins.InterceptorIgnoreHelper;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.domain.dto.StartProcessReturnDTO;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.service.WorkflowService;
import org.dromara.common.tenant.helper.TenantHelper;
import org.dromara.rpm.config.RpmWorkflowOutboxProperties;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.dromara.rpm.support.RpmMybatisPlusLambdaTestSupport;
import org.dromara.workflow.common.constant.FlowConstant;
import org.dromara.workflow.service.IFlwInstanceService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.ObjectProvider;

import java.math.BigDecimal;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RpmWorkflowOutboxConsumerTest {

    @Mock
    private RpmWorkflowOutboxMapper outboxMapper;
    @Mock
    private WorkflowService workflowService;
    @Mock
    private ObjectProvider<IFlwInstanceService> instanceServiceProvider;
    @Mock
    private IFlwInstanceService instanceService;
    @Mock
    private RpmWorkflowOutboxWriteBack writeBack;
    @Mock
    private RpmSlaveTransactionHelper slaveTransactionHelper;

    private RpmWorkflowOutboxProperties properties;
    private RpmWorkflowOutboxConsumer consumer;

    @BeforeAll
    static void initLambdaCache() {
        RpmMybatisPlusLambdaTestSupport.init(RpmWorkflowOutbox.class);
    }

    @BeforeEach
    void setUp() {
        properties = new RpmWorkflowOutboxProperties();
        RpmWorkflowMasterTransactionHelper helper = new RpmWorkflowMasterTransactionHelper(workflowService, instanceServiceProvider);
        doAnswer(inv -> {
            inv.getArgument(0, Runnable.class).run();
            return null;
        }).when(slaveTransactionHelper).runInNewSlaveTransaction(any());
        consumer = new RpmWorkflowOutboxConsumer(outboxMapper, properties, helper, writeBack, slaveTransactionHelper);
        when(outboxMapper.update(isNull(), any())).thenReturn(1);
        when(writeBack.projectExists(any())).thenReturn(true);
        when(outboxMapper.selectByIdForUpdate(any())).thenAnswer(invocation ->
            outboxMapper.selectById(invocation.getArgument(0, Long.class)));
    }

    @Test
    void processStartDoesNotCreateWorkflowAfterDeletionHasCommitted() {
        RpmWorkflowOutbox row = pendingRow();
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(outboxMapper.exists(any())).thenReturn(true);

        assertFalse(consumer.processById(1L));

        verify(workflowService, never()).startCompleteTask(any());
        verify(writeBack, never()).writeFlowInstanceId(any(), any(), any());
        assertTrue(lastUpdateSets(RpmWorkflowOutboxStatus.CANCELLED));
    }

    @Test
    void processStartRecoversAndCancelsForProjectsDeletedBeforeCleanupWasIntroduced() {
        RpmWorkflowOutbox row = pendingRow();
        row.setFlowInstanceId(9001L);
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(writeBack.projectExists(10L)).thenReturn(false);
        when(instanceServiceProvider.getObject()).thenReturn(instanceService);

        assertFalse(consumer.processById(1L));

        verify(instanceService).closeRemovedProjectInstances(10L, Set.of(9001L), Set.of(row.getBusinessId()), 7L);
        verify(workflowService, never()).startCompleteTask(any());
        assertTrue(lastUpdateSets(RpmWorkflowOutboxStatus.CANCELLED));
    }

    @Test
    void processDeletionClosesExistingWorkflowsAndCancelsUnresolvedStartCommands() {
        RpmWorkflowOutbox start = pendingRow();
        start.setFlowInstanceId(9001L);
        RpmWorkflowOutbox deletion = pendingRow();
        deletion.setEntityType(RpmWorkflowOutboxEntityType.PROJECT_DELETE.name());
        StartProcessDTO payload = sampleDto();
        payload.getVariables().put(RpmProjectWorkflowDeletion.INSTANCE_IDS, List.of("9002"));
        deletion.setPayloadJson(RpmWorkflowOutboxPayloadCodec.encode(payload));
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(deletion);
        when(outboxMapper.selectProjectStartCommandsForUpdate(10L)).thenReturn(List.of(start));
        when(instanceServiceProvider.getObject()).thenReturn(instanceService);

        assertTrue(consumer.processById(1L));

        verify(instanceService).closeRemovedProjectInstances(10L, Set.of(9001L, 9002L), Set.of(start.getBusinessId()), 7L);
        verify(workflowService, never()).startCompleteTask(any());
        verify(writeBack, never()).writeFlowInstanceId(any(), any(), any());
        ArgumentCaptor<Wrapper<RpmWorkflowOutbox>> updates = ArgumentCaptor.forClass(Wrapper.class);
        verify(outboxMapper, times(2)).update(isNull(), updates.capture());
        assertTrue(wrapperValues(updates.getAllValues().getFirst()).containsValue(RpmWorkflowOutboxStatus.CANCELLED));
        assertTrue(lastUpdateSets(RpmWorkflowOutboxStatus.SUCCEEDED));
    }

    @Test
    void process_backgroundWriteBackIgnoresUserScopeButKeepsTenantFilter() {
        RpmWorkflowOutbox row = pendingRow();
        row.setFlowInstanceId(9001L);
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        doAnswer(invocation -> {
            assertTrue(InterceptorIgnoreHelper.willIgnoreDataPermission("rpm.writeBack"));
            assertFalse(InterceptorIgnoreHelper.willIgnoreTenantLine("rpm.writeBack"));
            return null;
        }).when(writeBack).writeFlowInstanceId(RpmWorkflowOutboxEntityType.PROJECT, 10L, 9001L);

        assertTrue(consumer.processById(1L));
        assertFalse(InterceptorIgnoreHelper.willIgnoreDataPermission("rpm.writeBack"));
        assertFalse(InterceptorIgnoreHelper.willIgnoreTenantLine("rpm.writeBack"));
    }

    @Test
    void process_failedBackgroundWriteBackRestoresPermissionContext() {
        RpmWorkflowOutbox row = pendingRow();
        row.setFlowInstanceId(9001L);
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        doAnswer(invocation -> {
            assertTrue(InterceptorIgnoreHelper.willIgnoreDataPermission("rpm.writeBack"));
            throw new IllegalStateException("write-back failed");
        }).when(writeBack).writeFlowInstanceId(RpmWorkflowOutboxEntityType.PROJECT, 10L, 9001L);

        assertFalse(consumer.processById(1L));
        assertFalse(InterceptorIgnoreHelper.willIgnoreDataPermission("rpm.writeBack"));
        assertFalse(InterceptorIgnoreHelper.willIgnoreTenantLine("rpm.writeBack"));
    }

    @Test
    void process_writeBackFailure_thenRetry_doesNotStartSecondFlow() {
        RpmWorkflowOutbox row = pendingRow();
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(workflowService.getInstanceIdByBusinessId("10:rpm_project_approval:1")).thenReturn(null);
        when(workflowService.startCompleteTask(any())).thenAnswer(inv -> {
            when(workflowService.getInstanceIdByBusinessId("10:rpm_project_approval:1")).thenReturn(9001L);
            return true;
        });
        doThrow(new IllegalStateException("slave update failed"))
            .doNothing()
            .when(writeBack).writeFlowInstanceId(eq(RpmWorkflowOutboxEntityType.PROJECT), eq(10L), eq(9001L));

        assertFalse(consumer.processById(1L));
        row.setFlowInstanceId(9001L);
        assertTrue(consumer.processById(1L));

        verify(workflowService, times(1)).startCompleteTask(any());
        verify(writeBack, times(2)).writeFlowInstanceId(RpmWorkflowOutboxEntityType.PROJECT, 10L, 9001L);
    }

    @Test
    void process_duplicatePending_reusesExistingInstance() {
        RpmWorkflowOutbox row = pendingRow();
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(workflowService.getInstanceIdByBusinessId("10:rpm_project_approval:1")).thenReturn(9001L);
        when(workflowService.getBusinessStatus("10:rpm_project_approval:1"))
            .thenReturn(BusinessStatusEnum.WAITING.getStatus());

        assertTrue(consumer.processById(1L));

        verify(workflowService, never()).startCompleteTask(any());
        verify(writeBack).writeFlowInstanceId(RpmWorkflowOutboxEntityType.PROJECT, 10L, 9001L);
    }

    @Test
    void process_existingFlowInstanceId_skipsStartAndOnlyWritesBack() {
        RpmWorkflowOutbox row = pendingRow();
        row.setFlowInstanceId(9001L);
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);

        assertTrue(consumer.processById(1L));

        verify(workflowService, never()).startCompleteTask(any());
        verify(writeBack).writeFlowInstanceId(RpmWorkflowOutboxEntityType.PROJECT, 10L, 9001L);
        assertTrue(lastUpdateSets(RpmWorkflowOutboxStatus.SUCCEEDED));
    }

    @Test
    void process_secondClaimReturnsZero_doesNotStartAgain() {
        RpmWorkflowOutbox row = pendingRow();
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1, 0);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(null);
        when(workflowService.startCompleteTask(any())).thenAnswer(inv -> {
            when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(9001L);
            return true;
        });

        assertTrue(consumer.processById(1L));
        assertFalse(consumer.processById(1L));

        verify(workflowService, times(1)).startCompleteTask(any());
    }

    @Test
    void process_markSucceededAndFailed_includeClaimToken() {
        RpmWorkflowOutbox row = pendingRow();
        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        when(outboxMapper.claim(eq(1L), any(), any(), tokenCaptor.capture())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(null);
        when(workflowService.startCompleteTask(any())).thenAnswer(inv -> {
            when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(9001L);
            return true;
        });

        assertTrue(consumer.processById(1L));

        String token = tokenCaptor.getValue();
        assertNotNull(token);
        ArgumentCaptor<Wrapper<RpmWorkflowOutbox>> updateCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(outboxMapper, atLeastOnce()).update(isNull(), updateCaptor.capture());
        AbstractWrapper<?, ?, ?> succeeded = updateCaptor.getAllValues().stream()
            .map(w -> (AbstractWrapper<?, ?, ?>) w)
            .filter(w -> wrapperValues(w).containsValue(RpmWorkflowOutboxStatus.SUCCEEDED))
            .findFirst()
            .orElseThrow();
        // WHERE 参数在 getSqlSegment 时才会写入 param map
        String segment = succeeded.getSqlSegment();
        assertTrue(segment.contains("claim_token"), segment);
        assertTrue(succeeded.getParamNameValuePairs().containsValue(token),
            String.valueOf(succeeded.getParamNameValuePairs()));
    }

    @Test
    void process_beforeMaxAttempts_marksFailedWithBackoff() {
        properties.setMaxAttempts(3);
        RpmWorkflowOutbox row = pendingRow();
        row.setAttemptCount(2);
        row.setMaxAttempts(3);
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(null);
        when(workflowService.startCompleteTask(any())).thenThrow(new IllegalStateException("definition missing"));

        assertFalse(consumer.processById(1L));

        Wrapper<RpmWorkflowOutbox> failed = lastUpdate();
        Map<String, Object> params = wrapperValues(failed);
        assertTrue(params.containsValue(RpmWorkflowOutboxStatus.FAILED));
        assertFalse(params.containsValue(RpmWorkflowOutboxStatus.DEAD));
        assertTrue(params.values().stream().anyMatch(Date.class::isInstance));
        assertFalse(sqlSet(failed).contains("next_retry_time=null"));
    }

    @Test
    void process_maxAttempts_marksDeadAndClearsNextRetry() {
        properties.setMaxAttempts(2);
        RpmWorkflowOutbox row = pendingRow();
        row.setAttemptCount(2);
        row.setMaxAttempts(2);
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(null);
        when(workflowService.startCompleteTask(any())).thenThrow(new IllegalStateException("definition missing"));

        assertFalse(consumer.processById(1L));

        Wrapper<RpmWorkflowOutbox> dead = lastUpdate();
        Map<String, Object> params = wrapperValues(dead);
        assertTrue(params.containsValue(RpmWorkflowOutboxStatus.DEAD));
        assertFalse(params.containsValue(RpmWorkflowOutboxStatus.FAILED));
        assertTrue(params.containsValue(null));
        assertFalse(params.values().stream().anyMatch(Date.class::isInstance));
        assertTrue(sqlSet(dead).contains("next_retry_time"));
    }

    @Test
    void process_appliesStoredInitiatorWhenStartingFlow() {
        RpmWorkflowOutbox row = pendingRow();
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(null);
        when(workflowService.startCompleteTask(any())).thenAnswer(inv -> {
            when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(9001L);
            return true;
        });

        assertTrue(consumer.processById(1L));

        ArgumentCaptor<StartProcessDTO> captor = ArgumentCaptor.forClass(StartProcessDTO.class);
        verify(workflowService).startCompleteTask(captor.capture());
        StartProcessDTO dto = captor.getValue();
        assertEquals("7", dto.getVariables().get(FlowConstant.INITIATOR));
        assertEquals(3L, dto.getVariables().get(FlowConstant.INITIATOR_DEPT_ID));
        assertEquals("7", dto.getHandler());
    }

    @Test
    void payloadRoundTrip_preservesBusinessKeyAndVariables() {
        StartProcessDTO dto = sampleDto();
        dto.getVariables().put("totalBudgetAmount", new BigDecimal("12.50"));
        String json = RpmWorkflowOutboxPayloadCodec.encode(dto);
        StartProcessDTO decoded = RpmWorkflowOutboxPayloadCodec.decode(json);
        assertEquals("10:rpm_project_approval:1", decoded.getBusinessId());
        assertEquals("rpm_project_approval", decoded.getFlowCode());
        assertEquals(10, ((Number) decoded.getVariables().get("projectId")).intValue());
        assertNotNull(decoded.getVariables().get("totalBudgetAmount"));
    }


    @Test
    void process_startsFlowInsideTenantDynamicContext() {
        RpmWorkflowOutbox row = pendingRow();
        row.setTenantId("000001");
        when(outboxMapper.claim(eq(1L), any(), any(), any())).thenReturn(1);
        when(outboxMapper.selectById(1L)).thenReturn(row);
        when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(null);
        when(workflowService.startCompleteTask(any())).thenAnswer(inv -> {
            when(workflowService.getInstanceIdByBusinessId(any())).thenReturn(9001L);
            return true;
        });

        try (MockedStatic<TenantHelper> tenantHelper = mockStatic(TenantHelper.class)) {
            tenantHelper.when(TenantHelper::isEnable).thenReturn(true);
            tenantHelper.when(() -> TenantHelper.dynamic(eq("000001"), any(java.util.function.Supplier.class)))
                .thenAnswer(inv -> inv.getArgument(1, java.util.function.Supplier.class).get());
            tenantHelper.when(() -> TenantHelper.dynamic(eq("000001"), any(Runnable.class)))
                .thenAnswer(inv -> {
                    inv.getArgument(1, Runnable.class).run();
                    return null;
                });
            // claim 阶段仍走 ignore；仅断言起流/回写包在 dynamic 内
            tenantHelper.when(() -> TenantHelper.ignore(any(java.util.function.Supplier.class)))
                .thenAnswer(inv -> inv.getArgument(0, java.util.function.Supplier.class).get());
            tenantHelper.when(() -> TenantHelper.ignore(any(Runnable.class)))
                .thenAnswer(inv -> {
                    inv.getArgument(0, Runnable.class).run();
                    return null;
                });

            assertTrue(consumer.processById(1L));

            tenantHelper.verify(() -> TenantHelper.dynamic(eq("000001"), any(java.util.function.Supplier.class)), atLeastOnce());
        }
        verify(workflowService).startCompleteTask(any());
        verify(writeBack).writeFlowInstanceId(RpmWorkflowOutboxEntityType.PROJECT, 10L, 9001L);
    }

@SuppressWarnings("unchecked")
    private Wrapper<RpmWorkflowOutbox> lastUpdate() {
        ArgumentCaptor<Wrapper<RpmWorkflowOutbox>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(outboxMapper, atLeastOnce()).update(isNull(), captor.capture());
        List<Wrapper<RpmWorkflowOutbox>> all = captor.getAllValues();
        return all.get(all.size() - 1);
    }

    private boolean lastUpdateSets(String status) {
        return wrapperValues(lastUpdate()).containsValue(status);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> wrapperValues(Wrapper<?> wrapper) {
        return ((AbstractWrapper<?, ?, ?>) wrapper).getParamNameValuePairs();
    }

    private static String sqlSet(Wrapper<?> wrapper) {
        return ((AbstractWrapper<?, ?, ?>) wrapper).getSqlSet();
    }

    private static StartProcessReturnDTO started(long instanceId) {
        StartProcessReturnDTO started = new StartProcessReturnDTO();
        started.setProcessInstanceId(instanceId);
        return started;
    }

    private static RpmWorkflowOutbox pendingRow() {
        RpmWorkflowOutbox row = new RpmWorkflowOutbox();
        row.setOutboxId(1L);
        row.setTenantId("000000");
        row.setBusinessId("10:rpm_project_approval:1");
        row.setFlowCode("rpm_project_approval");
        row.setEntityType(RpmWorkflowOutboxEntityType.PROJECT.name());
        row.setEntityId(10L);
        row.setProjectId(10L);
        row.setStatus(RpmWorkflowOutboxStatus.PROCESSING);
        row.setAttemptCount(1);
        row.setMaxAttempts(8);
        row.setPayloadJson(RpmWorkflowOutboxPayloadCodec.encode(sampleDto()));
        row.setInitiatorUserId(7L);
        row.setInitiatorDeptId(3L);
        row.setNextRetryTime(new Date(0L));
        return row;
    }

    private static StartProcessDTO sampleDto() {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId("10:rpm_project_approval:1");
        dto.setFlowCode("rpm_project_approval");
        Map<String, Object> vars = new HashMap<>();
        vars.put("projectId", 10L);
        vars.put("ignore", true);
        dto.setVariables(vars);
        return dto;
    }
}
