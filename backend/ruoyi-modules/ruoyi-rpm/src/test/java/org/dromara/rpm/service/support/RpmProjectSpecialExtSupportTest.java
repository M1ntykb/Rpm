package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.RpmProjectOpenExt;
import org.dromara.rpm.domain.bo.RpmProjectOpenExtBo;
import org.dromara.rpm.domain.constant.RpmProjectKind;
import org.dromara.rpm.mapper.RpmProjectCoopExtMapper;
import org.dromara.rpm.mapper.RpmProjectOpenExtMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectSpecialExtSupportTest {

    @Mock
    private RpmProjectOpenExtMapper openExtMapper;
    @Mock
    private RpmProjectCoopExtMapper coopExtMapper;

    @InjectMocks
    private RpmProjectSpecialExtSupport support;

    @Test
    void saveExt_openTopic_insertsOpenRow() {
        RpmProjectOpenExtBo bo = new RpmProjectOpenExtBo();
        bo.setOpenYear(2026);
        bo.setGuideName("开放指南");
        when(openExtMapper.selectById(9L)).thenReturn(null);
        when(openExtMapper.insert(any(RpmProjectOpenExt.class))).thenReturn(1);

        support.saveExt(9L, RpmProjectKind.OPEN_TOPIC, bo, null);

        ArgumentCaptor<RpmProjectOpenExt> captor = ArgumentCaptor.forClass(RpmProjectOpenExt.class);
        verify(openExtMapper).insert(captor.capture());
        assertEquals(9L, captor.getValue().getProjectId());
        assertEquals("开放指南", captor.getValue().getGuideName());
        verify(coopExtMapper, never()).insert(any(org.dromara.rpm.domain.RpmProjectCoopExt.class));
    }
}
