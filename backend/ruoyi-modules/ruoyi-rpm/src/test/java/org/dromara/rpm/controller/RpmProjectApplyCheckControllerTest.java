package org.dromara.rpm.controller;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectWorkflowCoordinator;
import org.dromara.rpm.service.support.RpmProjectSpecialExtSupport;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.argThat;

@Tag("dev")
@ExtendWith(MockitoExtension.class)
class RpmProjectApplyCheckControllerTest {
    @Mock private IRpmProjectService projectService;
    @Mock private IRpmApplyValidationService validationService;
    @Mock private RpmProjectSpecialExtSupport specialExtSupport;
    @Mock private IRpmProjectWorkflowCoordinator workflowCoordinator;
    @InjectMocks private RpmProjectApplyCheckController controller;

    @Test
    void pendingPreApplyAndConfiguredProblemsAreReturnedTogether() {
        RpmProject project = project("1");
        project.setFlowInstanceId(9L);
        when(projectService.queryForApplyCheck(42L)).thenReturn(project);
        when(validationService.preview(any(), eq("2"))).thenReturn(List.of(
            Map.of("ruleCode", "TARGET", "fieldCode", "expectedTarget", "message", "补充指标"),
            Map.of("ruleCode", "MATERIAL", "fieldCode", "material:TASK_BOOK", "message", "补充任务书")));

        var issues = controller.preview(42L, "2").getData();

        assertEquals(3, issues.size());
        assertEquals("PRE_APPLY_PENDING", issues.get(2).get("ruleCode"));
        verify(validationService).preview(argThat(p -> "000123".equals(p.getTenantId())), eq("2"));
        verifyNoInteractions(workflowCoordinator);
    }

    @Test
    void inaccessibleProjectCannotReadRulesOrMaterials() {
        when(projectService.queryForApplyCheck(42L)).thenThrow(new ServiceException("项目不可访问"));
        assertThrows(ServiceException.class, () -> controller.preview(42L, "1"));
        verifyNoInteractions(validationService, specialExtSupport, workflowCoordinator);
    }

    @Test
    void specialProjectMissingDataDoesNotHideOtherProblems() {
        RpmProject project = project("0");
        project.setProjectKind("OPEN_TOPIC");
        when(projectService.queryForApplyCheck(42L)).thenReturn(project);
        when(validationService.preview(any(), eq("1"))).thenReturn(List.of(
            Map.of("ruleCode", "PLAN", "fieldCode", "planId", "message", "请关联计划")));
        doThrow(new ServiceException("请补充开放课题年度及指南"))
            .when(specialExtSupport).assertRequiredOnSubmit(42L, "OPEN_TOPIC");

        var issues = controller.preview(42L, "1").getData();

        assertEquals(2, issues.size());
        assertEquals("specialExt", issues.get(1).get("fieldCode"));
    }

    private RpmProject project(String status) {
        RpmProject project = new RpmProject();
        project.setProjectId(42L);
        project.setTenantId("000123");
        project.setApplyStatus(status);
        return project;
    }
}
