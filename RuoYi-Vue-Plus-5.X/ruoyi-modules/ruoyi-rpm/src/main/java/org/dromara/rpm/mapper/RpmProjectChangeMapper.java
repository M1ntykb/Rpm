package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.vo.RpmProjectChangeVo;

/**
 * 项目字段变更申请 Mapper
 */
@DS("slave")
public interface RpmProjectChangeMapper extends BaseMapperPlus<RpmProjectChange, RpmProjectChangeVo> {
}

