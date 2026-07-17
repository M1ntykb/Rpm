package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmAchievement;
import org.dromara.rpm.domain.vo.RpmAchievementVo;

/**
 * 项目成果 Mapper
 */
@DS("slave")
public interface RpmAchievementMapper extends BaseMapperPlus<RpmAchievement, RpmAchievementVo> {
}
