package org.dromara.rpm.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionMonthlyVo;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionMonthlyExportVo;
import org.dromara.rpm.domain.vo.RpmBudgetManageDashboardVo;
import org.dromara.rpm.domain.vo.RpmBudgetOverviewVo;
import org.dromara.rpm.domain.vo.RpmProjectBudgetVo;
import org.dromara.rpm.mapper.RpmBudgetExecutionMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetItemMapper;
import org.dromara.rpm.mapper.RpmProjectBudgetMapper;
import org.dromara.rpm.service.IRpmProjectBudgetManageService;
import org.dromara.rpm.service.IRpmProjectBudgetService;
import org.dromara.rpm.service.IRpmProjectService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 经费管理看板
 */
@RequiredArgsConstructor
@Service
@DS("slave")
public class RpmProjectBudgetManageServiceImpl implements IRpmProjectBudgetManageService {

    private static final int RECENT_BUDGET_LIMIT = 10;
    private static final int DEFAULT_RECENT_EXEC_MONTH_LIMIT = 12;
    private static final int MIN_RECENT_EXEC_MONTH_LIMIT = 1;
    private static final int MAX_RECENT_EXEC_MONTH_LIMIT = 36;
    private static final DateTimeFormatter YM_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final IRpmProjectBudgetService budgetService;
    private final IRpmProjectService projectService;
    private final RpmProjectBudgetMapper budgetMapper;
    private final RpmBudgetExecutionMapper executionMapper;
    private final RpmProjectBudgetItemMapper budgetItemMapper;

    @Override
    public RpmBudgetManageDashboardVo queryDashboard(Long projectId, Integer recentExecMonths) {
        projectService.ensureInProgressOrCompleted(projectId);
        RpmBudgetOverviewVo overview = budgetService.queryOverviewByProjectId(projectId);

        LambdaQueryWrapper<RpmProjectBudget> recentLqw = Wrappers.<RpmProjectBudget>lambdaQuery()
            .eq(RpmProjectBudget::getProjectId, projectId)
            .orderByDesc(RpmProjectBudget::getVersionNo)
            .orderByDesc(RpmProjectBudget::getBudgetId)
            .last("limit " + RECENT_BUDGET_LIMIT);
        List<RpmProjectBudgetVo> recent = budgetMapper.selectVoList(recentLqw);

        long versionCount = budgetMapper.selectCount(
            Wrappers.<RpmProjectBudget>lambdaQuery().eq(RpmProjectBudget::getProjectId, projectId));
        long execCount = executionMapper.selectCount(
            Wrappers.<RpmBudgetExecution>lambdaQuery().eq(RpmBudgetExecution::getProjectId, projectId));

        long itemCount = 0L;
        if (overview.getBudgetId() != null) {
            itemCount = budgetItemMapper.selectCount(
                Wrappers.<RpmProjectBudgetItem>lambdaQuery()
                    .eq(RpmProjectBudgetItem::getBudgetId, overview.getBudgetId()));
        }

        RpmBudgetManageDashboardVo vo = new RpmBudgetManageDashboardVo();
        vo.setOverview(overview);
        vo.setRecentBudgets(recent);
        vo.setBudgetVersionCount(versionCount);
        vo.setExecutionRecordCount(execCount);
        vo.setCurrentVersionItemCount(itemCount);
        int monthWindow = normalizeRecentExecMonths(recentExecMonths);
        vo.setMonthlyExecutionSummaries(buildMonthlyExecutionSummaries(projectId, monthWindow));
        return vo;
    }

    @Override
    public List<RpmBudgetExecutionMonthlyExportVo> buildMonthlyExecutionExport(Long projectId, Integer recentExecMonths) {
        projectService.ensureInProgressOrCompleted(projectId);
        int monthWindow = normalizeRecentExecMonths(recentExecMonths);
        List<RpmBudgetExecutionMonthlyVo> monthlyRows = buildMonthlyExecutionSummaries(projectId, monthWindow);
        List<RpmBudgetExecutionMonthlyExportVo> exportRows = new ArrayList<>(monthlyRows.size());
        for (RpmBudgetExecutionMonthlyVo row : monthlyRows) {
            RpmBudgetExecutionMonthlyExportVo out = new RpmBudgetExecutionMonthlyExportVo();
            out.setProjectId(projectId);
            out.setBizYearMonth(row.getBizYearMonth());
            out.setExecutedAmount(row.getExecutedAmount());
            out.setCumulativeExecutedAmount(row.getCumulativeExecutedAmount());
            out.setYearCumulativeExecutedAmount(row.getYearCumulativeExecutedAmount());
            exportRows.add(out);
        }
        return exportRows;
    }

