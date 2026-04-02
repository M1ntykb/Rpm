package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.vo.RpmProjectApprovalVo;

/**
 * 项目审批记录 Mapper
 */
@DS("slave")
public interface RpmProjectApprovalMapper extends BaseMapperPlus<RpmProjectApproval, RpmProjectApprovalVo> {
}
