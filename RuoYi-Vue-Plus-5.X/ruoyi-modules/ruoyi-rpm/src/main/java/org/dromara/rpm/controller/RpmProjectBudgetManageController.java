package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.excel.utils.ExcelUtil;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionMonthlyExportVo;
import org.dromara.rpm.domain.vo.RpmBudgetManageDashboardVo;
import org.dromara.rpm.service.IRpmProjectBudgetManageService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 经费管理（综合看板接口）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/budgetManage")
public class RpmProjectBudgetManageController extends BaseController {

    private final IRpmProjectBudgetManageService budgetManageService;

    @SaCheckPermission("rpm:budgetManage:query")
    @GetMapping("/dashboard")
    public R<RpmBudgetManageDashboardVo> portfolioDashboard(
        @RequestParam(value = "recentExecMonths", required = false) Integer recentExecMonths) {
        return R.ok(budgetManageService.queryPortfolioDashboard(recentExecMonths));
    }

    @SaCheckPermission("rpm:budgetManage:query")
    @GetMapping("/dashboard/{projectId}")
    public R<RpmBudgetManageDashboardVo> dashboard(
        @NotNull(message = "项目不能为空") @PathVariable Long projectId,
        @RequestParam(value = "recentExecMonths", required = false) Integer recentExecMonths) {
        return R.ok(budgetManageService.queryDashboard(projectId, recentExecMonths));
    }

    @Log(title = "经费管理", businessType = BusinessType.EXPORT)
    @SaCheckPermission("rpm:budgetManage:query")
    @GetMapping("/monthlyExecution/export/{projectId}")
    public void exportMonthlyExecution(
        @NotNull(message = "项目不能为空") @PathVariable Long projectId,
        @RequestParam(value = "recentExecMonths", required = false) Integer recentExecMonths,
        HttpServletResponse response) {
        List<RpmBudgetExecutionMonthlyExportVo> list =
            budgetManageService.buildMonthlyExecutionExport(projectId, recentExecMonths);
        ExcelUtil.exportExcel(list, "经费按月归集", RpmBudgetExecutionMonthlyExportVo.class, response);
    }
}
