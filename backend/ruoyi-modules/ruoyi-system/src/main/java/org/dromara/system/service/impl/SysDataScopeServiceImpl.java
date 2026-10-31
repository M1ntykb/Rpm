package org.dromara.system.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.CacheNames;
import org.dromara.common.core.utils.StreamUtils;
import org.dromara.common.mybatis.helper.PartnerDeptHitsSql;
import org.dromara.system.domain.SysRoleDept;
import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysRoleDeptMapper;
import org.dromara.system.service.ISysDataScopeService;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 数据权限 实现
 * <p>
 * 注意: 此Service内不允许调用标注`数据权限`注解的方法
 * 例如: deptMapper.selectList 此 selectList 方法标注了`数据权限`注解 会出现循环解析的问题
 * <p>
 * 系统表（sys_dept / sys_role_dept）只存在于 master 主库，本服务可能被 @DS("slave") 的业务服务
 * （如 RpmProjectServiceImpl）通过 SpEL 模板间接调用。除锁定 master 外，数据库读取还须
 * 暂挂外层业务事务并开启独立只读事务，否则会复用已绑定的从库连接。
 *
 * @author Lion Li
 */
@DS("master")
@RequiredArgsConstructor
@Service("sdss")
public class SysDataScopeServiceImpl implements ISysDataScopeService {

    private final SysRoleDeptMapper roleDeptMapper;
    private final SysDeptMapper deptMapper;

    /**
     * 获取角色自定义权限
     *
     * @param roleId 角色Id
     * @return 部门Id组
     */
    @Cacheable(cacheNames = CacheNames.SYS_ROLE_CUSTOM, key = "#roleId", condition = "#roleId != null")
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public String getRoleCustom(Long roleId) {
        if (ObjectUtil.isNull(roleId)) {
            return "-1";
        }
        List<SysRoleDept> list = roleDeptMapper.selectList(
            new LambdaQueryWrapper<SysRoleDept>()
                .select(SysRoleDept::getDeptId)
                .eq(SysRoleDept::getRoleId, roleId));
        if (CollUtil.isNotEmpty(list)) {
            return StreamUtils.join(list, rd -> Convert.toStr(rd.getDeptId()));
        }
        return "-1";
    }

    /**
     * 获取部门及以下权限
     *
     * @param deptId 部门Id
     * @return 部门Id组
     */
    @Cacheable(cacheNames = CacheNames.SYS_DEPT_AND_CHILD, key = "#deptId", condition = "#deptId != null")
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public String getDeptAndChild(Long deptId) {
        if (ObjectUtil.isNull(deptId)) {
            return "-1";
        }
        List<Long> deptIds = deptMapper.selectDeptAndChildById(deptId);
        return CollUtil.isNotEmpty(deptIds) ? StreamUtils.join(deptIds, Convert::toStr) : "-1";
    }

    /**
     * 将组织 ID 列表拼为 SQL IN 片段
     */
    @Override
    public String getDeptIds(Collection<Long> deptIds) {
        if (CollUtil.isEmpty(deptIds)) {
            return "-1";
        }
        List<Long> ids = deptIds.stream().filter(ObjectUtil::isNotNull).distinct().toList();
        return CollUtil.isNotEmpty(ids) ? StreamUtils.join(ids, Convert::toStr) : "-1";
    }

    /**
     * 多个组织及其子组织并集
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public String getDeptAndChildByIds(Collection<Long> deptIds) {
        if (CollUtil.isEmpty(deptIds)) {
            return "-1";
        }
        Set<Long> merged = new LinkedHashSet<>();
        for (Long deptId : deptIds) {
            if (ObjectUtil.isNull(deptId)) {
                continue;
            }
            List<Long> children = deptMapper.selectDeptAndChildById(deptId);
            if (CollUtil.isNotEmpty(children)) {
                merged.addAll(children);
            }
        }
        return CollUtil.isNotEmpty(merged) ? StreamUtils.join(merged, Convert::toStr) : "-1";
    }

    @Override
    public String csvDeptHits(String column, Collection<Long> deptIds) {
        return PartnerDeptHitsSql.build(column, deptIds);
    }

}
