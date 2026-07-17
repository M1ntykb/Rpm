package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 申报阶段经费预算表行（与 rpm_project_budget_item 对应，持久化后会有 itemId）
 */
@Data
public class RpmProjectApplyBudgetLineVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long itemId;

    private String subjectCode;

    private String subjectName;

    private BigDecimal amount;

    private Integer sortOrder;

    private String remark;
}
