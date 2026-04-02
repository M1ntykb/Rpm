package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 首页趋势数据（按月）
 */
@Data
public class RpmDashboardTrendVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 月份标签，例如 2026-03 */
    private String month;

    /** 当月立项（项目创建）数量 */
    private Long projectCount;

    /** 当月预算执行金额 */
    private BigDecimal budgetExecutionAmount;
}
