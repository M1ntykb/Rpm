package org.dromara.rpm.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.mybatis.core.domain.BaseEntity;
import org.dromara.rpm.domain.RpmProjectTerminate;

/**
 * 项目终止申请 BO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = RpmProjectTerminate.class, reverseConvertGenerate = false)
public class RpmProjectTerminateBo extends BaseEntity {

    @NotNull(message = "项目不能为空", groups = {AddGroup.class})
    private Long projectId;

    private String applyReason;

    private Boolean startWorkflow;

    /** 兼容里程碑页旧接口 body.remark */
    public void setRemark(String remark) {
        this.applyReason = remark;
    }
}
