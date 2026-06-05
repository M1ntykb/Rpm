package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 项目终止审批 BO
 */
@Data
public class RpmProjectTerminateApproveBo {

    @NotNull(message = "主键不能为空")
    private Long terminateId;

    @NotNull(message = "审批结论不能为空")
    private Boolean approved;

    private String approveRemark;
}
