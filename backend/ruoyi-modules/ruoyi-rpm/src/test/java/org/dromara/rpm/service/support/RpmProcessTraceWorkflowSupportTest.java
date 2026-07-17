package org.dromara.rpm.service.support;

import org.dromara.rpm.domain.vo.RpmProjectProcessTraceVo;
import org.dromara.warm.flow.core.enums.NodeType;
import org.dromara.warm.flow.orm.entity.FlowDefinition;
import org.dromara.warm.flow.orm.entity.FlowHisTask;
import org.dromara.warm.flow.orm.mapper.FlowDefinitionMapper;
import org.dromara.warm.flow.orm.mapper.FlowHisTaskMapper;
import org.dromara.warm.flow.orm.mapper.FlowTaskMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProcessTraceWorkflowSupportTest {

    @Mock
    private FlowHisTaskMapper flowHisTaskMapper;
    @Mock
    private FlowTaskMapper flowTaskMapper;
    @Mock
    private FlowDefinitionMapper flowDefinitionMapper;

    @InjectMocks
    private RpmProcessTraceWorkflowSupport support;

    @Test
    void parseOperatorUserId_shouldTakeFirstNumericId() {
        assertEquals(2001L, RpmProcessTraceWorkflowSupport.parseOperatorUserId("2001,2002"));
        assertNull(RpmProcessTraceWorkflowSupport.parseOperatorUserId("role:rpm_admin"));
    }

    @Test
    void listWorkflowTraces_shouldMapHisTaskToVo() {
        FlowHisTask task = new FlowHisTask();
        task.setId(901L);
        task.setInstanceId(5001L);
        task.setDefinitionId(11L);
        task.setNodeType(NodeType.BETWEEN.getKey());
        task.setNodeName("科研管理员审批");
        task.setSkipType("PASS");
        task.setMessage("同意");
        task.setApprover("2001");
        task.setUpdateTime(new Date());

        when(flowHisTaskMapper.selectList(any())).thenReturn(List.of(task));
        when(flowTaskMapper.selectList(any())).thenReturn(List.of());

        FlowDefinition def = new FlowDefinition();
        def.setId(11L);
        def.setFlowName("正式申报审批");
        when(flowDefinitionMapper.selectByIds(any())).thenReturn(List.of(def));

        List<RpmProjectProcessTraceVo> rows = support.listWorkflowTraces(Map.of(5001L, 490003L));

        assertEquals(1, rows.size());
        assertEquals(RpmProcessTraceWorkflowSupport.TRACE_TYPE_WORKFLOW_TASK, rows.get(0).getTraceType());
        assertEquals(901L, rows.get(0).getRefId());
        assertEquals(490003L, rows.get(0).getProjectId());
        assertEquals(2001L, rows.get(0).getOperatorUserId());
        assertEquals(5001L, rows.get(0).getFlowInstanceId());
        assertEquals(false, rows.get(0).getWorkflowWaiting());
        assertEquals("正式申报审批 · 科研管理员审批", rows.get(0).getTitle());
    }

    @Test
    void buildWaitingSummary_shouldIncludeCountWhenMultiple() {
        assertEquals("状态：待办", RpmProcessTraceWorkflowSupport.buildWaitingSummary(1));
        assertEquals("状态：待办；待办人数：3", RpmProcessTraceWorkflowSupport.buildWaitingSummary(3));
    }
}
