package org.dromara.rpm.service.support;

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
public class RpmProjectStatusRequestWorkflowSupport {

    public StartProcessDTO buildStartProcessDto(RpmProjectStatusRequest row, RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(String.valueOf(row.getRequestId()));
        dto.setFlowCode(RpmProjectStatusRequestWorkflowHandler.FLOW_CODE);
        dto.setVariables(buildVariables(row, project));
        return dto;
    }

    private Map<String, Object> buildVariables(RpmProjectStatusRequest row, RpmProject project) {
        Map<String, Object> vars = new HashMap<>(12);
        vars.put("ignore", true);
        vars.put("requestId", row.getRequestId());
        vars.put("projectId", row.getProjectId());
        vars.put("projectName", project.getProjectName());
        vars.put("fromProjectStatus", row.getFromProjectStatus());
        vars.put("toProjectStatus", row.getToProjectStatus());
        return vars;
    }
}

