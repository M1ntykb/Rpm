package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionVo;

/**
 * 预算执行 Mapper
 */
@DS("slave")
public interface RpmBudgetExecutionMapper extends BaseMapperPlus<RpmBudgetExecution, RpmBudgetExecutionVo> {

    default RpmBudgetExecution selectByIdForUpdate(Long executionId) {
        return selectOne(Wrappers.<RpmBudgetExecution>lambdaQuery()
            .eq(RpmBudgetExecution::getExecutionId, executionId)
            .last(" FOR UPDATE"));
    }
}
