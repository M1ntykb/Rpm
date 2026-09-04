package org.dromara.rpm.handler;

import cn.hutool.core.map.MapUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.service.IRpmProjectUpgradeService;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowBusinessKeys;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 项目升级申报与工作流联动
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RpmProjectUpgradeWorkflowHandler {

    public static final String FLOW_CODE = "rpm_project_upgrade";

    private final RpmSlaveTransactionHelper slaveTransactionHelper;
    private final IRpmProjectUpgradeService upgradeService;

    @EventListener(condition = "#processEvent.flowCode == 'rpm_project_upgrade'")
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
        Long upgradeId = RpmWorkflowBusinessKeys.parseEntityIdOrNull(bizId);
        if (upgradeId == null) {
            log.warn("升级申报流程业务主键非法: {}", bizId);
            return;
        }
        String status = processEvent.getStatus();
        Map<String, Object> params = processEvent.getParams();
        String message = params == null ? null : MapUtil.getStr(params, "message");

        if (BusinessStatusEnum.FINISH.getStatus().equals(status)) {
            upgradeService.finishByWorkflow(upgradeId, true, message, LoginHelper.getUserId());
            return;
        }
        if (BusinessStatusEnum.BACK.getStatus().equals(status)
            || BusinessStatusEnum.CANCEL.getStatus().equals(status)
            || BusinessStatusEnum.INVALID.getStatus().equals(status)
            || BusinessStatusEnum.TERMINATION.getStatus().equals(status)) {
            upgradeService.finishByWorkflow(
                upgradeId, false, StringUtils.blankToDefault(message, "流程驳回/撤销/终止"),
                LoginHelper.getUserId());
        }
    }
}
