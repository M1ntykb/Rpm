package org.dromara.rpm.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.annotation.DataColumn;
import org.dromara.common.mybatis.annotation.DataPermission;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.rpm.domain.RpmProjectUpgrade;
import org.dromara.rpm.domain.vo.RpmProjectUpgradeVo;

import java.util.List;

/**
 * 升级申报 Mapper
 */
@DS("slave")
@DataPermission({
    @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
    @DataColumn(key = "userName", value = "IFNULL(apply_user_id, leader_user_id)")
})
public interface RpmProjectUpgradeMapper extends BaseMapperPlus<RpmProjectUpgrade, RpmProjectUpgradeVo> {

    @DataPermission({
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(apply_user_id, leader_user_id)")
    })
    default <P extends IPage<RpmProjectUpgradeVo>> P selectVoPage(IPage<RpmProjectUpgrade> page, Wrapper<RpmProjectUpgrade> wrapper) {
        return selectVoPage(page, wrapper, this.currentVoClass());
    }

    @DataPermission({
        @DataColumn(key = "deptName", value = "IFNULL(create_dept, undertaking_dept_id)"),
        @DataColumn(key = "userName", value = "IFNULL(apply_user_id, leader_user_id)")
    })
    default List<RpmProjectUpgradeVo> selectVoList(Wrapper<RpmProjectUpgrade> wrapper) {
        return selectVoList(wrapper, this.currentVoClass());
    }

    default RpmProjectUpgrade selectByIdForUpdate(Long upgradeId) {
        return selectOne(Wrappers.<RpmProjectUpgrade>lambdaQuery()
            .eq(RpmProjectUpgrade::getUpgradeId, upgradeId)
            .last(" FOR UPDATE"));
    }
}
