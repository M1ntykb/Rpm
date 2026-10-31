package org.dromara.rpm.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.rpm.domain.RpmProjectPeriodEquipment;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 项目填报-设备使用明细 VO
 */
@Data
@AutoMapper(target = RpmProjectPeriodEquipment.class)
public class RpmProjectPeriodEquipmentVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long lineId;

    private Long recordId;

    private Long projectId;

    private String equipmentName;

    private BigDecimal usageHours;

    private String usageDesc;

    private Integer sortOrder;
}
