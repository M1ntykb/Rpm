package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmWorkflowOutboxWriterTest {

    @Mock
    private RpmWorkflowOutboxMapper outboxMapper;

    @InjectMocks
    private RpmWorkflowOutboxWriter writer;

    @Test
    void enqueue_newBusinessId_shouldInsertPending() {
        when(outboxMapper.selectOne(any())).thenReturn(null);
        when(outboxMapper.insert(any(RpmWorkflowOutbox.class))).thenAnswer(inv -> {
            RpmWorkflowOutbox row = inv.getArgument(0);
            row.setOutboxId(11L);
            return 1;
        });

        RpmWorkflowOutbox row = writer.enqueue(RpmWorkflowOutboxCommand.builder()
            .aggregateType(RpmWorkflowOutbox.AGGREGATE_PROJECT)
            .aggregateId(101L)
            .projectId(101L)
            .flowCode("rpm_project_pre_apply")
            .businessId("101:rpm_project_pre_apply:1")
            .variables(Map.of("projectId", 101L))
            .build());

        assertEquals(RpmWorkflowOutboxStatus.PENDING, row.getOutboxStatus());
        assertEquals("101:rpm_project_pre_apply:1", row.getBusinessId());
        verify(outboxMapper).insert(any(RpmWorkflowOutbox.class));
    }

    @Test
    void enqueue_succeededWithInstance_shouldReuseWithoutInsert() {
        RpmWorkflowOutbox existing = new RpmWorkflowOutbox();
        existing.setOutboxId(2L);
        existing.setBusinessId("101:rpm_project_pre_apply:1");
        existing.setOutboxStatus(RpmWorkflowOutboxStatus.SUCCEEDED);
        existing.setFlowInstanceId(9001L);
        when(outboxMapper.selectOne(any())).thenReturn(existing);

        RpmWorkflowOutbox row = writer.enqueue(RpmWorkflowOutboxCommand.builder()
            .businessId("101:rpm_project_pre_apply:1")
            .flowCode("rpm_project_pre_apply")
            .variables(Map.of("projectId", 101L))
            .build());

        assertSame(existing, row);
        assertEquals(9001L, row.getFlowInstanceId());
        verify(outboxMapper, never()).insert(any(RpmWorkflowOutbox.class));
        verify(outboxMapper, never()).updateById(any(RpmWorkflowOutbox.class));
    }

    @Test
    void enqueue_deadLetter_shouldReopenPending() {
        RpmWorkflowOutbox existing = new RpmWorkflowOutbox();
        existing.setOutboxId(3L);
        existing.setBusinessId("101:rpm_project_pre_apply:1");
        existing.setOutboxStatus(RpmWorkflowOutboxStatus.DEAD);
        when(outboxMapper.selectOne(any())).thenReturn(existing);

        RpmWorkflowOutbox row = writer.enqueue(RpmWorkflowOutboxCommand.builder()
            .aggregateType(RpmWorkflowOutbox.AGGREGATE_PROJECT)
            .aggregateId(101L)
            .projectId(101L)
            .flowCode("rpm_project_pre_apply")
            .businessId("101:rpm_project_pre_apply:1")
            .variables(Map.of("ignore", true))
            .build());

        assertEquals(RpmWorkflowOutboxStatus.PENDING, row.getOutboxStatus());
        ArgumentCaptor<RpmWorkflowOutbox> captor = ArgumentCaptor.forClass(RpmWorkflowOutbox.class);
        verify(outboxMapper).updateById(captor.capture());
        assertEquals(RpmWorkflowOutboxStatus.PENDING, captor.getValue().getOutboxStatus());
        verify(outboxMapper, never()).insert(any(RpmWorkflowOutbox.class));
    }
}
