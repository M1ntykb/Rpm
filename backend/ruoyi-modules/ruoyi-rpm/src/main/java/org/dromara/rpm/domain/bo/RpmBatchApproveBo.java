package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 批量审批请求（终止/变更/状态变更/验收等 id 型申请通用；申报审批以 projectId 为元素）。
 */
@Data
public class RpmBatchApproveBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 申请单 ID 列表（申报审批域为 projectId 列表） */
    @NotEmpty(message = "批量审批的申请单不能为空")
    @Size(max = 100, message = "单次批量审批不能超过 100 条")
    private List<Long> ids;

    /** true=通过 false=驳回 */
    @NotNull(message = "审批结论不能为空")
    private Boolean approved;

    /** 审批意见（驳回时必填，Service 层强制） */
    private String approveRemark;
}
