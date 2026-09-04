package org.dromara.rpm.service.impl;

import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.constant.RpmProjectStatus;
import org.dromara.rpm.domain.vo.RpmDashboardSummaryVo;
import org.dromara.rpm.domain.vo.RpmDashboardTodoVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RpmProjectDashboardServiceImplTest {

    @Mock
    private RpmProjectMapper projectMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private RpmBudgetExecutionMapper budgetExecutionMapper;
    @Mock
    private RpmAchievementMapper achievementMapper;
    @Mock
    private RpmProjectMilestoneMapper milestoneMapper;

    @InjectMocks
    private RpmProjectDashboardServiceImpl dashboardService;

    @Test
    void normalizeTrendMonths_shouldClampToSupported() {
        assertEquals(12, RpmProjectDashboardServiceImpl.normalizeTrendMonths(null));
        assertEquals(6, RpmProjectDashboardServiceImpl.normalizeTrendMonths(6));
        assertEquals(12, RpmProjectDashboardServiceImpl.normalizeTrendMonths(13));
    }

    @Test
    void getDashboardSummary_shouldFillCounts() {
        when(projectMapper.selectCount(any())).thenReturn(10L, 2L, 5L, 1L);
        when(achievementMapper.selectCount(any())).thenReturn(3L);
        when(milestoneMapper.selectCount(any())).thenReturn(8L, 1L);
        when(budgetExecutionMapper.selectObjs(any())).thenReturn(List.of(new BigDecimal("12.5")));

        RpmDashboardSummaryVo vo = dashboardService.getDashboardSummary();
        assertEquals(10L, vo.getTotalProjectCount());
        assertEquals(2L, vo.getPendingApprovalCount());
        assertEquals(5L, vo.getInProgressCount());
        assertEquals(1L, vo.getMonthNewCount());
        assertEquals(3L, vo.getAchievementCount());
        assertEquals(8L, vo.getMilestoneCount());
        assertEquals(1L, vo.getOverdueMilestoneCount());
        assertEquals(new BigDecimal("12.5"), vo.getBudgetExecutionTotalAmount());
    }

    @Test
    void getDashboardTodos_whenEmpty_shouldReturnPlaceholder() {
        when(milestoneMapper.selectList(any())).thenReturn(List.of());
        when(applyPlanMapper.selectList(any())).thenReturn(List.of());
        when(projectMapper.selectList(any())).thenReturn(List.of());

        List<RpmDashboardTodoVo> todos = dashboardService.getDashboardTodos();
        assertEquals(1, todos.size());
        assertEquals("success", todos.get(0).getType());
        assertFalse(todos.get(0).getTitle().contains(RpmProjectStatus.APPROVING));
    }

    @Test
    void getDashboardTodos_shouldIncludeApprovingProject() {
        when(milestoneMapper.selectList(any())).thenReturn(List.of());
        when(applyPlanMapper.selectList(any())).thenReturn(List.of());
        RpmProject p = new RpmProject();
        p.setProjectName("测试立项");
        p.setProjectStatus(RpmProjectStatus.APPROVING);
        when(projectMapper.selectList(any())).thenReturn(List.of(p));

        List<RpmDashboardTodoVo> todos = dashboardService.getDashboardTodos();
        assertEquals(1, todos.size());
        assertEquals("primary", todos.get(0).getType());
        assertEquals("项目「测试立项」待立项审批", todos.get(0).getTitle());
    }
}
