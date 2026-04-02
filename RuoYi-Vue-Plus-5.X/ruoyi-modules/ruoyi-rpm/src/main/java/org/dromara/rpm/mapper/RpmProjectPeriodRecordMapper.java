package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectPeriodRecord;
import org.dromara.rpm.domain.vo.RpmProjectPeriodRecordVo;

/**
 * 项目月度/阶段填报 Mapper
 */
@DS("slave")
public interface RpmProjectPeriodRecordMapper extends BaseMapperPlus<RpmProjectPeriodRecord, RpmProjectPeriodRecordVo> {
}
