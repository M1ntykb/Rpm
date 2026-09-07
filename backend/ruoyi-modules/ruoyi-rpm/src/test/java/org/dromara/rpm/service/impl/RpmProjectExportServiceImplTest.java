package org.dromara.rpm.service.impl;

import jakarta.servlet.http.HttpServletResponse;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceExportVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogExportVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;
import org.dromara.rpm.service.IRpmProjectExportService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectTraceService;
import org.dromara.rpm.service.support.RpmProjectLifecycleErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectExportServiceImplTest {

    @Mock
    private IRpmProjectTraceService projectTraceService;
    @Mock
    private IRpmProjectService projectService;
    @Mock
    private HttpServletResponse response;

    @InjectMocks
    private RpmProjectExportServiceImpl exportService;

    @Test
    void traceTypeExportLabel_shouldMapKnownTypesAndFallback() {
        assertEquals("变更履历", RpmProjectExportServiceImpl.traceTypeExportLabel(IRpmProjectTraceService.TRACE_TYPE_STATUS_LOG));
        assertEquals("流程节点", RpmProjectExportServiceImpl.traceTypeExportLabel(IRpmProjectTraceService.TRACE_TYPE_WORKFLOW_TASK));
        assertEquals("", RpmProjectExportServiceImpl.traceTypeExportLabel(" "));
        assertEquals("CUSTOM", RpmProjectExportServiceImpl.traceTypeExportLabel("CUSTOM"));
    }

    @Test
    void exportProcessTrace_shouldCapMaxRowsThenDelegateToTrace() {
        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        when(projectTraceService.listProcessTrace(bo)).thenReturn(List.of());
        try (MockedStatic<ExcelUtil> excel = Mockito.mockStatic(ExcelUtil.class)) {
            exportService.exportProcessTrace(bo, response);
            excel.verify(() -> ExcelUtil.exportExcel(anyList(), eq("项目过程记录"), eq(RpmProjectProcessTraceExportVo.class), eq(response)));
        }
        assertEquals(IRpmProjectExportService.EXPORT_PROCESS_TRACE_MAX_ROWS, bo.getMaxRows());
        verify(projectTraceService).listProcessTrace(bo);
    }

    @Test
    void exportProjectList_whenOverLimit_shouldRejectBeforeLoadingRows() {
        RpmProjectQueryBo bo = new RpmProjectQueryBo();
        when(projectService.countQueryList(bo)).thenReturn((long) IRpmProjectExportService.EXPORT_PROJECT_LIST_MAX_ROWS + 1);
        ServiceException ex = assertThrows(ServiceException.class, () -> exportService.exportProjectList(bo, response));
        assertEquals(RpmProjectLifecycleErrorMessages.CODE_EXPORT_LIST_LIMIT, ex.getCode());
        verify(projectService, never()).queryList(any());
    }

    @Test
    void exportProjectStatusLogs_shouldMapVoThenExport() {
        RpmProjectStatusLogVo vo = new RpmProjectStatusLogVo();
        vo.setProjectId(8L);
        vo.setChangeType("PROJECT_STATUS");
        when(projectTraceService.listProjectStatusLogs(any())).thenReturn(List.of(vo));
        try (MockedStatic<ExcelUtil> excel = Mockito.mockStatic(ExcelUtil.class)) {
            exportService.exportProjectStatusLogs(new RpmProjectTraceQueryBo(), response);
            excel.verify(() -> ExcelUtil.exportExcel(anyList(), eq("项目变更履历"), eq(RpmProjectStatusLogExportVo.class), eq(response)));
        }
    }
}
