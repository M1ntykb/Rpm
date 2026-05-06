-- 主库仅菜单+角色：项目材料（与 rpm_project_file_module.sql 主库段一致，便于单独执行）
-- 执行库：ry_vue_5.x

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1888, '项目材料', 1700, 11, 'projectFile', 'rpm/project/projectFile/index', '', 1, 0, 'C', '0', '0', 'rpm:projectFile:list', 'documentation', 103, 1, NOW(), NULL, NULL, '项目材料类型与 OSS 附件'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1888 OR component = 'rpm/project/projectFile/index');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1889, '项目材料查询', 1888, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectFile:query', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1889);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1890, '项目材料新增', 1888, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectFile:add', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1890);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1891, '项目材料修改', 1888, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectFile:edit', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1891);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1892, '项目材料删除', 1888, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectFile:remove', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1892);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id FROM sys_menu WHERE perms IN (
  'rpm:projectFile:list','rpm:projectFile:query','rpm:projectFile:add','rpm:projectFile:edit','rpm:projectFile:remove'
);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_role_menu WHERE role_id = 2001;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_role_menu WHERE role_id = 2002;
