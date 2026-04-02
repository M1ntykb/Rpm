-- ============================================================================================
-- 项目管理菜单补丁（科研管理下）
-- ============================================================================================

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1770, '项目管理', 1700, 9, 'projectManage', 'rpm/project/manage/index', '', 1, 0, 'C', '0', '0', 'rpm:project:list', 'management', 103, 1, SYSDATE(), NULL, NULL, '在研与结题归档项目管理'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE component = 'rpm/project/manage/index');

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1771, '项目管理查询', 1770, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:query', '#', 103, 1, SYSDATE(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 1770 AND perms = 'rpm:project:query');
