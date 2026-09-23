package org.dromara.rpm.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.handler.RpmCollectionSubmitWorkflowHandler;
import org.dromara.rpm.handler.RpmProjectChangeWorkflowHandler;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 字段变更申请工作流装配支持
 */
@Component
@RequiredArgsConstructor
public class RpmProjectChangeWorkflowSupport {

    private final RpmWorkflowVariableSupport workflowVariableSupport;

    public StartProcessDTO buildStartProcessDto(RpmProjectChange row, RpmProject project) {
        return buildStartProcessDto(row, project, RpmProjectChangeWorkflowHandler.FLOW_CODE);
    }

    public StartProcessDTO buildCollectionStartProcessDto(RpmProjectChange row, RpmProject project) {
        return buildStartProcessDto(row, project, RpmCollectionSubmitWorkflowHandler.FLOW_CODE);
    }

    private StartProcessDTO buildStartProcessDto(RpmProjectChange row, RpmProject project, String flowCode) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(RpmWorkflowBusinessKeys.compose(row.getChangeId(), flowCode));
        dto.setFlowCode(flowCode);
        dto.setVariables(buildVariables(row, project));
        RpmWorkflowBizExtSupport.apply(dto, project, flowCode, row.getChangeTitle());
        return dto;
    }

    private Map<String, Object> buildVariables(RpmProjectChange row, RpmProject project) {
        Map<String, Object> vars = new HashMap<>(16);
        vars.put("ignore", true);
        vars.put("changeId", row.getChangeId());
        vars.put("projectId", row.getProjectId());
        vars.put("projectName", project.getProjectName());
        vars.put("changeTitle", row.getChangeTitle());
        Long deptId = row.getUndertakingDeptId() != null ? row.getUndertakingDeptId()
            : (project == null ? null : project.getUndertakingDeptId());
        workflowVariableSupport.putDeptRouteVars(vars, deptId);
        return vars;
    }
}
