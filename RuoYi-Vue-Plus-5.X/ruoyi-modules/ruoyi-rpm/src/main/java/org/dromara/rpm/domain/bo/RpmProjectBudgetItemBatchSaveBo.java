package org.dromara.rpm.domain.bo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 按申报表结构批量保存预算明细
 */
@Data
public class RpmProjectBudgetItemBatchSaveBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "预算主表ID不能为空")
    private Long budgetId;

    @NotEmpty(message = "预算明细不能为空")
    @Valid
    private List<RpmProjectBudgetItemLineBatchBo> items;
}
