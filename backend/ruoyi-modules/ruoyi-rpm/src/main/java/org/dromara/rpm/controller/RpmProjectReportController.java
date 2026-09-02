package org.dromara.rpm.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.rpm.service.IRpmProjectReportService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 项目综合报告导出（业务优化 5.7）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/rpm/project/report")
public class RpmProjectReportController extends BaseController {

    private final IRpmProjectReportService reportService;

    /**
     * 一键导出项目综合报告（多 sheet Excel）
     */
    @SaCheckPermission("rpm:project:export")
    @Log(title = "项目综合报告导出", businessType = BusinessType.EXPORT)
    @PostMapping("/export/{projectId}")
    public void exportComprehensive(@NotNull(message = "项目ID不能为空") @PathVariable Long projectId,
                                    HttpServletResponse response) {
        reportService.exportComprehensiveReport(projectId, response);
    }
}
