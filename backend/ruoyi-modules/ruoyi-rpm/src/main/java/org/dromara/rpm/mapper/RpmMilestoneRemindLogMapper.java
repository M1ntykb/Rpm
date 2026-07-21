package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.rpm.domain.RpmMilestoneRemindLog;

@DS("slave")
public interface RpmMilestoneRemindLogMapper extends BaseMapper<RpmMilestoneRemindLog> {
}
