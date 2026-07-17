package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 状态变更审批 BO
 */
@Data
public class RpmProjectStatusRequestApproveBo {

    @NotNull(message = "申请主键不能为空")
    private Long requestId;

    /** true 通过 false 驳回 */
    @NotNull(message = "审批结论不能为空")
    private Boolean approved;

    private String approveRemark;
}
