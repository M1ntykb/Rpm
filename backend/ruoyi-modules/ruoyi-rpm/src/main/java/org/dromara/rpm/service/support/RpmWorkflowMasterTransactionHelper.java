package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.domain.dto.StartProcessReturnDTO;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.service.WorkflowService;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.workflow.common.constant.FlowConstant;
import org.dromara.workflow.service.IFlwInstanceService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 将 Warm-Flow 起流固定到主库并在<strong>新事务</strong>中执行，避免与 {@code @DS("slave")} 科研业务方法的外层事务绑在同一连接上。
 *
 * <p>写路径请优先通过 {@link RpmWorkflowOutboxPublisher} 登记 Outbox；本 Helper 供 Outbox 消费者
 * 以及历史兼容调用在主库幂等起流（已有 DRAFT/WAITING 则复用 instanceId）。</p>
 *
 * <p>流程办结回写科研从库请使用 {@link RpmSlaveTransactionHelper}。</p>
 */
@Component
@RequiredArgsConstructor
public class RpmWorkflowMasterTransactionHelper {

    private final WorkflowService workflowService;
    private final ObjectProvider<IFlwInstanceService> flwInstanceService;

    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void closeRemovedProjectWorkflows(Long projectId, Set<Long> instanceIds,
                                            Set<String> businessIds, Long operatorId) {
        flwInstanceService.getObject().closeRemovedProjectInstances(projectId, instanceIds, businessIds, operatorId);
    }

    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public StartProcessReturnDTO startWorkFlowInNewMasterTransaction(StartProcessDTO dto) {
        return doStart(dto, null, null);
    }

    /**
     * 调度补偿起流：无登录上下文时回放 Outbox 中保存的发起人。
     */
    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public StartProcessReturnDTO startWorkFlowInNewMasterTransaction(StartProcessDTO dto,
                                                                     Long initiatorUserId,
                                                                     Long initiatorDeptId) {
        return doStart(dto, initiatorUserId, initiatorDeptId);
    }

    private StartProcessReturnDTO doStart(StartProcessDTO dto, Long initiatorUserId, Long initiatorDeptId) {
        applyStoredInitiator(dto, initiatorUserId, initiatorDeptId);
        if (dto != null && StringUtils.isNotBlank(dto.getBusinessId())) {
            Long existing = workflowService.getInstanceIdByBusinessId(dto.getBusinessId());
            if (existing != null) {
                String status = workflowService.getBusinessStatus(dto.getBusinessId());
                if (BusinessStatusEnum.WAITING.getStatus().equals(status)
                    || BusinessStatusEnum.FINISH.getStatus().equals(status)) {
                    StartProcessReturnDTO reused = new StartProcessReturnDTO();
                    reused.setProcessInstanceId(existing);
                    return reused;
                }
                if (BusinessStatusEnum.DRAFT.getStatus().equals(status)) {
                    workflowService.startCompleteTask(dto);
                    workflowService.removeVariables(existing, FlowConstant.VAR_IGNORE);
                    StartProcessReturnDTO advanced = new StartProcessReturnDTO();
                    advanced.setProcessInstanceId(existing);
                    return advanced;
                }
            }
        }
        boolean started = workflowService.startCompleteTask(dto);
        if (!started) {
            throw new IllegalStateException("workflow startCompleteTask returned false");
        }
        Long instanceId = workflowService.getInstanceIdByBusinessId(dto.getBusinessId());
        if (instanceId != null) {
            workflowService.removeVariables(instanceId, FlowConstant.VAR_IGNORE);
        }
        StartProcessReturnDTO ret = new StartProcessReturnDTO();
        ret.setProcessInstanceId(instanceId);
        return ret;
    }

    private static void applyStoredInitiator(StartProcessDTO dto, Long initiatorUserId, Long initiatorDeptId) {
        if (dto == null) {
            return;
        }
        Map<String, Object> vars = dto.getVariables() == null ? new HashMap<>() : new HashMap<>(dto.getVariables());
        if (initiatorUserId != null) {
            vars.putIfAbsent(FlowConstant.INITIATOR, String.valueOf(initiatorUserId));
            if (StringUtils.isBlank(dto.getHandler())) {
                dto.setHandler(String.valueOf(initiatorUserId));
            }
        }
        if (initiatorDeptId != null) {
            vars.putIfAbsent(FlowConstant.INITIATOR_DEPT_ID, initiatorDeptId);
        }
        dto.setVariables(vars);
    }
}
