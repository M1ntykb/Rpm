-- ============================================================================================
-- 审批管理角色权限绑定（幂等）
-- 目标角色：rpm_manager / rpm_admin
-- 权限：rpm:approval:list / rpm:approval:query / rpm:approval:approve
-- 执行库：ry_vue_5.x
-- ============================================================================================

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
JOIN sys_menu m ON m.perms IN ('rpm:approval:list', 'rpm:approval:query', 'rpm:approval:approve')
WHERE r.role_key IN ('rpm_manager', 'rpm_admin')
  AND r.del_flag = '0';
