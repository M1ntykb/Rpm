package org.dromara.rpm.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.handler.RpmProjectAcceptanceWorkflowHandler;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 验收评审申请工作流装配支持
 */
@Component
@RequiredArgsConstructor
public class RpmProjectAcceptanceWorkflowSupport {

    private final RpmWorkflowVariableSupport workflowVariableSupport;

    public StartProcessDTO buildStartProcessDto(RpmProjectAcceptance row, RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(RpmWorkflowBusinessKeys.compose(row.getAcceptanceId(), RpmProjectAcceptanceWorkflowHandler.FLOW_CODE));
        dto.setFlowCode(RpmProjectAcceptanceWorkflowHandler.FLOW_CODE);
        dto.setVariables(buildVariables(row, project));
        RpmWorkflowBizExtSupport.apply(dto, project, RpmProjectAcceptanceWorkflowHandler.FLOW_CODE);
        return dto;
    }

    private Map<String, Object> buildVariables(RpmProjectAcceptance row, RpmProject project) {
        Map<String, Object> vars = new HashMap<>(12);
        vars.put("ignore", true);
        vars.put("acceptanceId", row.getAcceptanceId());
        vars.put("projectId", row.getProjectId());
        vars.put("projectName", project.getProjectName());
        Long deptId = row.getUndertakingDeptId() != null ? row.getUndertakingDeptId()
            : (project == null ? null : project.getUndertakingDeptId());
        workflowVariableSupport.putDeptRouteVars(vars, deptId);
        return vars;
    }
}
