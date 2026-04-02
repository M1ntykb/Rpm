-- =============================================================================
-- 远程主库验证（执行库：base_hk_project_v2 或与 ry_vue_5.x 对等的 sys 库）
-- 用途：补丁跑完后自检，全部为 SELECT，可安全重复执行。
-- =============================================================================

-- 1)  milestone 类型字典（应为 dict_id=207，勿与 rpm_rule_apply_stage 抢 206）
SELECT dict_id, dict_type, dict_name
FROM sys_dict_type
WHERE dict_type = 'rpm_milestone_type';

SELECT COUNT(*) AS milestone_type_data_cnt
FROM sys_dict_data
WHERE dict_type = 'rpm_milestone_type';

-- 2) 状态变更申请菜单 1820~1823
SELECT menu_id, menu_name, perms, visible, status
FROM sys_menu
WHERE menu_id BETWEEN 1820 AND 1823
ORDER BY menu_id;

-- 3) 归集导出按钮（依赖父菜单 1750 预算、1740 成果已存在）
SELECT menu_id, menu_name, parent_id, perms
FROM sys_menu
WHERE perms IN ('rpm:budget:export', 'rpm:achievement:export')
ORDER BY menu_id;

-- 4) 科研专员(2001) 是否绑到关键权限（计数 >0 即认为绑定成功）
SELECT m.perms, COUNT(*) AS cnt
FROM sys_role_menu rm
         JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE rm.role_id = 2001
  AND m.perms IN (
                  'rpm:statusReq:list', 'rpm:statusReq:query', 'rpm:statusReq:add',
                  'rpm:budget:export', 'rpm:achievement:export',
                  'rpm:project:submitClosure'
    )
GROUP BY m.perms
ORDER BY m.perms;

-- 5) 科研管理员(2003) 是否有状态变更审批、导出、workflow 高权限（抽样）
SELECT m.perms
FROM sys_role_menu rm
         JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE rm.role_id = 2003
  AND m.perms IN ('rpm:statusReq:approve', 'rpm:budget:export', 'workflow:task:approve')
ORDER BY m.perms;
