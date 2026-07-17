package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectDocType;
import org.dromara.rpm.domain.vo.RpmProjectDocTypeVo;

/**
 * 项目材料类型 Mapper
 */
@DS("slave")
public interface RpmProjectDocTypeMapper extends BaseMapperPlus<RpmProjectDocType, RpmProjectDocTypeVo> {
}
