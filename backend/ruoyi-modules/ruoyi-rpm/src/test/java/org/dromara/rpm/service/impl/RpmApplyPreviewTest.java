package org.dromara.rpm.service.impl;

import org.dromara.rpm.domain.RpmApplyRule;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.mapper.RpmApplyPlanMapper;
import org.dromara.rpm.mapper.RpmApplyRuleMapper;
import org.dromara.rpm.mapper.RpmApplyValidateLogMapper;
import org.dromara.rpm.mapper.RpmProjectApplyMapper;
import org.dromara.rpm.mapper.RpmProjectMapper;
import org.dromara.rpm.service.support.RpmApplyMaterialSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmApplyPreviewTest {
    @Mock private RpmProjectApplyMapper projectApplyMapper;
    @Mock private RpmApplyPlanMapper applyPlanMapper;
    @Mock private RpmApplyRuleMapper applyRuleMapper;
    @Mock private RpmApplyValidateLogMapper validateLogMapper;
    @Mock private RpmProjectMapper projectMapper;
    @Mock private RpmApplyMaterialSupport materialSupport;
    @InjectMocks private RpmApplyValidationServiceImpl service;

    @Test
    void previewReturnsAllIssuesWithoutWritingLogsOrSubmissionCounters() {
        RpmProject project = new RpmProject();
        project.setProjectId(1L);
        project.setTenantId("000000");
        RpmApplyRule field = new RpmApplyRule();
        field.setRuleCode("NAME");
        field.setFieldCode("project_name");
        field.setCheckType("REQUIRED");
        field.setErrorMessage("请填写项目名称");
        RpmApplyRule material = new RpmApplyRule();
        material.setRuleCode("MIDTERM");
        material.setFieldCode("project_material");
        material.setCheckType("MATERIAL_REQUIRED");
        material.setCheckExpr("MID_TERM_REPORT");
        material.setErrorMessage("请补充阶段材料");
        when(applyRuleMapper.selectList(any())).thenReturn(List.of(field, material));
        when(materialSupport.formalFailures(project)).thenReturn(List.of(Map.of(
            "ruleCode", "MATERIAL_TASK_BOOK", "fieldCode", "material:TASK_BOOK", "message", "缺少任务书")));

        List<Map<String, String>> issues = service.preview(project, "2");

        assertEquals(4, issues.size());
        assertEquals("material:MID_TERM_REPORT", issues.get(2).get("fieldCode"));
        assertEquals("material:TASK_BOOK", issues.get(3).get("fieldCode"));
        verifyNoInteractions(validateLogMapper, projectMapper);
    }

    @Test
    void previewRejectsUnknownStageBeforeReadingData() {
        assertThrows(org.dromara.common.core.exception.ServiceException.class,
            () -> service.preview(new RpmProject(), "3"));
        verifyNoInteractions(projectApplyMapper, applyRuleMapper, materialSupport);
    }
}
