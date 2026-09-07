package org.dromara.rpm.service.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectApply;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.RpmWorkflowOutbox;
import org.dromara.rpm.handler.RpmProjectPreApplyWorkflowHandler;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectClosureRequestMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.HashMap;
import java.util.Map;

/**
 * 立项/预申报/结题起流协调器（FIND-06）：同事务写 Outbox，提交后派发。
 */
@RequiredArgsConstructor
@Component
public class RpmProjectWorkflowCoordinator {

    public static final String FLOW_CODE_PROJECT_APPROVAL = "rpm_project_approval";

    private final RpmWorkflowOutboxWriter outboxWriter;
    private final RpmWorkflowOutboxDispatcher outboxDispatcher;
    private final RpmWorkflowVariableSupport workflowVariableSupport;
    private final RpmProjectClosureWorkflowSupport closureWorkflowSupport;
    private final RpmProjectApplyMapper projectApplyMapper;
    private final RpmProjectClosureRequestMapper projectClosureRequestMapper;

    public void startPreApplyFlow(RpmProject project) {
        if (project.getFlowInstanceId() != null) {
            return;
        }
        Map<String, Object> vars = baseProjectVars(project);
        workflowVariableSupport.putDeptRouteVars(vars, project);
        String businessId = RpmWorkflowBusinessKeys.compose(
            project.getProjectId(), RpmProjectPreApplyWorkflowHandler.FLOW_CODE, resolveFlowBusinessVersion(project.getProjectId()));
        Long instanceId = enqueueAndDispatch(RpmWorkflowOutboxCommand.builder()
            .aggregateType(RpmWorkflowOutbox.AGGREGATE_PROJECT)
            .aggregateId(project.getProjectId())
            .projectId(project.getProjectId())
            .flowCode(RpmProjectPreApplyWorkflowHandler.FLOW_CODE)
            .businessId(businessId)
            .variables(vars)
            .build());
        applyStartedInstance(project, instanceId, RpmProjectLifecycleErrorMessages.preApplyFlowStartFailed());
    }

    public void startProjectApprovalFlow(RpmProject project) {
        if (project.getFlowInstanceId() != null) {
            return;
        }
        Map<String, Object> vars = baseProjectVars(project);
        workflowVariableSupport.putDeptRouteVars(vars, project);
        String businessId = RpmWorkflowBusinessKeys.compose(
            project.getProjectId(), FLOW_CODE_PROJECT_APPROVAL, resolveFlowBusinessVersion(project.getProjectId()));
        Long instanceId = enqueueAndDispatch(RpmWorkflowOutboxCommand.builder()
            .aggregateType(RpmWorkflowOutbox.AGGREGATE_PROJECT)
            .aggregateId(project.getProjectId())
            .projectId(project.getProjectId())
            .flowCode(FLOW_CODE_PROJECT_APPROVAL)
            .businessId(businessId)
            .variables(vars)
            .build());
        applyStartedInstance(project, instanceId, RpmProjectLifecycleErrorMessages.approvalFlowStartFailed());
    }

    public void startClosureFlow(RpmProjectClosureRequest row, RpmProject project) {
        StartProcessDTO dto = closureWorkflowSupport.buildStartProcessDto(row, project);
        Long instanceId = enqueueAndDispatch(RpmWorkflowOutboxCommand.builder()
            .aggregateType(RpmWorkflowOutbox.AGGREGATE_CLOSURE_REQUEST)
            .aggregateId(row.getRequestId())
            .projectId(row.getProjectId())
            .flowCode(dto.getFlowCode())
            .businessId(dto.getBusinessId())
            .variables(dto.getVariables())
            .build());
        if (instanceId != null) {
            row.setFlowInstanceId(instanceId);
            projectClosureRequestMapper.updateById(row);
            return;
        }
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw RpmProjectLifecycleErrorMessages.closureFlowStartFailed();
        }
    }

    private static void applyStartedInstance(RpmProject project, Long instanceId, RuntimeException syncFailure) {
        if (instanceId != null) {
            project.setFlowInstanceId(instanceId);
            return;
        }
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw syncFailure;
        }
    }

    private Long enqueueAndDispatch(RpmWorkflowOutboxCommand command) {
        RpmWorkflowOutbox row = outboxWriter.enqueue(command);
        return outboxDispatcher.dispatchAfterCommitOrNow(row);
    }

    private static Map<String, Object> baseProjectVars(RpmProject project) {
        Map<String, Object> vars = new HashMap<>(12);
        vars.put("ignore", true);
        vars.put("projectId", project.getProjectId());
        vars.put("projectName", project.getProjectName());
        vars.put("projectCategory", project.getProjectCategory());
        vars.put("totalBudgetAmount", project.getTotalBudgetAmount());
        return vars;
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
