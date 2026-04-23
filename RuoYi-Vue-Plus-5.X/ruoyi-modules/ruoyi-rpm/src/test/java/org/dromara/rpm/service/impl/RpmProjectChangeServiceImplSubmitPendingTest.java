package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.WorkflowService;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.bo.RpmProjectChangeBo;
import org.dromara.rpm.mapper.RpmProjectChangeMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmProjectChangeDecisionService;
import org.dromara.rpm.service.support.RpmProjectChangeSnapshotHelper;
import org.dromara.rpm.service.support.RpmProjectChangeWorkflowSupport;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 字段变更提交：BE-SVC-05 待审批冲突路径（行锁入口与快照计算短路）。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectChangeServiceImplSubmitPendingTest {

    private static final long PID = 77L;

    @Mock
    private RpmProjectChangeMapper changeMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectChangeSnapshotHelper snapshotHelper;
    @Mock
    private RpmProjectChangeDecisionService changeDecisionService;
    @Mock
    private RpmProjectChangeWorkflowSupport workflowSupport;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private WorkflowService workflowService;

    @InjectMocks
    private RpmProjectChangeServiceImpl changeService;

    @Test
    void submitByBo_whenPendingExists_shouldThrowBeforeSnapshot() {
        RpmProject project = new RpmProject();
        project.setProjectId(PID);
        project.setProjectStatus("IN_PROGRESS");

        doNothing().when(projectService).ensureEligibleForStatusRequest(PID);
        doNothing().when(projectService).ensureNotCompleted(PID);
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(project);
        when(changeMapper.selectCount(any())).thenReturn(1L);

        RpmProjectChangeBo bo = new RpmProjectChangeBo();
        bo.setProjectId(PID);
        bo.setChangeContent("unit");
        bo.setStartWorkflow(false);

        try (MockedStatic<LoginHelper> login = Mockito.mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            ServiceException ex = assertThrows(ServiceException.class, () -> changeService.submitByBo(bo));
            assertEquals("该项目已有待审批的字段变更申请", ex.getMessage());
        }
        verify(projectMapper).selectByIdForUpdate(PID);
        verify(snapshotHelper, never()).fromProject(any());
        verify(changeMapper, never()).insert(any(RpmProjectChange.class));
    }
}
