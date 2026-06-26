package org.dromara.system.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * OSS 预览临时令牌载荷
 */
@Data
public class OssPreviewTokenPayload implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long ossId;

    private String tenantId;

}
