package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.rpm.domain.RpmApplyValidateLog;

/**
 * 申报校验日志 Mapper
 */
@DS("slave")
public interface RpmApplyValidateLogMapper extends BaseMapper<RpmApplyValidateLog> {
}
