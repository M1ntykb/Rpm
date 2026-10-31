package org.dromara.rpm.handler;

import cn.hutool.core.map.MapUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowBusinessKeys;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 预申报审批与工作流联动：businessId = projectId
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RpmProjectPreApplyWorkflowHandler {

    public static final String FLOW_CODE = "rpm_project_pre_apply";

    private final RpmSlaveTransactionHelper slaveTransactionHelper;
    private final IRpmProjectService projectService;
    private final RpmProjectCorrectionWorkflowHandler correctionHandler;

    @EventListener(condition = "#processEvent.flowCode == 'rpm_project_pre_apply'")
    public void onProcessEvent(ProcessEvent processEvent) {
        slaveTransactionHelper.runInNewSlaveTransaction(() -> handleProcessEvent(processEvent));
    }

    private void handleProcessEvent(ProcessEvent processEvent) {
        if (Boolean.TRUE.equals(processEvent.getSubmit())) {
            return;
        }
        String bizId = processEvent.getBusinessId();
        if (StringUtils.isBlank(bizId)) {
            return;
        }
        Long projectId = RpmWorkflowBusinessKeys.parseEntityIdOrNull(bizId);
        if (projectId == null) {
            log.warn("预申报流程业务主键非法: {}", bizId);
            return;
        }
        String status = processEvent.getStatus();
        Map<String, Object> params = processEvent.getParams();
        String message = params == null ? null : MapUtil.getStr(params, "message");
        Long instanceId = processEvent.getInstanceId();

        if (BusinessStatusEnum.FINISH.getStatus().equals(status)) {
            correctionHandler.onProcessEvent(processEvent);
            projectService.finishPreApplyFromWorkflow(projectId, true, message, LoginHelper.getUserId(), instanceId);
            return;
        }
        if (BusinessStatusEnum.BACK.getStatus().equals(status)
            || BusinessStatusEnum.CANCEL.getStatus().equals(status)
            || BusinessStatusEnum.INVALID.getStatus().equals(status)
            || BusinessStatusEnum.TERMINATION.getStatus().equals(status)) {
            if (BusinessStatusEnum.BACK.getStatus().equals(status)) {
                correctionHandler.onProcessEvent(processEvent);
            }
            projectService.finishPreApplyFromWorkflow(
                projectId, false, StringUtils.blankToDefault(message, "流程驳回/撤销/终止"),
                LoginHelper.getUserId(), instanceId);
        }
    }
}
