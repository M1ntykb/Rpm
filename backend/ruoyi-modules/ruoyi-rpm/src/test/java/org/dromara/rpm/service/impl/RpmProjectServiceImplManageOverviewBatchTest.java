package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.service.support.RpmProjectClosureWorkflowSupport;
import org.dromara.rpm.service.support.RpmProjectLifecycleErrorMessages;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowMasterTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowVariableSupport;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.vo.RpmProjectManageOverviewVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplManageOverviewBatchTest {

    @Mock
    private RpmProjectMapper baseMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
    @Mock
    private org.dromara.rpm.service.IRpmProjectDashboardService dashboardQueryService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectTraceService traceQueryService;
    @Mock
    private org.dromara.rpm.service.IRpmProjectExportService exportService;
    @Mock
    private org.dromara.rpm.service.support.RpmProjectWorkflowCoordinator workflowCoordinator;
    @Mock
    private RpmProjectStatusLogMapper statusLogMapper;
    @Mock
    private RpmProjectStatusLogService projectStatusLogService;
    @Mock
    private RpmProjectApprovalMapper projectApprovalMapper;
    @Mock
    private RpmProjectApplyMapper projectApplyMapper;
    @Mock
    private RpmBudgetExecutionMapper budgetExecutionMapper;
    @Mock
    private RpmAchievementMapper achievementMapper;
    @Mock
    private RpmProjectMilestoneMapper milestoneMapper;
    @Mock
    private RpmProjectMemberMapper projectMemberMapper;
    @Mock
    private RpmProjectFileMapper projectFileMapper;
    @Mock
    private RpmProjectDocTypeMapper projectDocTypeMapper;
    @Mock
    private IRpmApplyValidationService applyValidationService;
    @Mock
    private RpmWorkflowMasterTransactionHelper workflowMasterTransactionHelper;
    @Mock
    private RpmWorkflowVariableSupport workflowVariableSupport;
    @Mock
    private RpmProjectClosureRequestMapper projectClosureRequestMapper;
    @Mock
    private RpmProjectClosureWorkflowSupport closureWorkflowSupport;
    @Mock
    private RpmSlaveTransactionHelper slaveTransactionHelper;
    @Mock
    private org.dromara.rpm.service.support.applyform.RpmApplyFormDataQualitySupport applyFormDataQualitySupport;

    @InjectMocks
    private RpmProjectServiceImpl projectService;

    @BeforeEach
    void runSlaveTxInline() {
        lenient().doAnswer(inv -> {
            inv.getArgument(0, Runnable.class).run();
            return null;
        }).when(slaveTransactionHelper).runInNewSlaveTransaction(any());
    }

    @Test
    void getManageOverviewBatch_shouldAggregateByProjectId() {
        RpmProject p1 = new RpmProject();
        p1.setProjectId(1001L);
        RpmProject p2 = new RpmProject();
        p2.setProjectId(1002L);
        when(baseMapper.selectByIds(any())).thenReturn(List.of(p1, p2));

        RpmProjectMilestone m1 = new RpmProjectMilestone();
        m1.setProjectId(1001L);
        m1.setMilestoneStatus("2");
        RpmProjectMilestone m2 = new RpmProjectMilestone();
        m2.setProjectId(1001L);
        m2.setMilestoneStatus("1");
        RpmProjectMilestone m3 = new RpmProjectMilestone();
        m3.setProjectId(1002L);
        m3.setMilestoneStatus("2");
        when(milestoneMapper.selectList(any())).thenReturn(List.of(m1, m2, m3));

        RpmBudgetExecution e1 = new RpmBudgetExecution();
        e1.setProjectId(1001L);
        e1.setAmount(new BigDecimal("120.50"));
        RpmBudgetExecution e2 = new RpmBudgetExecution();
        e2.setProjectId(1001L);
        e2.setAmount(new BigDecimal("80.00"));
        RpmBudgetExecution e3 = new RpmBudgetExecution();
        e3.setProjectId(1002L);
        e3.setAmount(new BigDecimal("20.00"));
        when(budgetExecutionMapper.selectList(any())).thenReturn(List.of(e1, e2, e3));

        RpmAchievement a1 = new RpmAchievement();
        a1.setProjectId(1001L);
        RpmAchievement a2 = new RpmAchievement();
        a2.setProjectId(1001L);
        when(achievementMapper.selectList(any())).thenReturn(List.of(a1, a2));

        Map<Long, RpmProjectManageOverviewVo> result = projectService.getManageOverviewBatch(List.of(1001L, 1002L));

        assertEquals(2, result.size());
        RpmProjectManageOverviewVo p1Overview = result.get(1001L);
        assertEquals(2L, p1Overview.getMilestoneCount());
        assertEquals(1L, p1Overview.getMilestoneCompletedCount());
        assertEquals(2L, p1Overview.getBudgetExecutionCount());
        assertEquals(0, new BigDecimal("200.50").compareTo(p1Overview.getBudgetExecutionTotalAmount()));
        assertEquals(2L, p1Overview.getAchievementCount());

        RpmProjectManageOverviewVo p2Overview = result.get(1002L);
        assertEquals(1L, p2Overview.getMilestoneCount());
        assertEquals(1L, p2Overview.getMilestoneCompletedCount());
        assertEquals(1L, p2Overview.getBudgetExecutionCount());
        assertEquals(0, new BigDecimal("20.00").compareTo(p2Overview.getBudgetExecutionTotalAmount()));
        assertEquals(0L, p2Overview.getAchievementCount());
    }

    @Test
    void getManageOverviewBatch_emptyInput_shouldReturnEmptyMap() {
        Map<Long, RpmProjectManageOverviewVo> result = projectService.getManageOverviewBatch(List.of());
        assertTrue(result.isEmpty());
    }

    @Test
    void getManageOverviewBatch_overLimit_shouldThrow() {
        List<Long> ids = new ArrayList<>();
        for (long i = 1; i <= 101; i++) {
            ids.add(i);
        }
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.getManageOverviewBatch(ids));
        assertEquals(RpmProjectLifecycleErrorMessages.CODE_OVERVIEW_BATCH_LIMIT, ex.getCode());
    }
}
