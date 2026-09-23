package org.dromara.rpm.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectUpgrade;
import org.dromara.rpm.handler.RpmProjectUpgradeWorkflowHandler;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 升级申报工作流装配
 */
@Component
@RequiredArgsConstructor
public class RpmProjectUpgradeWorkflowSupport {

    private final RpmWorkflowVariableSupport workflowVariableSupport;

    public StartProcessDTO buildStartProcessDto(RpmProjectUpgrade row, RpmProject project) {
        StartProcessDTO dto = new StartProcessDTO();
        dto.setBusinessId(RpmWorkflowBusinessKeys.compose(row.getUpgradeId(), RpmProjectUpgradeWorkflowHandler.FLOW_CODE));
        dto.setFlowCode(RpmProjectUpgradeWorkflowHandler.FLOW_CODE);
        Map<String, Object> vars = new HashMap<>(16);
        vars.put("ignore", true);
        vars.put("upgradeId", row.getUpgradeId());
        vars.put("projectId", row.getProjectId());
        vars.put("projectName", project == null ? null : project.getProjectName());
        vars.put("fromCategory", row.getFromCategory());
        vars.put("toCategory", row.getToCategory());
        Long deptId = row.getUndertakingDeptId() != null ? row.getUndertakingDeptId()
            : (project == null ? null : project.getUndertakingDeptId());
        workflowVariableSupport.putDeptRouteVars(vars, deptId);
        dto.setVariables(vars);
        RpmWorkflowBizExtSupport.apply(dto, project, RpmProjectUpgradeWorkflowHandler.FLOW_CODE);
        return dto;
    }
}
