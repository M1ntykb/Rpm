package org.dromara.system.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.system.domain.SysUserDept;

import java.util.Collection;
import java.util.List;

/**
 * 用户与组织关联表 数据层
 */
public interface SysUserDeptMapper extends BaseMapperPlus<SysUserDept, SysUserDept> {

    default int deleteByUserId(Long userId) {
        return this.delete(new LambdaQueryWrapper<SysUserDept>().eq(SysUserDept::getUserId, userId));
    }

    default List<SysUserDept> selectListByUserId(Long userId) {
        return this.selectList(new LambdaQueryWrapper<SysUserDept>()
            .eq(SysUserDept::getUserId, userId)
            .orderByDesc(SysUserDept::getIsPrimary)
            .orderByAsc(SysUserDept::getOrderNum)
            .orderByAsc(SysUserDept::getDeptId));
    }

    default List<SysUserDept> selectListByDeptIds(Collection<Long> deptIds) {
        return this.selectList(new LambdaQueryWrapper<SysUserDept>().in(SysUserDept::getDeptId, deptIds));
    }

    default List<Long> selectUserIdsByDeptId(Long deptId) {
        return this.selectList(new LambdaQueryWrapper<SysUserDept>().eq(SysUserDept::getDeptId, deptId))
            .stream()
            .map(SysUserDept::getUserId)
            .distinct()
            .toList();
    }

    default List<Long> selectLeaderUserIdsByDeptId(Long deptId) {
        return this.selectList(new LambdaQueryWrapper<SysUserDept>()
                .eq(SysUserDept::getDeptId, deptId)
                .eq(SysUserDept::getIsLeader, "Y"))
            .stream()
            .map(SysUserDept::getUserId)
            .distinct()
            .toList();
    }
}
