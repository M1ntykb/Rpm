package org.dromara.rpm.handler;

import cn.hutool.core.map.MapUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.enums.BusinessStatusEnum;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.rpm.service.impl.RpmProjectChangeServiceImpl;
import org.dromara.rpm.service.support.RpmSlaveTransactionHelper;
import org.dromara.rpm.service.support.RpmWorkflowBusinessKeys;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 归集报批与工作流联动（复用 rpm_project_change 表）
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RpmCollectionSubmitWorkflowHandler {

    public static final String FLOW_CODE = "rpm_collection_submit";

    private final RpmSlaveTransactionHelper slaveTransactionHelper;
    private final RpmProjectChangeServiceImpl projectChangeService;

    @EventListener(condition = "#processEvent.flowCode == 'rpm_collection_submit'")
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
        Long changeId = RpmWorkflowBusinessKeys.parseEntityIdOrNull(bizId);
        if (changeId == null) {
            log.warn("归集报批流程业务主键非法: {}", bizId);
            return;
        }
        String status = processEvent.getStatus();
        Map<String, Object> params = processEvent.getParams();
        String message = params == null ? null : MapUtil.getStr(params, "message");

        if (BusinessStatusEnum.FINISH.getStatus().equals(status)) {
            projectChangeService.finishByWorkflow(changeId, true, message, LoginHelper.getUserId());
            return;
        }
        if (BusinessStatusEnum.BACK.getStatus().equals(status)
            || BusinessStatusEnum.CANCEL.getStatus().equals(status)
            || BusinessStatusEnum.INVALID.getStatus().equals(status)
            || BusinessStatusEnum.TERMINATION.getStatus().equals(status)) {
            projectChangeService.finishByWorkflow(changeId, false, StringUtils.blankToDefault(message, "流程驳回/撤销/终止"), LoginHelper.getUserId());
        }
    }
}
