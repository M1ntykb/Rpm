package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

@Data
public class RpmProjectApplyBudgetLineSaveBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "预算科目编码不能为空")
    private String subjectCode;

    @NotBlank(message = "预算科目名称不能为空")
    private String subjectName;

    @NotNull(message = "预算金额不能为空")
    private BigDecimal amount;

    private Integer sortOrder;

    private String remark;
}
