package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 预算执行按月汇总视图（用于看板按月上归集口径）
 */
@Data
public class RpmBudgetExecutionMonthlyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** YYYY-MM */
    private String bizYearMonth;

    /** 该月发生金额合计（元） */
    private BigDecimal executedAmount;

    /** 截止该月累计执行额（元） */
    private BigDecimal cumulativeExecutedAmount;

    /** 截止该月当年累计执行额（元） */
    private BigDecimal yearCumulativeExecutedAmount;
}

