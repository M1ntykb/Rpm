-- 项目申报列表导出：菜单按钮 + 权限 rpm:project:export
-- 主库 sys_menu；执行后请重新登录或刷新权限缓存

INSERT IGNORE INTO sys_menu (
    menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache,
    menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark
)
SELECT
    1796, '项目申报导出', 1701, 8, '#', '', '', 1, 0,
    'F', '0', '0', 'rpm:project:export', '#', 103, 1, NOW(), NULL, NULL, '导出当前筛选条件下的项目申报 Excel'
WHERE EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1701)
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'rpm:project:export');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id FROM sys_menu WHERE perms = 'rpm:project:export';

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_menu WHERE perms = 'rpm:project:export';

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_menu WHERE perms = 'rpm:project:export';
