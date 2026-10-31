package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmHistoricalArchiveSaveBo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.service.IRpmProjectClosureService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.dromara.rpm.service.support.RpmApprovalErrorMessages;
import org.dromara.rpm.service.support.RpmHistoricalArchiveConstants;
import org.dromara.rpm.service.support.RpmHistoricalArchiveErrorMessages;
import org.dromara.rpm.service.support.RpmHistoricalArchiveSupplementSessionStore;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmHistoricalProjectArchiveServiceImplTest {

    private static final long PID = 9001L;

    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmProjectMemberMapper projectMemberMapper;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private IRpmProjectClosureService closureService;
    @Mock
    private RpmProjectStatusLogService statusLogService;
    @Mock
    private RpmHistoricalArchiveSupplementSessionStore supplementSessionStore;

    @InjectMocks
    private RpmHistoricalProjectArchiveServiceImpl service;

    @Test
    void confirmArchive_shouldRejectWhenMissingClosure() {
        RpmProject draft = historicalDraft();
        draft.setProjectName("历史测试项目");
        draft.setProjectCategory("A");
        draft.setLeaderUserId(1L);
        draft.setUndertakingDeptId(103L);
        draft.setPlanStartDate(new Date());
        draft.setPlanEndDate(new Date());
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(draft);
        when(projectService.isHistoricalDraft(draft)).thenReturn(true);
        when(closureService.queryByProjectId(PID)).thenReturn(new org.dromara.rpm.domain.vo.RpmProjectClosureVo());

        ServiceException ex = assertThrows(ServiceException.class, () -> service.confirmArchive(PID));
        assertEquals(RpmHistoricalArchiveErrorMessages.CODE_CONFIRM_VALIDATION, ex.getCode());
    }

    @Test
    void confirmArchive_shouldSetArchivedWhenValid() {
        RpmProject draft = historicalDraft();
        draft.setProjectName("历史测试项目");
        draft.setProjectCategory("A");
        draft.setLeaderUserId(1L);
        draft.setUndertakingDeptId(103L);
        draft.setPlanStartDate(new Date());
        draft.setPlanEndDate(new Date());
        when(projectMapper.selectByIdForUpdate(PID)).thenReturn(draft);
        when(projectService.isHistoricalDraft(draft)).thenReturn(true);
        when(projectService.generateProjectNo("A")).thenReturn("HKYGS2026-A99");
        org.dromara.rpm.domain.vo.RpmProjectClosureVo closure = new org.dromara.rpm.domain.vo.RpmProjectClosureVo();
        closure.setClosureSummary("结题摘要");
        when(closureService.queryByProjectId(PID)).thenReturn(closure);

        service.confirmArchive(PID);

        verify(projectMapper).updateById(any(RpmProject.class));
        verify(statusLogService).save(any(), any(), any(), any(), any(), any(), any(), any());
    }


    @Test
    void saveSupplement_shouldEnforceWriteAffiliated_beforeHistoricalWritable() {
        // HISTORICAL_DRAFT 在 ensureHistoricalArchiveWritable 会直接 return，须先写归属守卫
        RpmHistoricalArchiveSaveBo bo = new RpmHistoricalArchiveSaveBo();
        bo.setProjectId(PID);
        doThrow(RpmApprovalErrorMessages.projectNotFound())
            .when(projectService).ensureProjectWriteAffiliated(PID);

        ServiceException ex = assertThrows(ServiceException.class, () -> service.saveSupplement(bo));
        assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
        verify(projectService).ensureProjectWriteAffiliated(PID);
        verify(projectService, never()).ensureHistoricalArchiveWritable(PID);
        verify(projectMapper, never()).selectByIdForUpdate(PID);
    }

    @Test
    void confirmSupplement_shouldEnforceWriteAffiliated() {
        doThrow(RpmApprovalErrorMessages.projectNotFound())
            .when(projectService).ensureProjectWriteAffiliated(PID);
        ServiceException ex = assertThrows(ServiceException.class, () -> service.confirmSupplement(PID));
        assertEquals(RpmApprovalErrorMessages.CODE_PROJECT_NOT_FOUND, ex.getCode());
        verify(projectService).ensureProjectWriteAffiliated(PID);
        verify(projectService, never()).ensureHistoricalArchiveWritable(PID);
    }

    private static RpmProject historicalDraft() {
        RpmProject p = new RpmProject();
        p.setProjectId(PID);
        p.setEntrySource(RpmHistoricalArchiveConstants.ENTRY_SOURCE_HISTORICAL);
        p.setProjectStatus(RpmHistoricalArchiveConstants.STATUS_HISTORICAL_DRAFT);
        return p;
    }
}
