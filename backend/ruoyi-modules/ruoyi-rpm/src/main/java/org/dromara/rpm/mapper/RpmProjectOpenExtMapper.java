package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectOpenExt;
import org.dromara.rpm.domain.vo.RpmProjectOpenExtVo;

@DS("slave")
public interface RpmProjectOpenExtMapper extends BaseMapperPlus<RpmProjectOpenExt, RpmProjectOpenExtVo> {
}
