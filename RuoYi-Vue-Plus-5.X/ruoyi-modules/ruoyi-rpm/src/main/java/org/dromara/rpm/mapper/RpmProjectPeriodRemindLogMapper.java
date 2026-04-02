package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.rpm.domain.RpmProjectPeriodRemindLog;

/**
 * 月度/阶段填报提醒日志 Mapper
 */
@DS("slave")
public interface RpmProjectPeriodRemindLogMapper extends BaseMapper<RpmProjectPeriodRemindLog> {
}

