package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 申报阶段经费预算表（主表+明细），用于项目申报表单与科研经费模块联调
 */
@Data
public class RpmProjectApplyBudgetVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long projectId;

    private Long budgetId;

    private String budgetName;

    private Integer versionNo;

    private String budgetStatus;

    private BigDecimal totalAmount;

    /**
     * 是否允许编辑（进入正式申报后只读）
     */
    private Boolean editable;

    private List<RpmProjectApplyBudgetLineVo> items = new ArrayList<>();
}
