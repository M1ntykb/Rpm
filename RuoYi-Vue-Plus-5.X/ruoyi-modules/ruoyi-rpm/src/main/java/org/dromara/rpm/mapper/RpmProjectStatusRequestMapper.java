package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.vo.RpmProjectStatusRequestVo;

/**
 * 项目状态变更申请 Mapper
 */
@DS("slave")
public interface RpmProjectStatusRequestMapper extends BaseMapperPlus<RpmProjectStatusRequest, RpmProjectStatusRequestVo> {
}
