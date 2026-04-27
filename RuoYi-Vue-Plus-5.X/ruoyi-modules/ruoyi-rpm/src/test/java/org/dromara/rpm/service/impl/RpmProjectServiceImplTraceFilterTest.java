package org.dromara.rpm.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.service.WorkflowService;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.RpmProjectStatusLog;
import org.dromara.rpm.domain.bo.RpmProjectTraceQueryBo;
import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.rpm.mapper.RpmAchievementMapper;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectApprovalMapper;
import org.dromara.rpm.mapper.RpmProjectDocTypeMapper;
import org.dromara.rpm.mapper.RpmProjectFileMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.mapper.RpmProjectMemberMapper;
import org.dromara.rpm.mapper.RpmProjectMilestoneMapper;
import org.dromara.rpm.mapper.RpmProjectStatusLogMapper;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.RpmProjectStatusLogService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectServiceImplTraceFilterTest {

    @Mock
    private RpmProjectMapper baseMapper;
    @Mock
    private RpmApplyPlanMapper applyPlanMapper;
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
    private WorkflowService workflowService;

    @InjectMocks
    private RpmProjectServiceImpl projectService;

    @Test
    void listProjectStatusLogs_missingProject_shouldThrow() {
        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(1001L);
        when(baseMapper.selectById(1001L)).thenReturn(null);
        ServiceException ex = assertThrows(ServiceException.class, () -> projectService.listProjectStatusLogs(bo));
        assertEquals("项目不存在", ex.getMessage());
    }

    @Test
    void listProcessTrace_traceTypeFilter_shouldKeepStatusLogsOnly() {
        long projectId = 1002L;
        RpmProject project = new RpmProject();
        project.setProjectId(projectId);
        project.setProjectStatus("IN_PROGRESS");
        when(baseMapper.selectById(projectId)).thenReturn(project);

        RpmProjectStatusLog statusLog = new RpmProjectStatusLog();
        statusLog.setLogId(1L);
        statusLog.setProjectId(projectId);
        statusLog.setChangeType("PROJECT_STATUS");
        statusLog.setFieldCode("project_status");
        statusLog.setBeforeValue("IN_PROGRESS");
        statusLog.setAfterValue("SUSPENDED");
        statusLog.setOperatorId(2001L);
        statusLog.setOperateTime(new Date());
        when(statusLogMapper.selectList(any())).thenReturn(List.of(statusLog));

        RpmProjectApproval approval = new RpmProjectApproval();
        approval.setApprovalId(2L);
        approval.setProjectId(projectId);
        approval.setApprovalStage("FORMAL_APPLY");
        approval.setApprovalResult("1");
        approval.setApproverUserId(2003L);
        approval.setApprovalTime(new Date());
        when(projectApprovalMapper.selectList(any())).thenReturn(List.of(approval));

        RpmProjectTraceQueryBo bo = new RpmProjectTraceQueryBo();
        bo.setProjectId(projectId);
        bo.setTraceType("STATUS_LOG");

        List<RpmProjectProcessTraceVo> traces = projectService.listProcessTrace(bo);

        assertEquals(1, traces.size());
        assertEquals("STATUS_LOG", traces.get(0).getTraceType());
        assertEquals(2001L, traces.get(0).getOperatorUserId());
    }
}
