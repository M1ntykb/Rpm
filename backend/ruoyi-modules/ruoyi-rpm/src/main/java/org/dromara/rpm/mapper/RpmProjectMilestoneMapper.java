package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectMilestone;
import org.dromara.rpm.domain.vo.RpmProjectMilestoneVo;

/**
 * 项目里程碑 Mapper
 */
@DS("slave")
public interface RpmProjectMilestoneMapper extends BaseMapperPlus<RpmProjectMilestone, RpmProjectMilestoneVo> {
}
