package org.dromara.rpm.service.support;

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
public class RpmProjectAcceptanceWorkflowSupport {

    public StartProcessDTO buildStartProcessDto(RpmProjectAcceptance row, RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(String.valueOf(row.getAcceptanceId()));
        dto.setFlowCode(RpmProjectAcceptanceWorkflowHandler.FLOW_CODE);
        dto.setVariables(buildVariables(row, project));
        return dto;
    }

    private Map<String, Object> buildVariables(RpmProjectAcceptance row, RpmProject project) {
        Map<String, Object> vars = new HashMap<>(8);
        vars.put("ignore", true);
        vars.put("acceptanceId", row.getAcceptanceId());
        vars.put("projectId", row.getProjectId());
        vars.put("projectName", project.getProjectName());
        return vars;
    }
}
