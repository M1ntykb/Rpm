package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectBudgetItem;
import org.dromara.rpm.domain.vo.RpmProjectBudgetItemVo;

/**
 * 项目预算明细 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmProjectBudgetItemMapper extends BaseMapperPlus<RpmProjectBudgetItem, RpmProjectBudgetItemVo> {

    @DataPermission(value = {
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    }, joinStr = "AND")
    default RpmProjectBudgetItem selectByIdForUpdate(Long itemId) {
        return selectOne(Wrappers.<RpmProjectBudgetItem>lambdaQuery()
            .eq(RpmProjectBudgetItem::getItemId, itemId)
            .last(" FOR UPDATE"));
    }
}
