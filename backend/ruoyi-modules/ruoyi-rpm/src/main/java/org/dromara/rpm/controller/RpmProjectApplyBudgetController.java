package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.bo.RpmProjectApplyBudgetSaveBo;
import org.dromara.rpm.domain.vo.RpmProjectApplyBudgetVo;
import org.dromara.rpm.service.IRpmProjectApplyBudgetService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 申报阶段经费预算表（项目申报表单与科研经费模块联调）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/applyBudget")
public class RpmProjectApplyBudgetController extends BaseController {

    private final IRpmProjectApplyBudgetService applyBudgetService;

    @SaCheckPermission("rpm:project:query")
    @GetMapping("/{projectId}")
    public R<RpmProjectApplyBudgetVo> getApplyBudget(@NotNull(message = "项目ID不能为空") @PathVariable Long projectId) {
        return R.ok(applyBudgetService.getApplyBudget(projectId));
    }

    @SaCheckPermission("rpm:project:edit")
    @PutMapping("/save")
    public R<Void> saveApplyBudget(@Valid @RequestBody RpmProjectApplyBudgetSaveBo bo) {
        return toAjax(applyBudgetService.saveApplyBudget(bo));
    }

    @Log(title = "申报经费预算表", businessType = BusinessType.EXPORT)
    @SaCheckPermission("rpm:project:export")
    @PostMapping("/export/{projectId}")
    public void exportApplyBudget(
        @NotNull(message = "项目ID不能为空") @PathVariable Long projectId,
        HttpServletResponse response) {
        applyBudgetService.exportApplyBudget(projectId, response);
    }
}
