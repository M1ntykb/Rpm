package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmApplyRule;
import org.dromara.rpm.domain.vo.RpmApplyRuleVo;

/**
 * 申报规则 Mapper
 */
@DS("slave")
public interface RpmApplyRuleMapper extends BaseMapperPlus<RpmApplyRule, RpmApplyRuleVo> {

    default RpmApplyRule selectByIdForUpdate(Long ruleId) {
        return selectOne(Wrappers.<RpmApplyRule>lambdaQuery()
            .eq(RpmApplyRule::getRuleId, ruleId)
            .last(" FOR UPDATE"));
    }
}
