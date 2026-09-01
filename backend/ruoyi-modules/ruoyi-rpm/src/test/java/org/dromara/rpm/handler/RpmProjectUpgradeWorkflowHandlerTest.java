package org.dromara.rpm.handler;

import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.service.IRpmProjectUpgradeService;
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
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectUpgradeWorkflowHandlerTest {

    @Mock
    private RpmSlaveTransactionHelper slaveTransactionHelper;
    @Mock
    private IRpmProjectUpgradeService upgradeService;

    @InjectMocks
    private RpmProjectUpgradeWorkflowHandler handler;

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
        e.setFlowCode(RpmProjectUpgradeWorkflowHandler.FLOW_CODE);
        e.setBusinessId("99");
        e.setStatus(BusinessStatusEnum.FINISH.getStatus());
        handler.onProcessEvent(e);
        verify(upgradeService, never()).finishByWorkflow(anyLong(), anyBoolean(), any(), any());
    }

    @Test
    void finish_shouldApproveWithMessage() {
        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectUpgradeWorkflowHandler.FLOW_CODE);
        e.setBusinessId("100");
        e.setStatus(BusinessStatusEnum.FINISH.getStatus());
        Map<String, Object> params = new HashMap<>();
        params.put("message", "pass");
        e.setParams(params);
        when(upgradeService.finishByWorkflow(100L, true, "pass", 7L)).thenReturn(true);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(7L);
            handler.onProcessEvent(e);
        }
        verify(upgradeService).finishByWorkflow(100L, true, "pass", 7L);
    }

    @Test
    void back_shouldRejectWithoutChangingApplyStatus() {
        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectUpgradeWorkflowHandler.FLOW_CODE);
        e.setBusinessId("101");
        e.setStatus(BusinessStatusEnum.BACK.getStatus());
        e.setParams(null);
        when(upgradeService.finishByWorkflow(eq(101L), eq(false), eq("流程驳回/撤销/终止"), eq(3L))).thenReturn(true);
        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(3L);
            handler.onProcessEvent(e);
        }
        verify(upgradeService).finishByWorkflow(101L, false, "流程驳回/撤销/终止", 3L);
    }
}
