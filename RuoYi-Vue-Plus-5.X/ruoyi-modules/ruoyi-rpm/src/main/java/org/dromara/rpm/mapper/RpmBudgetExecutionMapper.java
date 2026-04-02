package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionVo;

/**
 * 预算执行 Mapper
 */
@DS("slave")
public interface RpmBudgetExecutionMapper extends BaseMapperPlus<RpmBudgetExecution, RpmBudgetExecutionVo> {
}
