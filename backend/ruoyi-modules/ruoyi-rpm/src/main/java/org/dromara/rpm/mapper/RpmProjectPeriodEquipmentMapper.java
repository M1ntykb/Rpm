package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectPeriodEquipment;
import org.dromara.rpm.domain.vo.RpmProjectPeriodEquipmentVo;

/**
 * 项目填报-设备使用明细 Mapper
 */
@DS("slave")
public interface RpmProjectPeriodEquipmentMapper extends BaseMapperPlus<RpmProjectPeriodEquipment, RpmProjectPeriodEquipmentVo> {
}
