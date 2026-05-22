package org.dromara.rpm.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 工时报表（含汇总与分页行）
 */
@Data
public class RpmProjectTimesheetReportVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private List<RpmProjectTimesheetRowVo> rows = new ArrayList<>();

    private long total;

    private BigDecimal totalWorkHours = BigDecimal.ZERO;

    private long distinctPersonCount;
}
