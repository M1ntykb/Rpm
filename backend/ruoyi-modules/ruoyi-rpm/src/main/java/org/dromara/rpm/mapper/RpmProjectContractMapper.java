package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectContract;
import org.dromara.rpm.domain.vo.RpmProjectContractVo;

/**
 * 项目合同 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmProjectContractMapper extends BaseMapperPlus<RpmProjectContract, RpmProjectContractVo> {

    @DataPermission(value = {
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    }, joinStr = "AND")
    default RpmProjectContract selectByIdForUpdate(Long contractId) {
        return selectOne(Wrappers.<RpmProjectContract>lambdaQuery()
            .eq(RpmProjectContract::getContractId, contractId)
            .last(" FOR UPDATE"));
    }
}
