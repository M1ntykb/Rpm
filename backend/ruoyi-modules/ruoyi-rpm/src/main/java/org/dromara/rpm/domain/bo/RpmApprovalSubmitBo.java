package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 审批提交参数
 */
@Data
public class RpmApprovalSubmitBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "项目ID不能为空")
    private Long projectId;

    /**
     * PASS / REJECT
     */
    @NotBlank(message = "审批结果不能为空")
    private String approveResult;

    private String unitOpinion;

    private String committeeOpinion;

    private String committeeDirectorOpinion;

    private String remark;
}
