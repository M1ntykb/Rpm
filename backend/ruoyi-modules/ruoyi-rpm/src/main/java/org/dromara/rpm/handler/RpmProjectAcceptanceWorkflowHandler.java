package org.dromara.rpm.handler;

import cn.hutool.core.map.MapUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.constant.RpmProjectAcceptanceStatus;
import org.dromara.rpm.mapper.RpmProjectAcceptanceMapper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmApprovalCommonSupport;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowBusinessKeys;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;

/**
 * 项目验收评审申请与工作流联动：监听 {@link ProcessEvent}，在流程通过/驳回时回写业务表。
 * <p>
 * 流程编码固定为 {@value #FLOW_CODE}，业务主键为申请主键 {@code acceptance_id}（字符串），与 warm-flow 实例 {@code business_id} 一致。
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RpmProjectAcceptanceWorkflowHandler {

    public static final String FLOW_CODE = "rpm_project_acceptance";

    private final RpmSlaveTransactionHelper slaveTransactionHelper;
    private final RpmProjectAcceptanceMapper acceptanceMapper;
    private final IRpmProjectService projectService;

    @EventListener(condition = "#processEvent.flowCode == 'rpm_project_acceptance'")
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
        Long acceptanceId = RpmWorkflowBusinessKeys.parseEntityIdOrNull(bizId);
        if (acceptanceId == null) {
            log.warn("验收评审流程业务主键非法: {}", bizId);
            return;
        }
        RpmProjectAcceptance req = acceptanceMapper.selectByIdForUpdate(acceptanceId);
        if (req == null) {
            log.warn("验收评审申请不存在，acceptanceId={}", acceptanceId);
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

    private void finishApproved(RpmProjectAcceptance req, String message) {
        if (!RpmProjectAcceptanceStatus.isSubmitted(req.getAcceptanceStatus())) {
            log.info("验收评审申请已终态，跳过重复 finish 事件，acceptanceId={}", req.getAcceptanceId());
            return;
        }
        projectService.ensureInProgress(req.getProjectId());
        req.setAcceptanceStatus(RpmProjectAcceptanceStatus.APPROVED);
        req.setApproveRemark(RpmApprovalCommonSupport.clipRemark(message));
        req.setApproveUserId(LoginHelper.getUserId());
        req.setFinishTime(new Date());
        acceptanceMapper.updateById(req);
    }

    private void finishRejected(RpmProjectAcceptance req, String message) {
        if (!RpmProjectAcceptanceStatus.isSubmitted(req.getAcceptanceStatus())) {
            return;
        }
        req.setAcceptanceStatus(RpmProjectAcceptanceStatus.REJECTED);
        req.setApproveRemark(RpmApprovalCommonSupport.clipRemark(StringUtils.blankToDefault(message, "流程驳回/撤销/终止")));
        req.setApproveUserId(LoginHelper.getUserId());
        req.setFinishTime(new Date());
        acceptanceMapper.updateById(req);
    }
}
