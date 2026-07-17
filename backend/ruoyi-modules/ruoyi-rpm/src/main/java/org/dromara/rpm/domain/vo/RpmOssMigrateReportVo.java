package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * OSS 迁移汇总报告。
 */
@Data
public class RpmOssMigrateReportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private int success;

    private int skip;

    private int fail;

    private int wouldMigrate;

    private List<RpmOssMigrateItemVo> items = new ArrayList<>();
}
