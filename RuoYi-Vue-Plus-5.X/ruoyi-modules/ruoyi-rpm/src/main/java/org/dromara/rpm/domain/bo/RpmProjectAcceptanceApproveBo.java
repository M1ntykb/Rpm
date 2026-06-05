package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 验收评审审批 BO
 */
@Data
public class RpmProjectAcceptanceApproveBo {

    @NotNull(message = "申请主键不能为空")
    private Long acceptanceId;

    /** true 通过 false 驳回 */
    @NotNull(message = "审批结论不能为空")
    private Boolean approved;

    private String approveRemark;
}
