package org.dromara.rpm.service.impl;

import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.handler.RpmProjectPreApplyWorkflowHandler;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.service.IRpmProjectWorkflowCoordinator;
import org.dromara.rpm.service.support.RpmProjectClosureWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowOutboxCommand;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import org.dromara.rpm.service.support.RpmWorkflowVariableSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectWorkflowCoordinatorImplTest {

    @Mock
    private RpmWorkflowOutboxPublisher workflowOutboxPublisher;
    @Mock
    private RpmWorkflowVariableSupport workflowVariableSupport;
    @Mock
    private RpmProjectClosureWorkflowSupport closureWorkflowSupport;
    @Mock
    private RpmProjectApplyMapper projectApplyMapper;

    @InjectMocks
    private RpmProjectWorkflowCoordinatorImpl coordinator;

    @Test
    void startPreApplyFlow_whenInstanceExists_shouldSkipEnqueue() {
        RpmProject project = new RpmProject();
        project.setProjectId(1L);
        project.setFlowInstanceId(99L);
        coordinator.startPreApplyFlow(project);
        verify(workflowOutboxPublisher, never()).enqueue(any());
    }

    @Test
    void startPreApplyFlow_shouldEnqueueWithPreApplyFlowCode() {
        RpmProject project = new RpmProject();
        project.setProjectId(11L);
        project.setProjectName("预申报项目");
        project.setProjectCategory("C");
        RpmProjectApply apply = new RpmProjectApply();
        apply.setSubmitCount(3);
        when(projectApplyMapper.selectOne(any())).thenReturn(apply);

        coordinator.startPreApplyFlow(project);

        ArgumentCaptor<RpmWorkflowOutboxCommand> captor = ArgumentCaptor.forClass(RpmWorkflowOutboxCommand.class);
        verify(workflowOutboxPublisher).enqueue(captor.capture());
        RpmWorkflowOutboxCommand cmd = captor.getValue();
        assertEquals(RpmWorkflowOutboxEntityType.PROJECT, cmd.entityType());
        assertEquals(11L, cmd.entityId());
        assertEquals(RpmProjectPreApplyWorkflowHandler.FLOW_CODE, cmd.startProcess().getFlowCode());
        assertEquals("11:rpm_project_pre_apply:3", cmd.startProcess().getBusinessId());
        assertEquals("预申报项目 · 预申报审批", cmd.startProcess().getBizExt().getBusinessTitle());
        assertTrue(StringUtils.isNotBlank(cmd.startProcess().getBizExt().getBusinessCode()));
        verify(workflowVariableSupport).putDeptRouteVars(any(), eq(project));
    }

    @Test
    void startProjectApprovalFlow_shouldEnqueueWithApprovalFlowCode() {
        RpmProject project = new RpmProject();
        project.setProjectId(12L);
        project.setProjectName("立项项目");
        when(projectApplyMapper.selectOne(any())).thenReturn(null);

        coordinator.startProjectApprovalFlow(project);

        ArgumentCaptor<RpmWorkflowOutboxCommand> captor = ArgumentCaptor.forClass(RpmWorkflowOutboxCommand.class);
        verify(workflowOutboxPublisher).enqueue(captor.capture());
        assertEquals(IRpmProjectWorkflowCoordinator.FLOW_CODE_PROJECT_APPROVAL, captor.getValue().startProcess().getFlowCode());
        assertEquals("12:rpm_project_approval:0", captor.getValue().startProcess().getBusinessId());
        assertEquals("立项项目 · 立项审批", captor.getValue().startProcess().getBizExt().getBusinessTitle());
    }

    @Test
    void startClosureFlow_shouldDelegateDtoThenEnqueue() {
        RpmProject project = new RpmProject();
        project.setProjectId(13L);
        RpmProjectClosureRequest request = new RpmProjectClosureRequest();
        request.setRequestId(88L);
        StartProcessDTO dto = new StartProcessDTO();
        dto.setFlowCode("rpm_project_closure");
        dto.setBusinessId("88:rpm_project_closure:0");
        when(closureWorkflowSupport.buildStartProcessDto(request, project)).thenReturn(dto);

        coordinator.startClosureFlow(request, project);

        ArgumentCaptor<RpmWorkflowOutboxCommand> captor = ArgumentCaptor.forClass(RpmWorkflowOutboxCommand.class);
        verify(workflowOutboxPublisher).enqueue(captor.capture());
        assertEquals(RpmWorkflowOutboxEntityType.CLOSURE_REQUEST, captor.getValue().entityType());
        assertEquals(88L, captor.getValue().entityId());
        assertSame(dto, captor.getValue().startProcess());
    }

    @Test
    void hasUnresolvedProjectCommand_shouldDelegateToPublisher() {
        when(workflowOutboxPublisher.hasUnresolvedCommand(RpmWorkflowOutboxEntityType.PROJECT, 7L)).thenReturn(true);
        assertTrue(coordinator.hasUnresolvedProjectCommand(7L));
    }
}
