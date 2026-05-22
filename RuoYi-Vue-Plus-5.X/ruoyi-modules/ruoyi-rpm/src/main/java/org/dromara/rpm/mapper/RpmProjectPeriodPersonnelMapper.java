package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectPeriodPersonnel;
import org.dromara.rpm.domain.vo.RpmProjectPeriodPersonnelVo;

/**
 * 项目填报-人员工时明细 Mapper
 */
@DS("slave")
public interface RpmProjectPeriodPersonnelMapper extends BaseMapperPlus<RpmProjectPeriodPersonnel, RpmProjectPeriodPersonnelVo> {
}
