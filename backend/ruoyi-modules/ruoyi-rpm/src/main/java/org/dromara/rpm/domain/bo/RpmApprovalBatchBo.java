package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 申报审批批量操作参数（项目 ID 列表 + 统一结论/理由）。
 */
@Data
public class RpmApprovalBatchBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "批量审批的项目不能为空")
    @Size(max = 100, message = "单次批量审批不能超过 100 条")
    private List<Long> projectIds;

    /**
     * PASS / REJECT
     */
    @NotBlank(message = "审批结果不能为空")
    private String approveResult;

    /** 审批备注（REJECT 时必填，Service 层强制） */
    private String remark;
}
