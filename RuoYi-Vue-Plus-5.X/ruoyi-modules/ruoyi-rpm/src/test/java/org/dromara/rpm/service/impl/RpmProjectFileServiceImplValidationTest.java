package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.bo.RpmProjectFileBo;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmProjectFileErrorMessages;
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
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectFileServiceImplValidationTest {

    private static final long PROJECT_ID = 490003L;

    @Mock
    private RpmProjectFileMapper fileMapper;
    @Mock
    private RpmProjectDocTypeMapper docTypeMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private IRpmProjectService projectService;

    @InjectMocks
    private RpmProjectFileServiceImpl projectFileService;

    @Test
    void insertByBo_whenDocTypeMissing_shouldThrow520603() {
        doNothing().when(projectService).ensureInProgressOrCompleted(PROJECT_ID);
        doNothing().when(projectService).ensureProjectFileWritable(PROJECT_ID);
        when(docTypeMapper.selectById(999L)).thenReturn(null);

        RpmProjectFileBo bo = new RpmProjectFileBo();
        bo.setProjectId(PROJECT_ID);
        bo.setDocTypeId(999L);
        bo.setOssId(1L);

        ServiceException ex = assertThrows(ServiceException.class, () -> projectFileService.insertByBo(bo));

        assertEquals(RpmProjectFileErrorMessages.CODE_DOC_TYPE_INVALID, ex.getCode());
        verify(fileMapper, never()).insert(any(RpmProjectFile.class));
    }
}
