package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.bo.RpmAchievementBo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmAchievementErrorMessages;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmAchievementServiceImplValidationTest {

    private static final long PROJECT_ID = 490003L;

    @Mock
    private RpmAchievementMapper achievementMapper;
    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private IRpmProjectService projectService;

    @InjectMocks
    private RpmAchievementServiceImpl achievementService;

    @Test
    void insertByBo_whenTypeInvalid_shouldThrow520405() {
        doNothing().when(projectService).ensureInProgressOrCompleted(PROJECT_ID);
        doNothing().when(projectService).ensureNotCompleted(PROJECT_ID);

        RpmAchievementBo bo = new RpmAchievementBo();
        bo.setProjectId(PROJECT_ID);
        bo.setAchvType("INVALID");
        bo.setAchvTitle("test");

        ServiceException ex = assertThrows(ServiceException.class, () -> achievementService.insertByBo(bo));

        assertEquals(RpmAchievementErrorMessages.CODE_TYPE_INVALID, ex.getCode());
        verify(achievementMapper, never()).insert(any(RpmAchievement.class));
    }

    @Test
    void insertByBo_ignoresClientPublishFlagAndAuditFields() {
        doNothing().when(projectService).ensureInProgressOrCompleted(PROJECT_ID);
        doNothing().when(projectService).ensureNotCompleted(PROJECT_ID);
        when(achievementMapper.insert(any(RpmAchievement.class))).thenReturn(1);

        RpmAchievementBo bo = new RpmAchievementBo();
        bo.setProjectId(PROJECT_ID);
        bo.setAchvType("PAPER");
        bo.setAchvTitle("test");
        bo.setIsPublished("1");
        bo.setCreateBy(987654321L);
        bo.setCreateDept(876543210L);
        bo.setCreateTime(new Date(0L));

        achievementService.insertByBo(bo);

        ArgumentCaptor<RpmAchievement> saved = ArgumentCaptor.forClass(RpmAchievement.class);
        verify(achievementMapper).insert(saved.capture());
        assertEquals("0", saved.getValue().getIsPublished());
        assertNull(saved.getValue().getPublishTime());
        assertNull(saved.getValue().getCreateBy());
        assertNull(saved.getValue().getCreateDept());
        assertNull(saved.getValue().getCreateTime());
    }
}
