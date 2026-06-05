package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProjectAcceptance;

/**
 * 项目验收评审申请 BO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProjectAcceptance.class, reverseConvertGenerate = false)
public class RpmProjectAcceptanceBo extends BaseEntity {

    @NotNull(message = "项目不能为空", groups = {AddGroup.class})
    private Long projectId;

    @NotBlank(message = "申请说明不能为空", groups = {AddGroup.class})
    private String applyReason;

    private String attachmentOssIds;

    /**
     * 是否在提交后自动发起工作流（默认 true）。为 false 时仅写 SUBMITTED，可走 PUT /approve 人工审批（无流程实例时）。
     */
    private Boolean startWorkflow;
}
