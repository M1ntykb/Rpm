package org.dromara.rpm.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 人员工时明细行（批量保存）
 */
@Data
public class RpmProjectPeriodPersonnelLineBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String personName;

    private String roleTitle;

    private BigDecimal workHours;

    private String workContent;

    private Integer sortOrder;
}
