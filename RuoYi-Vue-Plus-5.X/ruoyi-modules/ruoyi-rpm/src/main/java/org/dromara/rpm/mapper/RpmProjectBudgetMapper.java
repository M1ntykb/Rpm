package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.vo.RpmProjectBudgetVo;

import java.util.List;

/**
 * 项目预算主表 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmProjectBudgetMapper extends BaseMapperPlus<RpmProjectBudget, RpmProjectBudgetVo> {

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default <P extends IPage<RpmProjectBudgetVo>> P selectVoPage(IPage<RpmProjectBudget> page, Wrapper<RpmProjectBudget> wrapper) {
        return selectVoPage(page, wrapper, this.currentVoClass());
    }

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default List<RpmProjectBudgetVo> selectVoList(Wrapper<RpmProjectBudget> wrapper) {
        return selectVoList(wrapper, this.currentVoClass());
    }

    /**
     * 同一事务内对预算主键行加锁，用于预算编辑等读-改-写路径。
     */
    @DataPermission(value = {
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    }, joinStr = "AND")
    default RpmProjectBudget selectByIdForUpdate(Long budgetId) {
        return selectOne(Wrappers.<RpmProjectBudget>lambdaQuery()
            .eq(RpmProjectBudget::getBudgetId, budgetId)
            .last(" FOR UPDATE"));
    }
}
