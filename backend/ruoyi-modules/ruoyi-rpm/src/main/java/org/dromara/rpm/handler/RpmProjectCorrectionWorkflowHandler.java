package org.dromara.rpm.handler;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.event.ProcessEvent;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.bo.RpmProjectCorrectionItemBo;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.IRpmProjectCorrectionService;
import org.dromara.rpm.service.support.RpmDataPermissionIgnores;
import org.dromara.rpm.service.support.RpmWorkflowBusinessKeys;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 由既有申报业务回调在同一从库事务内调用，补正与项目状态一起成功或回滚。 */
@Component
@RequiredArgsConstructor
public class RpmProjectCorrectionWorkflowHandler {
    private final IRpmProjectCorrectionService correctionService;
    private final RpmProjectMapper projectMapper;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void onProcessEvent(ProcessEvent event) {
        if (!("rpm_project_pre_apply".equals(event.getFlowCode()) || "rpm_project_approval".equals(event.getFlowCode()))
            || Boolean.TRUE.equals(event.getSubmit()) || !("back".equals(event.getStatus()) || "finish".equals(event.getStatus()))) {
            return;
        }
        Long projectId = RpmWorkflowBusinessKeys.parseEntityIdOrNull(event.getBusinessId());
        if (projectId == null) {
            return;
        }
        RpmDataPermissionIgnores.ignore("workflow-callback:project-correction", () -> {
            RpmProject project = projectMapper.selectByIdForUpdate(projectId);
            if (project == null || (project.getFlowInstanceId() != null && event.getInstanceId() != null
                && !Objects.equals(project.getFlowInstanceId(), event.getInstanceId()))) {
                return;
            }
            if ("finish".equals(event.getStatus())) {
                correctionService.closeOutstanding(projectId);
                return;
            }
            Map<String, Object> params = event.getParams() == null ? Map.of() : event.getParams();
            Object raw = params.get("rpmCorrectionItems");
            List<RpmProjectCorrectionItemBo> items = raw == null ? List.of()
                : objectMapper.convertValue(raw, new TypeReference<List<RpmProjectCorrectionItemBo>>() { });
            String message = StringUtils.blankToDefault((String) params.get("message"), "申报已退回，请按审批意见补正");
            correctionService.recordReject(project,
                "rpm_project_pre_apply".equals(event.getFlowCode()) ? "PRE_APPLY" : "FORMAL_APPLY", "WORKFLOW",
                "workflow:" + event.getInstanceId() + ":" + params.get("taskId"), event.getInstanceId(),
                String.valueOf(params.getOrDefault("taskNodeCode", event.getNodeCode())), message, items);
        });
    }
}
