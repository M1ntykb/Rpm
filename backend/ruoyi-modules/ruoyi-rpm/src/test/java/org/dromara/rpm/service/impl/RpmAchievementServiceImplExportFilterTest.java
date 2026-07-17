package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.bo.RpmAchievementBo;
import org.dromara.rpm.domain.vo.RpmAchievementCollectionExportVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmAchievementServiceImplExportFilterTest {

    @Mock
    private RpmAchievementMapper achievementMapper;
    @Mock
    private IRpmProjectService projectService;

    @InjectMocks
    private RpmAchievementServiceImpl achievementService;

    @Test
    void buildCollectionExport_missingProjectId_shouldThrow() {
        RpmAchievementBo bo = new RpmAchievementBo();
        ServiceException ex = assertThrows(ServiceException.class, () -> achievementService.buildCollectionExport(bo));
        assertEquals("项目ID不能为空", ex.getMessage());
    }

    @Test
    void buildCollectionExport_shouldAggregateByFilteredRows() {
        long projectId = 400003L;
        RpmAchievementBo bo = new RpmAchievementBo();
        bo.setProjectId(projectId);
        bo.setAchvType("PAPER");

        doNothing().when(projectService).ensureInProgressOrCompleted(projectId);

        RpmAchievement a1 = new RpmAchievement();
        a1.setProjectId(projectId);
        a1.setAchvType("PAPER");
        RpmAchievement a2 = new RpmAchievement();
        a2.setProjectId(projectId);
        a2.setAchvType("PAPER");
        RpmAchievement a3 = new RpmAchievement();
        a3.setProjectId(projectId);
        a3.setAchvType("PATENT");
        when(achievementMapper.selectList(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(a1, a2, a3));

        List<RpmAchievementCollectionExportVo> rows = achievementService.buildCollectionExport(bo);

        assertEquals(3, rows.size());
        assertEquals("合计", rows.get(0).getAchvType());
        assertEquals(3L, rows.get(0).getCount());
        assertEquals("PAPER", rows.get(1).getAchvType());
        assertEquals(2L, rows.get(1).getCount());
        assertEquals("PATENT", rows.get(2).getAchvType());
        assertEquals(1L, rows.get(2).getCount());
        verify(projectService).ensureInProgressOrCompleted(projectId);
    }
}
