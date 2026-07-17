package org.dromara.rpm.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 设备使用明细行（批量保存）
 */
@Data
public class RpmProjectPeriodEquipmentLineBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String equipmentName;

    private BigDecimal usageHours;

    private String usageDesc;

    private Integer sortOrder;
}
