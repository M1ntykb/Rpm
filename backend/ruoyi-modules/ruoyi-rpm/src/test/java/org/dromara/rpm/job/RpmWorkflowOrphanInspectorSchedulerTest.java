package org.dromara.rpm.job;

import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmWorkflowOutboxMapper;
import org.dromara.rpm.support.RpmMybatisPlusLambdaTestSupport;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmWorkflowOrphanInspectorSchedulerTest {

    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmWorkflowOutboxMapper outboxMapper;

    @InjectMocks
    private RpmWorkflowOrphanInspectorScheduler inspector;

    @BeforeAll
    static void initLambdaCache() {
        RpmMybatisPlusLambdaTestSupport.init(RpmProject.class, RpmWorkflowOutbox.class);
    }

    @Test
    void inspectNow_excludesApprovingProjectsWithOpenOutbox() {
        RpmProject missingButPending = new RpmProject();
        missingButPending.setProjectId(1L);
        RpmProject trueMissing = new RpmProject();
        trueMissing.setProjectId(2L);
        when(projectMapper.selectList(any())).thenReturn(List.of(missingButPending, trueMissing), List.of(), List.of());
        RpmWorkflowOutbox open = new RpmWorkflowOutbox();
        open.setProjectId(1L);
        open.setOutboxId(100L);
        when(outboxMapper.selectList(any())).thenReturn(List.of(open));

        RpmWorkflowOrphanInspectorScheduler.RpmWorkflowOrphanInspectStats stats = inspector.inspectNow();

        assertEquals(1, stats.businessLinkMissing());
        assertEquals(0, stats.leftoverOnDraft());
        assertEquals(1, stats.pendingOutboxProjects());
        assertEquals(0, stats.preApplyLinkMissing());
    }

    @Test
    void inspectNow_countsPreApplyMissingWhenNoOpenOutbox() {
        RpmProject pre = new RpmProject();
        pre.setProjectId(3L);
        when(projectMapper.selectList(any())).thenReturn(List.of(), List.of(), List.of(pre));
        when(outboxMapper.selectList(any())).thenReturn(List.of());

        RpmWorkflowOrphanInspectorScheduler.RpmWorkflowOrphanInspectStats stats = inspector.inspectNow();

        assertEquals(0, stats.businessLinkMissing());
        assertEquals(1, stats.preApplyLinkMissing());
    }
}
