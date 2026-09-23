package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.constant.RpmWorkflowOutboxEntityType;
import org.dromara.rpm.handler.RpmProjectPreApplyWorkflowHandler;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.service.IRpmProjectWorkflowCoordinator;
import org.dromara.rpm.service.support.RpmProjectClosureWorkflowSupport;
import org.dromara.rpm.service.support.RpmWorkflowBusinessKeys;
import org.dromara.rpm.service.support.RpmWorkflowOutboxCommand;
import org.dromara.rpm.service.support.RpmWorkflowBizExtSupport;
import org.dromara.rpm.service.support.RpmWorkflowOutboxPublisher;
import org.dromara.rpm.service.support.RpmWorkflowVariableSupport;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 项目起流编排：组装流程变量并委托 {@link RpmWorkflowOutboxPublisher} 写入从库 Outbox。
 * <p>无独立事务，加入调用方从库事务，避免 FIND-02 同提交语义回退。
 */
@Service
@DS("slave")
public class RpmProjectWorkflowCoordinatorImpl implements IRpmProjectWorkflowCoordinator {

    private final RpmWorkflowOutboxPublisher workflowOutboxPublisher;
    private final RpmWorkflowVariableSupport workflowVariableSupport;
    private final RpmProjectClosureWorkflowSupport closureWorkflowSupport;
    private final RpmProjectApplyMapper projectApplyMapper;

    public RpmProjectWorkflowCoordinatorImpl(RpmWorkflowOutboxPublisher workflowOutboxPublisher,
                                             RpmWorkflowVariableSupport workflowVariableSupport,
                                             RpmProjectClosureWorkflowSupport closureWorkflowSupport,
                                             RpmProjectApplyMapper projectApplyMapper) {
        this.workflowOutboxPublisher = workflowOutboxPublisher;
        this.workflowVariableSupport = workflowVariableSupport;
        this.closureWorkflowSupport = closureWorkflowSupport;
        this.projectApplyMapper = projectApplyMapper;
    }

    @Override
    public void startProjectApprovalFlow(RpmProject project) {
        if (project.getFlowInstanceId() != null) {
            return;
        }
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(RpmWorkflowBusinessKeys.compose(
            project.getProjectId(), FLOW_CODE_PROJECT_APPROVAL, resolveFlowBusinessVersion(project.getProjectId())));
        dto.setFlowCode(FLOW_CODE_PROJECT_APPROVAL);
        Map<String, Object> vars = new HashMap<>(12);
        vars.put("ignore", true);
        vars.put("projectId", project.getProjectId());
        vars.put("projectName", project.getProjectName());
        vars.put("projectCategory", project.getProjectCategory());
        vars.put("totalBudgetAmount", project.getTotalBudgetAmount());
        workflowVariableSupport.putDeptRouteVars(vars, project);
        dto.setVariables(vars);
        RpmWorkflowBizExtSupport.apply(dto, project, FLOW_CODE_PROJECT_APPROVAL);
        enqueueWorkflow(RpmWorkflowOutboxEntityType.PROJECT, project.getProjectId(), project, dto);
    }

    @Override
    public void startPreApplyFlow(RpmProject project) {
        if (project.getFlowInstanceId() != null) {
            return;
        }
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(RpmWorkflowBusinessKeys.compose(
            project.getProjectId(), RpmProjectPreApplyWorkflowHandler.FLOW_CODE,
            resolveFlowBusinessVersion(project.getProjectId())));
        dto.setFlowCode(RpmProjectPreApplyWorkflowHandler.FLOW_CODE);
        Map<String, Object> vars = new HashMap<>(12);
        vars.put("ignore", true);
        vars.put("projectId", project.getProjectId());
        vars.put("projectName", project.getProjectName());
        vars.put("projectCategory", project.getProjectCategory());
        vars.put("totalBudgetAmount", project.getTotalBudgetAmount());
        workflowVariableSupport.putDeptRouteVars(vars, project);
        dto.setVariables(vars);
        RpmWorkflowBizExtSupport.apply(dto, project, RpmProjectPreApplyWorkflowHandler.FLOW_CODE);
        enqueueWorkflow(RpmWorkflowOutboxEntityType.PROJECT, project.getProjectId(), project, dto);
    }

    @Override
    public void startClosureFlow(RpmProjectClosureRequest request, RpmProject project) {
        StartProcessDTO dto = closureWorkflowSupport.buildStartProcessDto(request, project);
        enqueueWorkflow(RpmWorkflowOutboxEntityType.CLOSURE_REQUEST, request.getRequestId(), project, dto);
    }

    @Override
    public boolean hasUnresolvedProjectCommand(Long projectId) {
        return workflowOutboxPublisher.hasUnresolvedCommand(RpmWorkflowOutboxEntityType.PROJECT, projectId);
    }

    private void enqueueWorkflow(RpmWorkflowOutboxEntityType entityType, Long entityId,
                                 RpmProject project, StartProcessDTO dto) {
        workflowOutboxPublisher.enqueue(RpmWorkflowOutboxCommand.of(entityType, entityId, project, dto));
    }

    private int resolveFlowBusinessVersion(Long projectId) {
        if (projectId == null) {
            return 0;
        }
        RpmProjectApply pa = projectApplyMapper.selectOne(
            Wrappers.<RpmProjectApply>lambdaQuery().eq(RpmProjectApply::getProjectId, projectId));
        if (pa == null || pa.getSubmitCount() == null) {
            return 0;
        }
        return pa.getSubmitCount();
    }
}
