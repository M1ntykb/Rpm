package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * OSS 迁移单条明细。
 */
@Data
public class RpmOssMigrateItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long ossId;

    private String oldKey;

    private String newKey;

    private RpmOssMigrateStatus status;

    private String message;
}
