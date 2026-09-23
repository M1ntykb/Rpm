package org.dromara.rpm.service.support;

import org.dromara.common.core.domain.dto.StartProcessDTO;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.handler.RpmProjectChangeWorkflowHandler;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectChangeWorkflowSupportTest {

    @Mock
    private RpmWorkflowVariableSupport workflowVariableSupport;

    @InjectMocks
    private RpmProjectChangeWorkflowSupport support;

    @Test
    void buildStartProcessDto_fillsBizExt() {
        RpmProject project = new RpmProject();
        project.setProjectId(10L);
        project.setProjectNo("P-10");
        project.setProjectName("示例项目");
        RpmProjectChange row = new RpmProjectChange();
        row.setChangeId(77L);
        row.setChangeTitle("负责人变更");
        StartProcessDTO dto = support.buildStartProcessDto(row, project);
        assertEquals(RpmProjectChangeWorkflowHandler.FLOW_CODE, dto.getFlowCode());
        assertNotNull(dto.getBizExt().getBusinessTitle());
        assertTrue(dto.getBizExt().getBusinessTitle().contains("示例项目"));
        assertTrue(dto.getBizExt().getBusinessTitle().contains("负责人变更"));
        assertEquals("P-10", dto.getBizExt().getBusinessCode());
        assertEquals(Boolean.TRUE, dto.getVariables().get("ignore"));
    }
}
