package org.dromara.rpm.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 从 OSS 申报附件识别申报表内容
 */
@Data
public class RpmApplyFormParseBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "OSS 文件 ID 不能为空")
    private Long ossId;
}
