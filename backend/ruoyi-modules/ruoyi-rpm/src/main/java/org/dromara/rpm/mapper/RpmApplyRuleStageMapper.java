package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.rpm.domain.RpmApplyRuleStage;

/**
 * 申报规则-阶段关系 Mapper
 */
@DS("slave")
public interface RpmApplyRuleStageMapper extends BaseMapper<RpmApplyRuleStage> {
}
