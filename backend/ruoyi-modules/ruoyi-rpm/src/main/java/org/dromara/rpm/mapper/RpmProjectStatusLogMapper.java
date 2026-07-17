package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.rpm.domain.RpmProjectStatusLog;

/**
 * 项目状态变更履历 Mapper
 */
@DS("slave")
public interface RpmProjectStatusLogMapper extends BaseMapper<RpmProjectStatusLog> {
}
