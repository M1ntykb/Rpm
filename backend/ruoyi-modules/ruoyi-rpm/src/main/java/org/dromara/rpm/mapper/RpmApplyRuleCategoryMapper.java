package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.rpm.domain.RpmApplyRuleCategory;

/**
 * 申报规则-项目类别关系 Mapper
 */
@DS("slave")
public interface RpmApplyRuleCategoryMapper extends BaseMapper<RpmApplyRuleCategory> {
}
