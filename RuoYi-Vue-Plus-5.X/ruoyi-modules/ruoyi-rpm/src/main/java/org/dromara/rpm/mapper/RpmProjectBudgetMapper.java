package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectBudget;
import org.dromara.rpm.domain.vo.RpmProjectBudgetVo;

/**
 * 项目预算主表 Mapper
 */
@DS("slave")
public interface RpmProjectBudgetMapper extends BaseMapperPlus<RpmProjectBudget, RpmProjectBudgetVo> {

    default RpmProjectBudget selectByIdForUpdate(Long budgetId) {
        return selectOne(Wrappers.<RpmProjectBudget>lambdaQuery()
            .eq(RpmProjectBudget::getBudgetId, budgetId)
            .last(" FOR UPDATE"));
    }
}
