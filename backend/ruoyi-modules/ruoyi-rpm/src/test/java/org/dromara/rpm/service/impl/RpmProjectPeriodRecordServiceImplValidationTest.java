package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.domain.bo.RpmProjectPeriodRecordBo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectPeriodRecordMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmPeriodRecordErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectPeriodRecordServiceImplValidationTest {

    private static final long PROJECT_ID = 490003L;

    @Mock
    private RpmProjectPeriodRecordMapper recordMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private IRpmProjectService projectService;

    @InjectMocks
    private RpmProjectPeriodRecordServiceImpl periodRecordService;

    @Test
    void insertByBo_whenRecordModeInvalid_shouldThrow520506() {
        doNothing().when(projectService).ensureInProgressOrCompleted(PROJECT_ID);
        doNothing().when(projectService).ensureNotCompleted(PROJECT_ID);

        RpmProjectPeriodRecordBo bo = new RpmProjectPeriodRecordBo();
        bo.setProjectId(PROJECT_ID);
        bo.setRecordMode("INVALID");

        ServiceException ex = assertThrows(ServiceException.class, () -> periodRecordService.insertByBo(bo));

        assertEquals(RpmPeriodRecordErrorMessages.CODE_RECORD_MODE_INVALID, ex.getCode());
        verify(recordMapper, never()).insert(any(RpmProjectPeriodRecord.class));
    }
}
