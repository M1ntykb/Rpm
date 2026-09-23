package org.dromara.rpm.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.handler.RpmProjectStatusRequestWorkflowHandler;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 状态变更申请工作流装配支持
 */
@Component
@RequiredArgsConstructor
public class RpmProjectStatusRequestWorkflowSupport {

    private final RpmWorkflowVariableSupport workflowVariableSupport;

    public StartProcessDTO buildStartProcessDto(RpmProjectStatusRequest row, RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(RpmWorkflowBusinessKeys.compose(row.getRequestId(), RpmProjectStatusRequestWorkflowHandler.FLOW_CODE));
        dto.setFlowCode(RpmProjectStatusRequestWorkflowHandler.FLOW_CODE);
        dto.setVariables(buildVariables(row, project));
        RpmWorkflowBizExtSupport.apply(dto, project, RpmProjectStatusRequestWorkflowHandler.FLOW_CODE);
        return dto;
    }

    private Map<String, Object> buildVariables(RpmProjectStatusRequest row, RpmProject project) {
        Map<String, Object> vars = new HashMap<>(16);
        vars.put("ignore", true);
        vars.put("requestId", row.getRequestId());
        vars.put("projectId", row.getProjectId());
        vars.put("projectName", project.getProjectName());
        vars.put("fromProjectStatus", row.getFromProjectStatus());
        vars.put("toProjectStatus", row.getToProjectStatus());
        Long deptId = row.getUndertakingDeptId() != null ? row.getUndertakingDeptId()
            : (project == null ? null : project.getUndertakingDeptId());
        workflowVariableSupport.putDeptRouteVars(vars, deptId);
        return vars;
    }
}
