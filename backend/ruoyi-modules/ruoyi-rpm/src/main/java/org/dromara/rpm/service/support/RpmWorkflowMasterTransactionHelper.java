package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.common.core.domain.dto.StartProcessReturnDTO;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.service.WorkflowService;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 将 Warm-Flow 起流固定到主库并在<strong>新事务</strong>中执行，避免与 {@code @DS("slave")} 科研业务方法的外层事务绑在同一连接上。
 *
 * <p>若在外层从库事务中直接调用 {@link WorkflowService#startWorkFlow}，动态数据源仍可能沿用从库连接参与 Spring 事务同步，
 * 主库写失败或回滚时会将外层标为 {@code rollback-only}，客户端表现为：
 * {@code Transaction rolled back because it has been marked as rollback-only}。</p>
 *
 * <p>流程办结回写科研从库请使用 {@link RpmSlaveTransactionHelper}。</p>
 */
@Component
@RequiredArgsConstructor
public class RpmWorkflowMasterTransactionHelper {

    private final WorkflowService workflowService;

    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public StartProcessReturnDTO startWorkFlowInNewMasterTransaction(StartProcessDTO dto) {
        if (dto != null && StringUtils.isNotBlank(dto.getBusinessId())) {
            Long existing = workflowService.getInstanceIdByBusinessId(dto.getBusinessId());
            if (existing != null) {
                String status = workflowService.getBusinessStatus(dto.getBusinessId());
                if (BusinessStatusEnum.DRAFT.getStatus().equals(status)
                    || BusinessStatusEnum.WAITING.getStatus().equals(status)) {
                    StartProcessReturnDTO reused = new StartProcessReturnDTO();
                    reused.setProcessInstanceId(existing);
                    return reused;
                }
            }
        }
        return workflowService.startWorkFlow(dto);
    }
}
