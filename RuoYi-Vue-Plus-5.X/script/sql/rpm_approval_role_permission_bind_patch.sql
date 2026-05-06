-- ============================================================================================
-- 审批管理角色权限绑定（幂等）
-- 目标角色：rpm_manager / rpm_admin
-- 权限：rpm:approval:list / rpm:approval:query / rpm:approval:approve
-- 执行库：ry_vue_5.x
-- 说明：增量已与 script/sql/rpm_role_permission_bind_patch.sql 文末段合并；仅跑 bind_patch 亦可获得本段授权。
-- ============================================================================================

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
JOIN sys_menu m ON m.perms IN ('rpm:approval:list', 'rpm:approval:query', 'rpm:approval:approve')
WHERE r.role_key IN ('rpm_manager', 'rpm_admin')
  AND r.del_flag = '0';
