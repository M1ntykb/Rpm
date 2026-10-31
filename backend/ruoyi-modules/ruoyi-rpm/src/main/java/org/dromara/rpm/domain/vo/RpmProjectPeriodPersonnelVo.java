package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectPeriodPersonnel;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 项目填报-人员工时明细 VO
 */
@Data
@AutoMapper(target = RpmProjectPeriodPersonnel.class)
public class RpmProjectPeriodPersonnelVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long lineId;

    private Long recordId;

    private Long projectId;

    private String personName;

    private String roleTitle;

    private BigDecimal workHours;

    private String workContent;

    private Integer sortOrder;
}
