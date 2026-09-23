package org.dromara.rpm.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.handler.RpmProjectClosureWorkflowHandler;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 结题完结申请工作流装配
 */
@Component
@RequiredArgsConstructor
public class RpmProjectClosureWorkflowSupport {

    private final RpmWorkflowVariableSupport workflowVariableSupport;

    public StartProcessDTO buildStartProcessDto(RpmProjectClosureRequest row, RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(RpmWorkflowBusinessKeys.compose(row.getRequestId(), RpmProjectClosureWorkflowHandler.FLOW_CODE));
        dto.setFlowCode(RpmProjectClosureWorkflowHandler.FLOW_CODE);
        dto.setVariables(buildVariables(row, project));
        RpmWorkflowBizExtSupport.apply(dto, project, RpmProjectClosureWorkflowHandler.FLOW_CODE);
        return dto;
    }

    private Map<String, Object> buildVariables(RpmProjectClosureRequest row, RpmProject project) {
        Map<String, Object> vars = new HashMap<>(12);
        vars.put("ignore", true);
        vars.put("requestId", row.getRequestId());
        vars.put("projectId", row.getProjectId());
        vars.put("projectName", project == null ? null : project.getProjectName());
        Long deptId = row.getUndertakingDeptId() != null ? row.getUndertakingDeptId()
            : (project == null ? null : project.getUndertakingDeptId());
        workflowVariableSupport.putDeptRouteVars(vars, deptId);
        return vars;
    }
}
