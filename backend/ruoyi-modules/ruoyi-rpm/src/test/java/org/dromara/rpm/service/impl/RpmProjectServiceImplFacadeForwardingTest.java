package org.dromara.rpm.service.impl;

import jakarta.servlet.http.HttpServletResponse;
import org.dromara.rpm.domain.bo.RpmProjectQueryBo;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.vo.RpmDashboardSummaryVo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.domain.vo.RpmProjectStatusLogVo;
import org.dromara.rpm.service.IRpmProjectDashboardService;
import org.dromara.rpm.service.IRpmProjectExportService;
import org.dromara.rpm.service.IRpmProjectTraceService;
import org.dromara.rpm.service.IRpmProjectWorkflowCoordinator;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplFacadeForwardingTest {

    @Mock
    private IRpmProjectDashboardService dashboardQueryService;
    @Mock
    private IRpmProjectTraceService projectTraceService;
    @Mock
    private IRpmProjectExportService projectExportService;
    @Mock
    private IRpmProjectWorkflowCoordinator projectWorkflowCoordinator;

    @InjectMocks
    private RpmProjectServiceImpl projectService;

    @Test
    void facade_shouldForwardTraceExportAndDashboard() {
        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        List<RpmProjectProcessTraceVo> traces = List.of(new RpmProjectProcessTraceVo());
        List<RpmProjectStatusLogVo> logs = List.of(new RpmProjectStatusLogVo());
        RpmDashboardSummaryVo summary = new RpmDashboardSummaryVo();
        when(projectTraceService.listProcessTrace(bo)).thenReturn(traces);
        when(projectTraceService.listProjectStatusLogs(bo)).thenReturn(logs);
        when(dashboardQueryService.getDashboardSummary()).thenReturn(summary);

        assertSame(traces, projectService.listProcessTrace(bo));
        assertSame(logs, projectService.listProjectStatusLogs(bo));
        assertSame(summary, projectService.getDashboardSummary());

        HttpServletResponse response = Mockito.mock(HttpServletResponse.class);
        projectService.exportProcessTrace(bo, response);
        projectService.exportProjectStatusLogs(bo, response);
        RpmProjectQueryBo listBo = new RpmProjectQueryBo();
        projectService.exportProjectList(listBo, response);

        verify(projectExportService).exportProcessTrace(bo, response);
        verify(projectExportService).exportProjectStatusLogs(bo, response);
        verify(projectExportService).exportProjectList(listBo, response);
    }
}
