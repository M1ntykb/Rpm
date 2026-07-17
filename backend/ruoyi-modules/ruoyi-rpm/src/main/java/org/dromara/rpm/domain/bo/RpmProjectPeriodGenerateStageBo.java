package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 阶段报告自动生成请求
 */
@Data
public class RpmProjectPeriodGenerateStageBo {

    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    @NotBlank(message = "阶段名称不能为空")
    private String phaseName;

    /** 汇总归属自然月 YYYY-MM */
    @NotBlank(message = "归属年月不能为空")
    private String bizYearMonth;
}
