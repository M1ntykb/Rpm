package org.dromara.rpm.handler;

import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.service.impl.RpmProjectChangeServiceImpl;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 字段变更流程事件：与 {@link RpmProjectChangeWorkflowHandler} 对齐的最小单元覆盖（阶段二 BE-SVC-04）。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectChangeWorkflowHandlerTest {

    @Mock
    private RpmSlaveTransactionHelper slaveTransactionHelper;
    @Mock
    private RpmProjectChangeServiceImpl projectChangeService;

    @InjectMocks
    private RpmProjectChangeWorkflowHandler handler;

    @BeforeEach
    void runSlaveTxInline() {
        lenient().doAnswer(inv -> {
            inv.getArgument(0, Runnable.class).run();
            return null;
        }).when(slaveTransactionHelper).runInNewSlaveTransaction(any());
    }

    @Test
    void submitNode_shouldNotCallFinish() {
        ProcessEvent e = new ProcessEvent();
        e.setSubmit(true);
        e.setFlowCode(RpmProjectChangeWorkflowHandler.FLOW_CODE);
        e.setBusinessId("99");
        e.setStatus(BusinessStatusEnum.FINISH.getStatus());
        handler.onProcessEvent(e);
        verify(projectChangeService, never()).finishByWorkflow(anyLong(), any(), any(), any());
    }

    @Test
    void blankBusinessId_shouldNotCallFinish() {
        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectChangeWorkflowHandler.FLOW_CODE);
        e.setBusinessId("  ");
        e.setStatus(BusinessStatusEnum.FINISH.getStatus());
        handler.onProcessEvent(e);
        verify(projectChangeService, never()).finishByWorkflow(anyLong(), any(), any(), any());
    }

    @Test
    void invalidBusinessId_shouldNotCallFinish() {
        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectChangeWorkflowHandler.FLOW_CODE);
        e.setBusinessId("not-a-number");
        e.setStatus(BusinessStatusEnum.FINISH.getStatus());
        handler.onProcessEvent(e);
        verify(projectChangeService, never()).finishByWorkflow(anyLong(), any(), any(), any());
    }

    @Test
    void finish_shouldApproveWithMessage() {
        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectChangeWorkflowHandler.FLOW_CODE);
        e.setBusinessId("100");
        e.setStatus(BusinessStatusEnum.FINISH.getStatus());
        Map<String, Object> params = new HashMap<>();
        params.put("message", "pass");
        e.setParams(params);
        when(projectChangeService.finishByWorkflow(100L, true, "pass", 7L)).thenReturn(true);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(7L);
            handler.onProcessEvent(e);
        }
        verify(projectChangeService).finishByWorkflow(100L, true, "pass", 7L);
    }

    @Test
    void back_shouldRejectWithDefaultRemark() {
        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectChangeWorkflowHandler.FLOW_CODE);
        e.setBusinessId("101");
        e.setStatus(BusinessStatusEnum.BACK.getStatus());
        e.setParams(null);
        when(projectChangeService.finishByWorkflow(eq(101L), eq(false), eq("流程驳回/撤销/终止"), eq(3L))).thenReturn(true);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(3L);
            handler.onProcessEvent(e);
        }
        verify(projectChangeService).finishByWorkflow(101L, false, "流程驳回/撤销/终止", 3L);
    }

    @Test
    void termination_shouldRejectWithMessageFromParams() {
        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectChangeWorkflowHandler.FLOW_CODE);
        e.setBusinessId("102");
        e.setStatus(BusinessStatusEnum.TERMINATION.getStatus());
        Map<String, Object> params = new HashMap<>();
        params.put("message", "user cancel");
        e.setParams(params);
        when(projectChangeService.finishByWorkflow(102L, false, "user cancel", 9L)).thenReturn(true);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(9L);
            handler.onProcessEvent(e);
        }
        verify(projectChangeService).finishByWorkflow(102L, false, "user cancel", 9L);
    }
}
