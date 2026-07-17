package org.dromara.rpm.domain.bo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 保存申报阶段经费预算表
 */
@Data
public class RpmProjectApplyBudgetSaveBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    @NotEmpty(message = "预算明细不能为空")
    @Valid
    private List<RpmProjectApplyBudgetLineSaveBo> items;
}
