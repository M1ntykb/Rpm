package org.dromara.system.service;

import java.util.Collection;

/**
 * 通用 数据权限 服务
 *
 * @author Lion Li
 */
public interface ISysDataScopeService {

    /**
     * 获取角色自定义权限
     *
     * @param roleId 角色id
     * @return 部门id组
     */
    String getRoleCustom(Long roleId);

    /**
     * 获取部门及以下权限
     *
     * @param deptId 部门id
     * @return 部门id组
     */
    String getDeptAndChild(Long deptId);

    /**
     * 将组织 ID 列表拼为 SQL IN 片段（逗号分隔）
     *
     * @param deptIds 组织 ID 列表
     * @return 部门id组
     */
    String getDeptIds(Collection<Long> deptIds);

    /**
     * 获取多个组织及其子组织并集
     *
     * @param deptIds 组织 ID 列表
     * @return 部门id组
     */
    String getDeptAndChildByIds(Collection<Long> deptIds);

    /**
     * 逗号分隔协作部门列是否命中当前用户组织。
     * 未配置列名时返回 {@code 1 = 0}，不影响未声明 partnerDeptName 的 Mapper。
     *
     * @param column  列名（仅允许标识符）
     * @param deptIds 当前用户组织 ID
     * @return SQL 片段
     */
    String csvDeptHits(String column, Collection<Long> deptIds);

}
