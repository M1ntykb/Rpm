package org.dromara.rpm.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.rpm.domain.vo.RpmWorkflowOutboxAdminVo;

/**
 * 工作流 Outbox 运维：死信重放与业务回退（超管 / rpm_admin）。
 */
public interface IRpmWorkflowOutboxOpsService {

    TableDataInfo<RpmWorkflowOutboxAdminVo> listDead(PageQuery pageQuery);

    /**
     * 将 DEAD 行改回 PENDING 并异步投递消费者。默认重置 attempt_count。
     * <p>不刷新 payload：沿用提交时快照；业务已变请先 {@link #revertBusiness(Long)} 再重新提交。
     */
    RpmWorkflowOutboxAdminVo replay(Long outboxId, boolean resetAttemptCount);

    /**
     * DEAD 且尚未挂上流程实例时，把预申报/正式申报/升类回退到可再提交，并释放幂等键。
     */
    RpmWorkflowOutboxAdminVo revertBusiness(Long outboxId);
}
