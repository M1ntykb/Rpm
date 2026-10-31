package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** 一次退回中需要修改的具体范围。 */
@Data
public class RpmProjectCorrectionItemBo {
    @NotBlank
    @Pattern(regexp = "FIELD|MATERIAL|MEMBERS|BUDGET")
    private String targetType;
    @NotBlank
    @Size(max = 100)
    private String targetCode;
    @NotBlank
    @Size(max = 500)
    private String instruction;
}
