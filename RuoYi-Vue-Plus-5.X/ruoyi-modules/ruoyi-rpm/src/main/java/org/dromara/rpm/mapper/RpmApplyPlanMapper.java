package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmApplyPlan;
import org.dromara.rpm.domain.vo.RpmApplyPlanVo;

/**
 * 申报计划 Mapper
 */
@DS("slave")
public interface RpmApplyPlanMapper extends BaseMapperPlus<RpmApplyPlan, RpmApplyPlanVo> {
}
