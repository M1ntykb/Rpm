package org.dromara.rpm.service;

import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectClosureRequest;

/**
 * 项目起流 / Outbox 登记编排（从 {@code RpmProjectServiceImpl} 绞杀抽出）。
 * <p>不包含 Outbox 消费、办结回写或状态机本身；调用方须在既有从库事务内调用，以保持 FIND-02 同提交语义。
 */
public interface IRpmProjectWorkflowCoordinator {

    String FLOW_CODE_PROJECT_APPROVAL = "rpm_project_approval";

    /**
     * 预申报审批流：组装 StartProcessDTO 并写入 Outbox。
     */
    void startPreApplyFlow(RpmProject project);

    /**
     * 正式申报立项审批流：组装 StartProcessDTO 并写入 Outbox。
     */
    void startProjectApprovalFlow(RpmProject project);

    /**
     * 结题完结审批流：组装 StartProcessDTO 并写入 Outbox。
     */
    void startClosureFlow(RpmProjectClosureRequest request, RpmProject project);

    /**
     * 项目主表实体是否仍有未完成的起流 Outbox（正式申报门禁：预申报流尚未落地）。
     */
    boolean hasUnresolvedProjectCommand(Long projectId);
}
