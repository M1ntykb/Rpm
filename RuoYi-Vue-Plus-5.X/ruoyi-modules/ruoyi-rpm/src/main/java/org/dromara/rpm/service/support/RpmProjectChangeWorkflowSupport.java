package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.handler.RpmProjectChangeWorkflowHandler;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 字段变更申请工作流装配支持
 */
@Component
public class RpmProjectChangeWorkflowSupport {

    public StartProcessDTO buildStartProcessDto(RpmProjectChange row, RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(String.valueOf(row.getChangeId()));
        dto.setFlowCode(RpmProjectChangeWorkflowHandler.FLOW_CODE);
        dto.setVariables(buildVariables(row, project));
        return dto;
    }

    private Map<String, Object> buildVariables(RpmProjectChange row, RpmProject project) {
        Map<String, Object> vars = new HashMap<>(12);
        vars.put("ignore", true);
        vars.put("changeId", row.getChangeId());
        vars.put("projectId", row.getProjectId());
        vars.put("projectName", project.getProjectName());
        vars.put("changeTitle", row.getChangeTitle());
        return vars;
    }
}

