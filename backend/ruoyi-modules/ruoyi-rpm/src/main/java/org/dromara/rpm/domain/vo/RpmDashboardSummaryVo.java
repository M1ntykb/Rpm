package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 首页概览汇总
 */
@Data
public class RpmDashboardSummaryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 项目总数 */
    private Long totalProjectCount;

    /** 待审批项目数（立项审批中） */
    private Long pendingApprovalCount;

    /** 在研项目数 */
    private Long inProgressCount;

    /** 本月新增项目数 */
    private Long monthNewCount;

    /** 预算执行总额（元） */
    private BigDecimal budgetExecutionTotalAmount;

    /** 成果总数 */
    private Long achievementCount;

    /** 里程碑总数 */
    private Long milestoneCount;

    /** 已逾期里程碑数（计划日期已过且未完成） */
    private Long overdueMilestoneCount;
}
