package org.dromara.rpm.service.impl;

import org.dromara.rpm.domain.bo.RpmProjectTimesheetQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectTimesheetReportVo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodEquipmentMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodPersonnelMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.dromara.common.mybatis.core.page.PageQuery;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectPeriodRecordTimesheetTest {

    @Mock
    private RpmProjectPeriodRecordMapper recordMapper;
    @Mock
    private RpmProjectPeriodPersonnelMapper personnelMapper;
    @Mock
    private RpmProjectPeriodEquipmentMapper equipmentMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private IRpmProjectService projectService;

    @InjectMocks
    private RpmProjectPeriodRecordServiceImpl periodRecordService;

    @Test
    void queryTimesheetReport_whenScopeEmpty_shouldReturnEmpty() {
        when(projectService.listProjectIdsForOngoingBusinessRead()).thenReturn(List.of());

        RpmProjectTimesheetReportVo report = periodRecordService.queryTimesheetReport(new RpmProjectTimesheetQueryBo(), new PageQuery(10, 1));

        assertEquals(0, report.getTotal());
        assertTrue(report.getRows().isEmpty());
        assertEquals(0, report.getDistinctPersonCount());
    }
}
