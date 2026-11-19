package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.config.RpmWorkflowOutboxProperties;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxStatus;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.dromara.rpm.support.RpmMybatisPlusLambdaTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmWorkflowOutboxPublisherTest {

    @Mock
    private RpmWorkflowOutboxMapper outboxMapper;
    @Mock
    private RpmWorkflowOutboxDispatcher dispatcher;

    private RpmWorkflowOutboxPublisher publisher;

    @BeforeAll
    static void initLambdaCache() {
        RpmMybatisPlusLambdaTestSupport.init(RpmWorkflowOutbox.class);
    }

    @BeforeEach
    void setUp() {
        publisher = new RpmWorkflowOutboxPublisher(outboxMapper, new RpmWorkflowOutboxProperties(), dispatcher);
    }

    @Test
    void enqueue_insertsPendingAndTriggersDispatcher() {
        when(outboxMapper.insert(any(RpmWorkflowOutbox.class))).thenAnswer(inv -> {
            RpmWorkflowOutbox row = inv.getArgument(0);
            row.setOutboxId(42L);
            return 1;
        });

        Long id = publisher.enqueue(command());

        assertEquals(42L, id);
        ArgumentCaptor<RpmWorkflowOutbox> captor = ArgumentCaptor.forClass(RpmWorkflowOutbox.class);
        verify(outboxMapper).insert(captor.capture());
        RpmWorkflowOutbox saved = captor.getValue();
        assertEquals(RpmWorkflowOutboxStatus.PENDING, saved.getStatus());
        assertNull(saved.getNextRetryTime(), "首次投递立即可用，不应受 DATETIME 秒精度舍入影响");
        assertEquals("000000|88:rpm_project_pre_apply:0", saved.getIdempotencyKey());
        assertEquals(RpmWorkflowOutboxEntityType.PROJECT.name(), saved.getEntityType());
        verify(dispatcher).processAfterCommit(42L);
    }

    @Test
    void enqueueProjectDeletionStoresParentAndChildWorkflowLinks() {
        RpmProject project = new RpmProject();
        project.setProjectId(88L);
        project.setTenantId("000000");
        project.setFlowInstanceId(902L);
        when(outboxMapper.selectLinkedInstanceIds(88L)).thenReturn(List.of(903L, 902L));
        when(outboxMapper.insert(any(RpmWorkflowOutbox.class))).thenAnswer(inv -> {
            RpmWorkflowOutbox row = inv.getArgument(0);
            row.setOutboxId(42L);
            return 1;
        });

        new RpmProjectWorkflowDeletion(outboxMapper, publisher).enqueue(project);

        ArgumentCaptor<RpmWorkflowOutbox> captor = ArgumentCaptor.forClass(RpmWorkflowOutbox.class);
        verify(outboxMapper).insert(captor.capture());
        RpmWorkflowOutbox saved = captor.getValue();
        assertEquals(RpmWorkflowOutboxEntityType.PROJECT_DELETE.name(), saved.getEntityType());
        assertEquals("000000|88:rpm_project_deleted", saved.getIdempotencyKey());
        StartProcessDTO payload = RpmWorkflowOutboxPayloadCodec.decode(saved.getPayloadJson());
        assertEquals(List.of("903", "902"), payload.getVariables().get(RpmProjectWorkflowDeletion.INSTANCE_IDS));
        verify(dispatcher).processDeletionAfterCommit(42L);
        verify(dispatcher, never()).processAfterCommit(anyLong());
    }

    @Test
    void enqueue_duplicateOpen_reusesAndSchedulesProcess() {
        when(outboxMapper.insert(any(RpmWorkflowOutbox.class))).thenThrow(new DuplicateKeyException("duplicate"));
        RpmWorkflowOutbox existing = new RpmWorkflowOutbox();
        existing.setOutboxId(7L);
        existing.setStatus(RpmWorkflowOutboxStatus.PENDING);
        when(outboxMapper.selectOne(any())).thenReturn(existing);

        assertEquals(7L, publisher.enqueue(command()));
        verify(dispatcher).processAfterCommit(7L);
    }

    @Test
    void enqueue_duplicateSucceeded_returnsIdempotentWithoutReopen() {
        when(outboxMapper.insert(any(RpmWorkflowOutbox.class))).thenThrow(new DuplicateKeyException("duplicate"));
        RpmWorkflowOutbox existing = new RpmWorkflowOutbox();
        existing.setOutboxId(7L);
        existing.setStatus(RpmWorkflowOutboxStatus.SUCCEEDED);
        when(outboxMapper.selectOne(any())).thenReturn(existing);

        assertEquals(7L, publisher.enqueue(command()));
        verify(dispatcher, never()).processAfterCommit(anyLong());
    }

    @Test
    void enqueue_duplicateDead_rejectsAndRequiresReplayApi() {
        when(outboxMapper.insert(any(RpmWorkflowOutbox.class))).thenThrow(new DuplicateKeyException("duplicate"));
        RpmWorkflowOutbox existing = new RpmWorkflowOutbox();
        existing.setOutboxId(7L);
        existing.setStatus(RpmWorkflowOutboxStatus.DEAD);
        when(outboxMapper.selectOne(any())).thenReturn(existing);

        ServiceException ex = assertThrows(ServiceException.class, () -> publisher.enqueue(command()));
        assertEquals(RpmApprovalErrorMessages.CODE_OUTBOX_DEAD_NEEDS_REPLAY, ex.getCode());
        verify(dispatcher, never()).processAfterCommit(anyLong());
    }

    @Test
    void assertNoOpenCommand_throwsWhenPendingExists() {
        when(outboxMapper.selectCount(any())).thenReturn(1L);
        assertThrows(org.dromara.common.core.exception.ServiceException.class,
            () -> publisher.assertNoOpenCommand(RpmWorkflowOutboxEntityType.STATUS_REQUEST, 3L));
    }

    @Test
    void hasUnresolvedCommand_trueWhenDeadExists() {
        when(outboxMapper.selectCount(any())).thenReturn(1L);
        assertTrue(publisher.hasUnresolvedCommand(RpmWorkflowOutboxEntityType.PROJECT, 10L));
    }

    @Test
    void keys_composeUsesTenantAndBusinessId() {
        assertEquals("000000|1:rpm_project_approval:2",
            RpmWorkflowOutboxKeys.compose(null, "1:rpm_project_approval:2"));
        assertEquals("t1|9:rpm_change", RpmWorkflowOutboxKeys.compose("t1", "9:rpm_change"));
    }

    @Test
    void backoff_growsThenCaps() {
        long t0 = 1_000_000L;
        assertEquals(t0 + 5_000L, RpmWorkflowOutboxBackoff.nextRetryTime(1, 5_000L, 20_000L, t0).getTime());
        assertEquals(t0 + 10_000L, RpmWorkflowOutboxBackoff.nextRetryTime(2, 5_000L, 20_000L, t0).getTime());
        assertEquals(t0 + 20_000L, RpmWorkflowOutboxBackoff.nextRetryTime(4, 5_000L, 20_000L, t0).getTime());
    }

    @Test
    void properties_cronMatchesSchedulerPlaceholder() {
        assertEquals("0/30 * * * * ?", new RpmWorkflowOutboxProperties().getCron());
    }

    private static RpmWorkflowOutboxCommand command() {
        RpmProject project = new RpmProject();
        project.setProjectId(88L);
        project.setTenantId("000000");
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId("88:rpm_project_pre_apply:0");
        dto.setFlowCode("rpm_project_pre_apply");
        dto.setVariables(new HashMap<>());
        return RpmWorkflowOutboxCommand.of(RpmWorkflowOutboxEntityType.PROJECT, 88L, project, dto);
    }
}
