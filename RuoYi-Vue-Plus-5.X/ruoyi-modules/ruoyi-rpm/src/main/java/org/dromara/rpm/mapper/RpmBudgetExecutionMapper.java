package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmBudgetExecution;
import org.dromara.rpm.domain.vo.RpmBudgetExecutionVo;

/**
 * 预算执行 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmBudgetExecutionMapper extends BaseMapperPlus<RpmBudgetExecution, RpmBudgetExecutionVo> {

    @DataPermission(value = {
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    }, joinStr = "AND")
    default RpmBudgetExecution selectByIdForUpdate(Long executionId) {
        return selectOne(Wrappers.<RpmBudgetExecution>lambdaQuery()
            .eq(RpmBudgetExecution::getExecutionId, executionId)
            .last(" FOR UPDATE"));
    }
}
