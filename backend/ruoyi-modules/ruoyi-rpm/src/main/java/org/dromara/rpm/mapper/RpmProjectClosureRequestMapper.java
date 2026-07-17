package org.dromara.rpm.mapper;

import org.apache.ibatis.annotations.Select;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectClosureRequest;
import org.dromara.rpm.domain.vo.RpmProjectClosureRequestVo;

/**
 * 项目结题完结申请 Mapper
 */
public interface RpmProjectClosureRequestMapper extends BaseMapperPlus<RpmProjectClosureRequest, RpmProjectClosureRequestVo> {

    @Select("SELECT * FROM rpm_project_closure_request WHERE request_id = #{requestId} FOR UPDATE")
    RpmProjectClosureRequest selectByIdForUpdate(Long requestId);
}
