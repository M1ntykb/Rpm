package org.dromara.rpm.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmProjectCorrectionItemBo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectCorrectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Tag("dev")
class RpmProjectCorrectionWorkflowHandlerTest {
    private final IRpmProjectCorrectionService corrections = mock(IRpmProjectCorrectionService.class);
    private final RpmProjectMapper projects = mock(RpmProjectMapper.class);
    private RpmProjectCorrectionWorkflowHandler handler;

    @BeforeEach
    void setup() {
        handler = new RpmProjectCorrectionWorkflowHandler(corrections, projects, new ObjectMapper());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void genuineBackEventCarriesAllItemsIntoTheCurrentSubmissionRound() {
        RpmProject project = new RpmProject();
        project.setProjectId(12L);
        when(projects.selectByIdForUpdate(12L)).thenReturn(project);
        ProcessEvent event = event("back");
        event.setParams(Map.of("taskId", 83L, "taskNodeCode", "manager", "message", "补充指标与任务书",
            "rpmCorrectionItems", List.of(
                Map.of("targetType", "FIELD", "targetCode", "expectedTarget", "instruction", "补充量化指标"),
                Map.of("targetType", "MATERIAL", "targetCode", "TASK_BOOK", "instruction", "补齐签章"))));

        handler.onProcessEvent(event);

        ArgumentCaptor<List<RpmProjectCorrectionItemBo>> items = ArgumentCaptor.forClass((Class) List.class);
        verify(corrections).recordReject(eq(project), eq("FORMAL_APPLY"), eq("WORKFLOW"), eq("workflow:9:83"),
            eq(9L), eq("manager"), eq("补充指标与任务书"), items.capture());
        assertEquals(2, items.getValue().size());
        assertEquals("TASK_BOOK", items.getValue().get(1).getTargetCode());
    }

    @Test
    void passedWorkflowClosesOutstandingItemsAndKeepsHistory() {
        when(projects.selectByIdForUpdate(12L)).thenReturn(new RpmProject());
        handler.onProcessEvent(event("finish"));
        verify(corrections).closeOutstanding(12L);
    }

    @Test
    void applicantSubmissionsCancellationAndUnrelatedFlowsDoNotCreateCorrections() {
        ProcessEvent submission = event("back");
        submission.setSubmit(true);
        handler.onProcessEvent(submission);
        handler.onProcessEvent(event("cancel"));
        ProcessEvent unrelated = event("back");
        unrelated.setFlowCode("leave");
        handler.onProcessEvent(unrelated);
        verifyNoInteractions(corrections, projects);
    }

    @Test
    void staleInstanceCannotCreateOrCloseCurrentRound() {
        RpmProject project = new RpmProject();
        project.setFlowInstanceId(10L);
        when(projects.selectByIdForUpdate(12L)).thenReturn(project);
        handler.onProcessEvent(event("back"));
        handler.onProcessEvent(event("finish"));
        verifyNoInteractions(corrections);
    }

    private ProcessEvent event(String status) {
        ProcessEvent event = new ProcessEvent();
        event.setFlowCode("rpm_project_approval");
        event.setBusinessId("12");
        event.setInstanceId(9L);
        event.setStatus(status);
        return event;
    }
}
