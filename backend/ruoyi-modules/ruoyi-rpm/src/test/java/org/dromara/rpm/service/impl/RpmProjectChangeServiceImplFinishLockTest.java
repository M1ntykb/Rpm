package org.dromara.rpm.service.impl;

import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.constant.RpmProjectChangeStatus;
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
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 字段变更流程办结：加载申请行使用 {@link RpmProjectChangeMapper#selectByIdForUpdate(Long)}。
 */
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectChangeServiceImplFinishLockTest {

    private static final long CID = 33L;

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
    private RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;

    @InjectMocks
    private RpmProjectChangeServiceImpl changeService;

    @Test
    void finishByWorkflow_whenApproving_shouldUseLockedSelect() {
        RpmProjectChange req = new RpmProjectChange();
        req.setChangeId(CID);
        req.setChangeStatus(RpmProjectChangeStatus.APPROVING);
        when(changeMapper.selectByIdForUpdate(CID)).thenReturn(req);
        when(changeDecisionService.finishRequest(eq(req), eq(true), any(), anyLong())).thenReturn(true);

        assertTrue(changeService.finishByWorkflow(CID, true, "ok", 1L));

        verify(changeMapper).selectByIdForUpdate(CID);
    }

    @Test
    void finishByWorkflow_whenAlreadyFinished_shouldSkipDecision() {
        RpmProjectChange req = new RpmProjectChange();
        req.setChangeId(CID);
        req.setChangeStatus(RpmProjectChangeStatus.APPROVED);
        when(changeMapper.selectByIdForUpdate(CID)).thenReturn(req);

        assertTrue(changeService.finishByWorkflow(CID, true, "ok", 1L));

        verify(changeMapper).selectByIdForUpdate(CID);
        verify(changeDecisionService, never()).finishRequest(any(), anyBoolean(), any(), anyLong());
    }

    @Test
    void finishByWorkflow_whenRejecting_shouldCallDecisionWithFalse() {
        RpmProjectChange req = new RpmProjectChange();
        req.setChangeId(CID);
        req.setChangeStatus(RpmProjectChangeStatus.APPROVING);
        when(changeMapper.selectByIdForUpdate(CID)).thenReturn(req);
        when(changeDecisionService.finishRequest(eq(req), eq(false), eq("撤销"), eq(2L))).thenReturn(true);

        assertTrue(changeService.finishByWorkflow(CID, false, "撤销", 2L));

        verify(changeMapper).selectByIdForUpdate(CID);
        verify(changeDecisionService).finishRequest(req, false, "撤销", 2L);
    }
}
