package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/** 预填报告只读请求，不创建记录。 */
@Data
public class RpmProjectReportPreviewBo {
    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    @NotBlank(message = "阶段名称不能为空")
    private String phaseName;

    @NotBlank(message = "报告开始月份不能为空")
    private String reportFrom;

    @NotBlank(message = "报告结束月份不能为空")
    private String reportTo;
}
