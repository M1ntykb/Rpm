package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.rpm.domain.RpmProject;
import org.dromara.rpm.service.IRpmApplyValidationService;
import org.dromara.rpm.service.IRpmProjectService;
import org.dromara.rpm.service.IRpmProjectWorkflowCoordinator;
import org.dromara.rpm.service.support.RpmProjectSpecialExtSupport;
import org.dromara.common.core.exception.ServiceException;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;

/** 申请人只读预检，不推进状态或增加提交轮次。 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/rpm/project/applyCheck")
public class RpmProjectApplyCheckController {
    private final IRpmProjectService projectService;
    private final IRpmApplyValidationService validationService;
    private final RpmProjectSpecialExtSupport specialExtSupport;
    private final IRpmProjectWorkflowCoordinator workflowCoordinator;

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/{projectId}")
    public R<List<Map<String, String>>> preview(@NotNull @PathVariable Long projectId,
                                               @RequestParam String stage) {
        RpmProject project = projectService.queryForApplyCheck(projectId);
        List<Map<String, String>> issues = new ArrayList<>(validationService.preview(project, stage));
        if ("1".equals(stage) && !"0".equals(project.getApplyStatus())) {
            issues.add(Map.of("ruleCode", "APPLY_STATUS", "fieldCode", "", "message", "当前项目不是可提交预申报的草稿"));
        }
        if ("2".equals(stage)) {
            if (!"1".equals(project.getApplyStatus())) {
                issues.add(Map.of("ruleCode", "APPLY_STATUS", "fieldCode", "", "message", "请先完成预申报阶段"));
            } else if (project.getFlowInstanceId() != null || workflowCoordinator.hasUnresolvedProjectCommand(projectId)) {
                issues.add(Map.of("ruleCode", "PRE_APPLY_PENDING", "fieldCode", "", "message", "预申报流程仍在处理中，请先等待审批办结"));
            }
        }
        try {
            specialExtSupport.assertRequiredOnSubmit(projectId, project.getProjectKind());
        } catch (ServiceException ex) {
            issues.add(Map.of("ruleCode", "SPECIAL_EXT", "fieldCode", "specialExt", "message", ex.getMessage()));
        }
        return R.ok(issues);
    }
}
