package org.dromara.rpm.mapper;

import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectTerminate;
import org.dromara.rpm.domain.vo.RpmProjectTerminateVo;

/**
 * 项目终止申请 Mapper
 */
public interface RpmProjectTerminateMapper extends BaseMapperPlus<RpmProjectTerminate, RpmProjectTerminateVo> {

    @Select("SELECT * FROM rpm_project_terminate WHERE terminate_id = #{terminateId} FOR UPDATE")
    RpmProjectTerminate selectByIdForUpdate(Long terminateId);
}
