package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.system.domain.SysRole;
import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysRoleMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.mapper.SysUserRoleMapper;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * RPM 审批角色用户解析（主库）：rpm_manager/rpm_admin 角色的正常状态用户。
 * 用户-角色关联为系统级；多租户部署时管理角色通常为运营方共用，不按租户再过滤。
 */
@RequiredArgsConstructor
@Service
public class RpmApproverUserResolver {

    private static final List<String> APPROVER_ROLE_KEYS = List.of("rpm_manager", "rpm_admin");

    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysUserMapper userMapper;

    @DS("master")
    public Set<Long> resolveApproverUserIds() {
        List<SysRole> roles = roleMapper.selectList(
            Wrappers.<SysRole>lambdaQuery().in(SysRole::getRoleKey, APPROVER_ROLE_KEYS));
        if (roles.isEmpty()) {
            return Set.of();
        }
        Set<Long> userIds = new HashSet<>();
        for (SysRole role : roles) {
            if (role.getRoleId() != null) {
                userIds.addAll(userRoleMapper.selectUserIdsByRoleId(role.getRoleId()));
            }
        }
        if (userIds.isEmpty()) {
            return Set.of();
        }
        List<SysUser> users = userMapper.selectList(
            Wrappers.<SysUser>lambdaQuery()
                .in(SysUser::getUserId, userIds)
                .eq(SysUser::getStatus, SystemConstants.NORMAL));
        return users.stream().map(SysUser::getUserId).collect(Collectors.toSet());
    }
}
