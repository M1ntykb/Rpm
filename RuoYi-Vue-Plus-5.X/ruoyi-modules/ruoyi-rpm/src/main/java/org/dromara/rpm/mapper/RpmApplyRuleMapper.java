package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmApplyRule;
import org.dromara.rpm.domain.vo.RpmApplyRuleVo;

/**
 * 申报规则 Mapper
 */
@DS("slave")
public interface RpmApplyRuleMapper extends BaseMapperPlus<RpmApplyRule, RpmApplyRuleVo> {
}
