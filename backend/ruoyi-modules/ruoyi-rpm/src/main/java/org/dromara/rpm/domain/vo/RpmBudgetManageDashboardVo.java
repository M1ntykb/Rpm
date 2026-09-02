package org.dromara.rpm.domain.vo;

import lombok.Data;
import java.util.List;

import java.io.Serial;
import java.io.Serializable;

/**
 * 经费管理综合看板（总览 + 版本快照 + 统计）
 */
@Data
public class RpmBudgetManageDashboardVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 与单项目预算总览口径一致 */
    private RpmBudgetOverviewVo overview;

    /** 按版本号倒序，默认最近 10 条 */
    private List<RpmProjectBudgetVo> recentBudgets;

    /** 该项目下预算版本总数 */
    private long budgetVersionCount;

    /** 预算执行记录条数 */
    private long executionRecordCount;

    /** 当前总览选用版本对应的明细行数（无版本时为 0） */
    private long currentVersionItemCount;

    /** 预算执行按月汇总（用于“按月上归集”口径展示） */
    private List<RpmBudgetExecutionMonthlyVo> monthlyExecutionSummaries;

    /** 按科目分组的执行进度（业务优化 5.1：进度条数据源；基于总览选用版本） */
    private List<SubjectExecutionRow> subjectExecutions;

    @Data
    public static class SubjectExecutionRow implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;

        private String subjectCode;

        private String subjectName;

        /** 科目预算额（元） */
        private java.math.BigDecimal budgetAmount;

        /** 科目已执行（元） */
        private java.math.BigDecimal executedAmount;

        /** 执行率 0-100（可超 100 表示超支） */
        private java.math.BigDecimal ratePercent;
    }
}
