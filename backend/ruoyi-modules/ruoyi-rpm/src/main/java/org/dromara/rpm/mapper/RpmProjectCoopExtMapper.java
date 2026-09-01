package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectCoopExt;
import org.dromara.rpm.domain.vo.RpmProjectCoopExtVo;

@DS("slave")
public interface RpmProjectCoopExtMapper extends BaseMapperPlus<RpmProjectCoopExt, RpmProjectCoopExtVo> {
}
