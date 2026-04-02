package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.rpm.domain.RpmProjectMember;

/**
 * 项目成员 Mapper
 */
@DS("slave")
public interface RpmProjectMemberMapper extends BaseMapper<RpmProjectMember> {
}
