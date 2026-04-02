package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.rpm.domain.RpmProjectApply;

/**
 * 项目申报关联 Mapper
 */
@DS("slave")
public interface RpmProjectApplyMapper extends BaseMapper<RpmProjectApply> {
}