    /**
     * 按发生日期（occurDate）做近 N 个月汇总：
     * - 输出每个月一行（即使当月执行额为 0 也会补齐）
     * - 字段用于对齐设计图“按月上归集”口径
     */
    private List<RpmBudgetExecutionMonthlyVo> buildMonthlyExecutionSummaries(Long projectId, int recentMonths) {
        LocalDate now = LocalDate.now(ZoneId.systemDefault());
        YearMonth endYm = YearMonth.from(now);
        YearMonth startYm = endYm.minusMonths(recentMonths - 1L);

        LocalDate startDate = startYm.atDay(1);
        LocalDate endDateExclusive = endYm.plusMonths(1).atDay(1);

        // 使用 Date 让 MyBatis-Plus 生成更兼容的 JDBC 参数
        Date startDateD = Date.from(startDate.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date endDateExclusiveD = Date.from(endDateExclusive.atStartOfDay(ZoneId.systemDefault()).toInstant());

        QueryWrapper<RpmBudgetExecution> qw = Wrappers.query();
        qw.select(
                "DATE_FORMAT(occur_date,'%Y-%m') as biz_year_month",
                "COALESCE(SUM(amount),0) as executed_amount"
            )
            .eq("project_id", projectId)
            .ge("occur_date", startDateD)
            .lt("occur_date", endDateExclusiveD)
            .groupBy("DATE_FORMAT(occur_date,'%Y-%m')");

        List<Map<String, Object>> maps = executionMapper.selectMaps(qw);
        Map<String, BigDecimal> byYm = new HashMap<>(recentMonths * 2);
        for (Map<String, Object> m : maps) {
            Object ymObj = m.get("biz_year_month");
            Object amtObj = m.get("executed_amount");
            if (ymObj == null) {
                continue;
            }
            String ym = ymObj.toString();
            BigDecimal amt = amtObj == null ? BigDecimal.ZERO : new BigDecimal(amtObj.toString());
            byYm.put(ym, amt);
        }

        List<RpmBudgetExecutionMonthlyVo> res = new ArrayList<>(recentMonths);
        YearMonth cur = startYm;
        BigDecimal cumulative = BigDecimal.ZERO;
        int currentYear = -1;
        BigDecimal yearCumulative = BigDecimal.ZERO;
        for (int i = 0; i < recentMonths; i++) {
            String ym = cur.format(YM_FMT);
            BigDecimal monthAmount = byYm.getOrDefault(ym, BigDecimal.ZERO);
            cumulative = cumulative.add(monthAmount);
            if (cur.getYear() != currentYear) {
                currentYear = cur.getYear();
                yearCumulative = BigDecimal.ZERO;
            }
            yearCumulative = yearCumulative.add(monthAmount);
            RpmBudgetExecutionMonthlyVo item = new RpmBudgetExecutionMonthlyVo();
            item.setBizYearMonth(ym);
            item.setExecutedAmount(monthAmount);
            item.setCumulativeExecutedAmount(cumulative);
            item.setYearCumulativeExecutedAmount(yearCumulative);
            res.add(item);
            cur = cur.plusMonths(1);
        }
        return res;
    }

    private int normalizeRecentExecMonths(Integer recentExecMonths) {
        if (recentExecMonths == null) {
            return DEFAULT_RECENT_EXEC_MONTH_LIMIT;
        }
        if (recentExecMonths < MIN_RECENT_EXEC_MONTH_LIMIT) {
            return MIN_RECENT_EXEC_MONTH_LIMIT;
        }
        return Math.min(recentExecMonths, MAX_RECENT_EXEC_MONTH_LIMIT);
    }
}
