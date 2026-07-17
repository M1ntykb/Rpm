package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;

/**
 * 经费/成果归集报批申请
 */
@Data
public class RpmProjectCollectionSubmitBo {

    @NotNull(message = "项目不能为空", groups = {AddGroup.class})
    private Long projectId;

    /** BUDGET / ACHIEVEMENT / BOTH */
    @NotBlank(message = "归集类型不能为空", groups = {AddGroup.class})
    private String collectionType;

    private String applyReason;

    /** 可选：已导出的归集 Excel OSS id */
    private Long exportOssId;

    /** 是否发起 Warm-Flow，默认 true */
    private Boolean startWorkflow;
}
