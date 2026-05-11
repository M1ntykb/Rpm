package org.dromara.rpm.handler;

import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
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
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 状态变更流程事件：首读申请行使用 {@link RpmProjectStatusRequestMapper#selectByIdForUpdate(Long)}。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectStatusRequestWorkflowHandlerLockTest {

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
    void onProcessEvent_whenRequestAlreadyFinished_shouldLockThenNoUpdate() {
        RpmProjectStatusRequest req = new RpmProjectStatusRequest();
        req.setRequestId(7L);
        req.setRequestStatus(RpmProjectStatusRequestStatus.APPROVED);
        when(requestMapper.selectByIdForUpdate(7L)).thenReturn(req);

        ProcessEvent e = new ProcessEvent();
        e.setSubmit(false);
        e.setFlowCode(RpmProjectStatusRequestWorkflowHandler.FLOW_CODE);
        e.setBusinessId("7");
        e.setStatus(BusinessStatusEnum.BACK.getStatus());

        handler.onProcessEvent(e);

        verify(requestMapper).selectByIdForUpdate(7L);
        verify(requestMapper, never()).updateById(any(RpmProjectStatusRequest.class));
    }
}
