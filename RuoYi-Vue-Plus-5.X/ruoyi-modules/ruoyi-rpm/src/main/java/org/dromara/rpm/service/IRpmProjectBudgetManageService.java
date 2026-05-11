package org.dromara.rpm.service;

import org.dromara.rpm.domain.vo.RpmBudgetExecutionMonthlyExportVo;
import org.dromara.rpm.domain.vo.RpmBudgetManageDashboardVo;

import java.util.List;

/**
 * 经费管理（综合看板）服务
 */
public interface IRpmProjectBudgetManageService {

    /**
     * 权限内在研模块可读项目范围：跨项目经费计数、近期预算版本、按月执行汇总。
     */
    RpmBudgetManageDashboardVo queryPortfolioDashboard(Integer recentExecMonths);

    /**
     * 单项目经费管理看板：总览、近期版本、计数类指标。
     * 读权限与预算总览一致：在研或已完结/结题归档均可查。
     */
    RpmBudgetManageDashboardVo queryDashboard(Long projectId, Integer recentExecMonths);

    /**
     * 经费管理按月归集导出数据（近 N 个月）。
     */
    List<RpmBudgetExecutionMonthlyExportVo> buildMonthlyExecutionExport(Long projectId, Integer recentExecMonths);
}
