package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.domain.bo.RpmProjectPeriodPersonnelLineBo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodEquipmentMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodPersonnelMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmPeriodRecordErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectPeriodRecordLineServiceTest {

    private static final long RECORD_ID = 100L;
    private static final long PROJECT_ID = 490003L;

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
    void savePersonnelLines_whenWorkHoursZero_shouldThrow520509() {
        RpmProjectPeriodRecord entity = new RpmProjectPeriodRecord();
        entity.setRecordId(RECORD_ID);
        entity.setProjectId(PROJECT_ID);
        when(recordMapper.selectById(RECORD_ID)).thenReturn(entity);
        doNothing().when(projectService).ensureInProgressOrCompleted(PROJECT_ID);
        doNothing().when(projectService).ensureNotCompleted(PROJECT_ID);

        RpmProjectPeriodPersonnelLineBo line = new RpmProjectPeriodPersonnelLineBo();
        line.setPersonName("张三");
        line.setWorkHours(BigDecimal.ZERO);

        ServiceException ex = assertThrows(ServiceException.class,
            () -> periodRecordService.savePersonnelLines(RECORD_ID, List.of(line)));

        assertEquals(RpmPeriodRecordErrorMessages.CODE_WORK_HOURS_INVALID, ex.getCode());
    }

    @Test
    void savePersonnelLines_whenPersonNameBlank_shouldThrow520508() {
        RpmProjectPeriodRecord entity = new RpmProjectPeriodRecord();
        entity.setRecordId(RECORD_ID);
        entity.setProjectId(PROJECT_ID);
        when(recordMapper.selectById(RECORD_ID)).thenReturn(entity);
        doNothing().when(projectService).ensureInProgressOrCompleted(PROJECT_ID);
        doNothing().when(projectService).ensureNotCompleted(PROJECT_ID);

        RpmProjectPeriodPersonnelLineBo line = new RpmProjectPeriodPersonnelLineBo();
        line.setPersonName(" ");
        line.setWorkHours(new BigDecimal("8"));

        ServiceException ex = assertThrows(ServiceException.class,
            () -> periodRecordService.savePersonnelLines(RECORD_ID, List.of(line)));

        assertEquals(RpmPeriodRecordErrorMessages.CODE_PERSON_NAME_REQUIRED, ex.getCode());
    }
}
