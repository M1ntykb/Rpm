package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectTerminate;
import org.dromara.rpm.handler.RpmProjectTerminateWorkflowHandler;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 项目终止申请工作流装配支持
 */
@Component
public class RpmProjectTerminateWorkflowSupport {

    public StartProcessDTO buildStartProcessDto(RpmProjectTerminate row, RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(String.valueOf(row.getTerminateId()));
        dto.setFlowCode(RpmProjectTerminateWorkflowHandler.FLOW_CODE);
        dto.setVariables(buildVariables(row, project));
        return dto;
    }

    private Map<String, Object> buildVariables(RpmProjectTerminate row, RpmProject project) {
        Map<String, Object> vars = new HashMap<>(8);
        vars.put("ignore", true);
        vars.put("terminateId", row.getTerminateId());
        vars.put("projectId", row.getProjectId());
        vars.put("projectName", project.getProjectName());
        return vars;
    }
}
