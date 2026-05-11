package org.dromara.rpm.handler;

import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.constant.RpmProjectStatusRequestStatus;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 状态变更流程事件：覆盖通过、驳回/撤销/终止与幂等分支（阶段二审批链路一致性）。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectStatusRequestWorkflowHandlerTest {

    @Mock
    private RpmSlaveTransactionHelper slaveTransactionHelper;
    @Mock
    private RpmProjectStatusRequestMapper requestMapper;
    @Mock
    private IRpmProjectService projectService;

    @InjectMocks
    private RpmProjectStatusRequestWorkflowHandler handler;

    @BeforeEach
    void runSlaveTxInline() {
        lenient().doAnswer(inv -> {
            inv.getArgument(0, Runnable.class).run();
            return null;
        }).when(slaveTransactionHelper).runInNewSlaveTransaction(any());
    }

    @Test
    void finish_shouldApproveAndApplyProjectStatusChange() {
        RpmProjectStatusRequest req = new RpmProjectStatusRequest();
        req.setRequestId(201L);
        req.setProjectId(301L);
        req.setFromProjectStatus("IN_PROGRESS");
        req.setToProjectStatus("SUSPENDED");
        req.setRequestStatus(RpmProjectStatusRequestStatus.SUBMITTED);
        when(requestMapper.selectByIdForUpdate(201L)).thenReturn(req);

        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectStatusRequestWorkflowHandler.FLOW_CODE);
        e.setBusinessId("201");
        e.setStatus(BusinessStatusEnum.FINISH.getStatus());
        Map<String, Object> params = new HashMap<>();
        params.put("message", "审批通过");
        e.setParams(params);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(9L);
            handler.onProcessEvent(e);
        }

        verify(projectService).ensureEligibleForStatusRequest(301L);
        verify(projectService).applyApprovedProjectStatusChange(eq(301L), eq("IN_PROGRESS"), eq("SUSPENDED"), eq("状态变更申请通过（流程）：审批通过"));
        verify(requestMapper).updateById(any(RpmProjectStatusRequest.class));
        assertEquals(RpmProjectStatusRequestStatus.APPROVED, req.getRequestStatus());
    }

    @Test
    void cancel_shouldRejectAndNotApplyProjectStatusChange() {
        RpmProjectStatusRequest req = new RpmProjectStatusRequest();
        req.setRequestId(202L);
        req.setProjectId(302L);
        req.setRequestStatus(RpmProjectStatusRequestStatus.SUBMITTED);
        when(requestMapper.selectByIdForUpdate(202L)).thenReturn(req);

        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectStatusRequestWorkflowHandler.FLOW_CODE);
        e.setBusinessId("202");
        e.setStatus(BusinessStatusEnum.CANCEL.getStatus());
        e.setParams(null);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(10L);
            handler.onProcessEvent(e);
        }

        verify(projectService, never()).applyApprovedProjectStatusChange(anyLong(), any(), any(), any());
        verify(requestMapper).updateById(any(RpmProjectStatusRequest.class));
        assertEquals(RpmProjectStatusRequestStatus.REJECTED, req.getRequestStatus());
        assertEquals("流程驳回/撤销/终止", req.getApproveRemark());
    }

    @Test
    void back_whenAlreadyRejected_shouldKeepIdempotent() {
        RpmProjectStatusRequest req = new RpmProjectStatusRequest();
        req.setRequestId(203L);
        req.setProjectId(303L);
        req.setRequestStatus(RpmProjectStatusRequestStatus.REJECTED);
        when(requestMapper.selectByIdForUpdate(203L)).thenReturn(req);

        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectStatusRequestWorkflowHandler.FLOW_CODE);
        e.setBusinessId("203");
        e.setStatus(BusinessStatusEnum.BACK.getStatus());

        handler.onProcessEvent(e);

        verify(projectService, never()).applyApprovedProjectStatusChange(anyLong(), any(), any(), any());
        verify(requestMapper, never()).updateById(any(RpmProjectStatusRequest.class));
    }
}
