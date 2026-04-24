package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.WorkflowService;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.bo.RpmProjectStatusRequestApproveBo;
import org.dromara.rpm.domain.constant.RpmProjectStatusRequestStatus;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmProjectStatusRequestWorkflowSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 状态变更手工审批：申请行与项目行均走 {@code selectByIdForUpdate}。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectStatusRequestServiceImplApproveLockTest {

    private static final long RID = 100L;

    @Mock
    private RpmProjectStatusRequestMapper requestMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectStatusRequestWorkflowSupport workflowSupport;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private WorkflowService workflowService;

    @InjectMocks
    private RpmProjectStatusRequestServiceImpl statusRequestService;

    @Test
    void approveByBo_whenNotSubmitted_shouldLockRequestOnly() {
        RpmProjectStatusRequest req = new RpmProjectStatusRequest();
        req.setRequestId(RID);
        req.setProjectId(1L);
        req.setRequestStatus(RpmProjectStatusRequestStatus.APPROVED);
        req.setFlowInstanceId(null);
        when(requestMapper.selectByIdForUpdate(RID)).thenReturn(req);

        RpmProjectStatusRequestApproveBo bo = new RpmProjectStatusRequestApproveBo();
        bo.setRequestId(RID);
        bo.setApproved(true);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> statusRequestService.approveByBo(bo));
            assertEquals("仅待审批的申请可办理", ex.getMessage());
        }

        verify(requestMapper).selectByIdForUpdate(RID);
        verify(projectMapper, never()).selectByIdForUpdate(anyLong());
    }
}
