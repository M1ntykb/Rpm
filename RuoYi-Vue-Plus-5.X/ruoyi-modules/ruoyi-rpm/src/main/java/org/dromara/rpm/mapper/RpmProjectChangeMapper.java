package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectChange;
import org.dromara.rpm.domain.vo.RpmProjectChangeVo;

import java.util.List;

/**
 * 项目字段变更申请 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmProjectChangeMapper extends BaseMapperPlus<RpmProjectChange, RpmProjectChangeVo> {

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default <P extends IPage<RpmProjectChangeVo>> P selectVoPage(IPage<RpmProjectChange> page, Wrapper<RpmProjectChange> wrapper) {
        return selectVoPage(page, wrapper, this.currentVoClass());
    }

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default List<RpmProjectChangeVo> selectVoList(Wrapper<RpmProjectChange> wrapper) {
        return selectVoList(wrapper, this.currentVoClass());
    }

    /**
     * 同一事务内对变更申请主键行加锁，用于手工审批、流程办结等读-改-写路径。
     */
    default RpmProjectChange selectByIdForUpdate(Long changeId) {
        return selectOne(Wrappers.<RpmProjectChange>lambdaQuery()
            .eq(RpmProjectChange::getChangeId, changeId)
            .last(" FOR UPDATE"));
    }
}

