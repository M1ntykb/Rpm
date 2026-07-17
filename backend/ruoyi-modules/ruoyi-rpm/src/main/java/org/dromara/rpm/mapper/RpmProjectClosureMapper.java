package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectClosure;
import org.dromara.rpm.domain.vo.RpmProjectClosureVo;

/**
 * 项目结题归档 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmProjectClosureMapper extends BaseMapperPlus<RpmProjectClosure, RpmProjectClosureVo> {
}
