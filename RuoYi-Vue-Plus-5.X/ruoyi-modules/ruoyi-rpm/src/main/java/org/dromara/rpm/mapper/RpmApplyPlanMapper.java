package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.vo.RpmApplyPlanVo;

/**
 * 申报计划 Mapper
 */
@DS("slave")
public interface RpmApplyPlanMapper extends BaseMapperPlus<RpmApplyPlan, RpmApplyPlanVo> {

    default RpmApplyPlan selectByIdForUpdate(Long planId) {
        return selectOne(Wrappers.<RpmApplyPlan>lambdaQuery()
            .eq(RpmApplyPlan::getPlanId, planId)
            .last(" FOR UPDATE"));
    }
}
