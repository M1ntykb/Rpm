package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.rpm.domain.RpmProjectCorrection;

@DS("slave")
public interface RpmProjectCorrectionMapper extends BaseMapper<RpmProjectCorrection> {
}
