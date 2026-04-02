package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 项目管理详情聚合概览
 */
@Data
public class RpmProjectManageOverviewVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    private Long milestoneCount;

    private Long milestoneCompletedCount;

    private Long budgetExecutionCount;

    private BigDecimal budgetExecutionTotalAmount;

    private Long achievementCount;
}
