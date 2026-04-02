package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectFile;
import org.dromara.rpm.domain.vo.RpmProjectFileVo;

/**
 * 项目材料附件 Mapper
 */
@DS("slave")
public interface RpmProjectFileMapper extends BaseMapperPlus<RpmProjectFile, RpmProjectFileVo> {
}
