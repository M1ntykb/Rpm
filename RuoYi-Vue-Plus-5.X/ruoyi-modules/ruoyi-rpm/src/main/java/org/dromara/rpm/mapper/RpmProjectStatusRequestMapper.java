package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectStatusRequest;
import org.dromara.rpm.domain.vo.RpmProjectStatusRequestVo;

import java.util.List;

/**
 * 项目状态变更申请 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmProjectStatusRequestMapper extends BaseMapperPlus<RpmProjectStatusRequest, RpmProjectStatusRequestVo> {

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default <P extends IPage<RpmProjectStatusRequestVo>> P selectVoPage(IPage<RpmProjectStatusRequest> page, Wrapper<RpmProjectStatusRequest> wrapper) {
        return selectVoPage(page, wrapper, this.currentVoClass());
    }

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default List<RpmProjectStatusRequestVo> selectVoList(Wrapper<RpmProjectStatusRequest> wrapper) {
        return selectVoList(wrapper, this.currentVoClass());
    }

    /**
     * 同一事务内对申请主键行加锁，用于手工审批、流程回写等读-改-写路径。
     */
    default RpmProjectStatusRequest selectByIdForUpdate(Long requestId) {
        return selectOne(Wrappers.<RpmProjectStatusRequest>lambdaQuery()
            .eq(RpmProjectStatusRequest::getRequestId, requestId)
            .last(" FOR UPDATE"));
    }
}
