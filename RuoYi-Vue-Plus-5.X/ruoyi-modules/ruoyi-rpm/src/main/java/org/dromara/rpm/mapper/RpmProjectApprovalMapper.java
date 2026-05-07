package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectApproval;
import org.dromara.rpm.domain.vo.RpmProjectApprovalVo;

import java.util.List;

/**
 * 项目审批记录 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmProjectApprovalMapper extends BaseMapperPlus<RpmProjectApproval, RpmProjectApprovalVo> {

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default <P extends IPage<RpmProjectApprovalVo>> P selectVoPage(IPage<RpmProjectApproval> page, Wrapper<RpmProjectApproval> wrapper) {
        return selectVoPage(page, wrapper, this.currentVoClass());
    }

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default List<RpmProjectApprovalVo> selectVoList(Wrapper<RpmProjectApproval> wrapper) {
        return selectVoList(wrapper, this.currentVoClass());
    }
}
