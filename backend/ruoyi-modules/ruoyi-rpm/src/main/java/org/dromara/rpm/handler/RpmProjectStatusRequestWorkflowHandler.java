package org.dromara.rpm.handler;

import cn.hutool.core.map.MapUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.constant.RpmProjectStatusRequestStatus;
import org.dromara.rpm.mapper.RpmProjectStatusRequestMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowBusinessKeys;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;

/**
 * 项目状态变更申请与工作流联动：监听 {@link ProcessEvent}，在流程通过/驳回时回写业务表并驱动项目状态。
 * <p>
 * 流程编码固定为 {@value #FLOW_CODE}，业务主键为申请主键 {@code request_id}（字符串），与 warm-flow 实例 {@code business_id} 一致。
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RpmProjectStatusRequestWorkflowHandler {

    public static final String FLOW_CODE = "rpm_project_status_request";

    private final RpmSlaveTransactionHelper slaveTransactionHelper;
    private final RpmProjectStatusRequestMapper requestMapper;
    private final IRpmProjectService projectService;

    @EventListener(condition = "#processEvent.flowCode == 'rpm_project_status_request'")
    public void onProcessEvent(ProcessEvent processEvent) {
        slaveTransactionHelper.runInNewSlaveTransaction(() -> handleProcessEvent(processEvent));
    }

    private void handleProcessEvent(ProcessEvent processEvent) {
        // 办结回写忽略数据权限，避免审批人范围外导致申请/项目行读不到、业务表未更新
        RpmDataPermissionIgnores.ignore(() -> doHandleProcessEvent(processEvent));
    }

    private void doHandleProcessEvent(ProcessEvent processEvent) {
        if (Boolean.TRUE.equals(processEvent.getSubmit())) {
            return;
        }
        String bizId = processEvent.getBusinessId();
        if (StringUtils.isBlank(bizId)) {
            return;
        }
        Long requestId = RpmWorkflowBusinessKeys.parseEntityIdOrNull(bizId);
        if (requestId == null) {
            log.warn("状态变更流程业务主键非法: {}", bizId);
            return;
        }
        RpmProjectStatusRequest req = requestMapper.selectByIdForUpdate(requestId);
        if (req == null) {
            log.warn("状态变更申请不存在，requestId={}", requestId);
            return;
        }
        String status = processEvent.getStatus();
        Map<String, Object> params = processEvent.getParams();
        String message = params == null ? null : MapUtil.getStr(params, "message");

        if (BusinessStatusEnum.FINISH.getStatus().equals(status)) {
            finishApproved(req, message);
            return;
        }
        if (BusinessStatusEnum.BACK.getStatus().equals(status)
            || BusinessStatusEnum.CANCEL.getStatus().equals(status)
            || BusinessStatusEnum.INVALID.getStatus().equals(status)
            || BusinessStatusEnum.TERMINATION.getStatus().equals(status)) {
            finishRejected(req, message);
        }
    }

    private void finishApproved(RpmProjectStatusRequest req, String message) {
        if (!RpmProjectStatusRequestStatus.isSubmitted(req.getRequestStatus())) {
            log.info("状态变更申请已终态，跳过重复 finish 事件，requestId={}", req.getRequestId());
            return;
        }
        projectService.ensureEligibleForStatusRequest(req.getProjectId());
        String reason = "状态变更申请通过（流程）：" + StringUtils.blankToDefault(message, "");
        projectService.applyApprovedProjectStatusChange(
            req.getProjectId(),
            req.getFromProjectStatus(),
            req.getToProjectStatus(),
            reason);
        req.setRequestStatus(RpmProjectStatusRequestStatus.APPROVED);
        req.setApproveRemark(RpmApprovalCommonSupport.clipRemark(message));
        req.setApproveUserId(LoginHelper.getUserId());
        req.setFinishTime(new Date());
        requestMapper.updateById(req);
    }

    private void finishRejected(RpmProjectStatusRequest req, String message) {
        if (!RpmProjectStatusRequestStatus.isSubmitted(req.getRequestStatus())) {
            return;
        }
        req.setRequestStatus(RpmProjectStatusRequestStatus.REJECTED);
        req.setApproveRemark(RpmApprovalCommonSupport.clipRemark(StringUtils.blankToDefault(message, "流程驳回/撤销/终止")));
        req.setApproveUserId(LoginHelper.getUserId());
        req.setFinishTime(new Date());
        requestMapper.updateById(req);
    }
}
