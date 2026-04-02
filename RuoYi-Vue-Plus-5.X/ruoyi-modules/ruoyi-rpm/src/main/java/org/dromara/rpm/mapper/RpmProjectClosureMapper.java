package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectClosure;
import org.dromara.rpm.domain.vo.RpmProjectClosureVo;

/**
 * 项目结题归档 Mapper
 */
@DS("slave")
public interface RpmProjectClosureMapper extends BaseMapperPlus<RpmProjectClosure, RpmProjectClosureVo> {
}
