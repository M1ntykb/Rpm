package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.system.domain.SysUser;
import org.dromara.system.domain.SysUserDept;
import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysUserDeptMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 公告受众解析：勾选部门 + 全部下级 → 主部门/兼职用户（主库）。
 */
@RequiredArgsConstructor
@Service
public class RpmNoticeAudienceResolver {

    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;
    private final SysUserDeptMapper userDeptMapper;

    @DS("master")
    public Set<Long> expandDeptIdsWithChildren(Collection<Long> selectedDeptIds) {
        Set<Long> result = new HashSet<>();
        if (selectedDeptIds == null || selectedDeptIds.isEmpty()) {
            return result;
        }
        for (Long deptId : selectedDeptIds) {
            if (deptId == null) {
                continue;
            }
            List<Long> ids = deptMapper.selectDeptAndChildById(deptId);
            if (ids != null) {
                result.addAll(ids);
            }
        }
        return result;
    }

    @DS("master")
    public Set<Long> resolveUserIdsByDeptIds(Collection<Long> deptIds) {
        Set<Long> userIds = new HashSet<>();
        if (deptIds == null || deptIds.isEmpty()) {
            return userIds;
        }
        List<SysUser> primaryUsers = userMapper.selectList(
            Wrappers.<SysUser>lambdaQuery()
                .in(SysUser::getDeptId, deptIds)
                .eq(SysUser::getStatus, SystemConstants.NORMAL));
        if (primaryUsers != null) {
            for (SysUser u : primaryUsers) {
                if (u.getUserId() != null) {
                    userIds.add(u.getUserId());
                }
            }
        }
        List<SysUserDept> memberships = userDeptMapper.selectListByDeptIds(deptIds);
        if (memberships != null && !memberships.isEmpty()) {
            Set<Long> memberUserIds = memberships.stream()
                .map(SysUserDept::getUserId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
            if (!memberUserIds.isEmpty()) {
                List<SysUser> members = userMapper.selectList(
                    Wrappers.<SysUser>lambdaQuery()
                        .in(SysUser::getUserId, memberUserIds)
                        .eq(SysUser::getStatus, SystemConstants.NORMAL));
                if (members != null) {
                    for (SysUser u : members) {
                        if (u.getUserId() != null) {
                            userIds.add(u.getUserId());
                        }
                    }
                }
            }
        }
        return userIds;
    }

    /**
     * 发布公告的外层事务绑在科研从库。这里必须新开主库事务，否则部门展开仍走从库，
     * 而从库没有 sys_dept。
     */
    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Set<Long> resolveUserIdsForSelectedDepts(Collection<Long> selectedDeptIds) {
        return resolveUserIdsByDeptIds(expandDeptIdsWithChildren(selectedDeptIds));
    }
}
