package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectAcceptance;
import org.dromara.rpm.domain.vo.RpmProjectAcceptanceVo;

import java.util.List;

/**
 * 项目验收评审申请 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "undertaking_dept_id"),
    @DataColumn(key = "userName", value = "leader_user_id")
})
public interface RpmProjectAcceptanceMapper extends BaseMapperPlus<RpmProjectAcceptance, RpmProjectAcceptanceVo> {

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default <P extends IPage<RpmProjectAcceptanceVo>> P selectVoPage(IPage<RpmProjectAcceptance> page, Wrapper<RpmProjectAcceptance> wrapper) {
        return selectVoPage(page, wrapper, this.currentVoClass());
    }

    @DataPermission({
        @DataColumn(key = "deptName", value = "undertaking_dept_id"),
        @DataColumn(key = "userName", value = "leader_user_id")
    })
    default List<RpmProjectAcceptanceVo> selectVoList(Wrapper<RpmProjectAcceptance> wrapper) {
        return selectVoList(wrapper, this.currentVoClass());
    }

    /**
     * 同一事务内对申请主键行加锁，用于手工审批、流程回写等读-改-写路径。
     */
    default RpmProjectAcceptance selectByIdForUpdate(Long acceptanceId) {
        return selectOne(Wrappers.<RpmProjectAcceptance>lambdaQuery()
            .eq(RpmProjectAcceptance::getAcceptanceId, acceptanceId)
            .last(" FOR UPDATE"));
    }
}
