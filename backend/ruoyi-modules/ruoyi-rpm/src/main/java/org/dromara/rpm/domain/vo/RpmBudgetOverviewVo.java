package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 项目经费预算总览（主表+明细汇总+执行对比）
 */
@Data
public class RpmBudgetOverviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    private Long budgetId;

    private String budgetName;

    private Integer versionNo;

    /** 0草稿 1已提交 2已锁定 3已变更作废 */
    private String budgetStatus;

    private BigDecimal budgetTotalAmount;

    /** 当前版本明细金额合计 */
    private BigDecimal itemAmountSum;

    /** 项目下全部预算执行合计 */
    private BigDecimal executedAmount;

    /** 执行额 / 预算总额，百分比 0–100 */
    private BigDecimal executionRatePercent;
}
