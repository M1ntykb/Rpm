package org.dromara.rpm.service.support;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.system.domain.SysDept;
import org.dromara.system.domain.SysUser;
import org.dromara.system.domain.SysUserDept;
import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysUserDeptMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 主库 {@code sys_user}/{@code sys_dept}/{@code sys_user_dept} 只读校验（与科研从库默认 {@code @DS("slave")} 隔离）。
 *
 * <p>与 {@link RpmSysOssMasterHelper} 同理：外层从库事务已占用连接时，仅切 DS 仍会落到
 * {@code rpm_research_project}，读取也须 {@link Propagation#REQUIRES_NEW}。</p>
 */
@Component
@RequiredArgsConstructor
public class RpmSysUserDeptMasterHelper {

    private final SysUserMapper userMapper;
    private final SysDeptMapper deptMapper;
    private final SysUserDeptMapper userDeptMapper;

    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public boolean userExists(Long userId) {
        if (userId == null) {
            return false;
        }
        return userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUserId, userId)) > 0;
    }

    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public boolean deptExists(Long deptId) {
        if (deptId == null) {
            return false;
        }
        return deptMapper.selectCount(new LambdaQueryWrapper<SysDept>().eq(SysDept::getDeptId, deptId)) > 0;
    }

    /**
     * 用户归属部门校验：主组织（{@code sys_user.dept_id}）或多组织映射（{@code sys_user_dept}）任一命中即视为归属。
     */
    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public boolean userInDept(Long userId, Long deptId) {
        if (userId == null || deptId == null) {
            return false;
        }
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
            .select(SysUser::getUserId, SysUser::getDeptId)
            .eq(SysUser::getUserId, userId));
        if (user == null) {
            return false;
        }
        if (deptId.equals(user.getDeptId())) {
            return true;
        }
        return userDeptMapper.selectCount(new LambdaQueryWrapper<SysUserDept>()
            .eq(SysUserDept::getUserId, userId)
            .eq(SysUserDept::getDeptId, deptId)) > 0;
    }

    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Map<Long, String> mapDeptNames(Collection<Long> deptIds) {
        Map<Long, String> map = new HashMap<>();
        if (deptIds == null || deptIds.isEmpty()) {
            return map;
        }
        List<Long> ids = deptIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return map;
        }
        List<SysDept> list = deptMapper.selectList(new LambdaQueryWrapper<SysDept>()
            .select(SysDept::getDeptId, SysDept::getDeptName)
            .in(SysDept::getDeptId, ids));
        for (SysDept d : list) {
            if (d.getDeptId() != null) {
                map.put(d.getDeptId(), d.getDeptName());
            }
        }
        return map;
    }

    /**
     * 组织负责人：优先 {@code sys_user_dept.is_leader}，否则回退 {@code sys_dept.leader}。
     *
     * <p>流程变量装配（{@code putDeptRouteVars}）在 RPM 从库事务内调用，必须走主库新事务，
     * 不可经 {@link org.dromara.common.core.service.DeptService} 以免 SQL 落到
     * {@code rpm_research_project}（无 {@code sys_user_dept}）。</p>
     */
    @DS("master")
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public List<Long> selectDeptLeaderIdsById(Long deptId) {
        if (deptId == null) {
            return List.of();
        }
        List<Long> fromMembership = userDeptMapper.selectLeaderUserIdsByDeptId(deptId);
        if (fromMembership != null && !fromMembership.isEmpty()) {
            return fromMembership;
        }
        SysDept dept = deptMapper.selectOne(new LambdaQueryWrapper<SysDept>()
            .select(SysDept::getDeptId, SysDept::getLeader)
            .eq(SysDept::getDeptId, deptId));
        if (dept != null && dept.getLeader() != null) {
            return List.of(dept.getLeader());
        }
        return List.of();
    }
}
