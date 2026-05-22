-- RPM-EPIC-TIME M3：工时报表菜单（主库 ry_vue_5.x）
-- 挂在「项目管理」1700 下，与月度阶段填报 1910 并列；权限复用 rpm:periodRecord:list/query

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1915, '工时报表', 1700, 13, 'timesheetReport', 'rpm/project/timesheetReport/index', '', 1, 0, 'C', '0', '0', 'rpm:periodRecord:list', 'chart', 103, 1, NOW(), NULL, NULL, 'RPM-EPIC-TIME 人员工时聚合与导出'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1915 OR component = 'rpm/project/timesheetReport/index');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1916, '工时报表查询', 1915, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:periodRecord:query', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1916);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id FROM sys_menu WHERE menu_id IN (1915, 1916);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_role_menu WHERE role_id = 2001 AND menu_id IN (1915, 1916);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_role_menu WHERE role_id = 2002 AND menu_id IN (1915, 1916);
