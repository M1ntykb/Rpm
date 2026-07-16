INSERT IGNORE INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(211, '000000', '项目填报类型', 'rpm_period_record_mode', 103, 1, NOW(), NULL, NULL, '月度/阶段');

INSERT IGNORE INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(21101, '000000', 1, '月度填报', 'MONTHLY', 'rpm_period_record_mode', '', 'primary', 'Y', 103, 1, NOW(), NULL, NULL, ''),
(21102, '000000', 2, '阶段填报', 'PHASE', 'rpm_period_record_mode', '', 'success', 'N', 103, 1, NOW(), NULL, NULL, '');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1910, '月度阶段填报', 1700, 12, 'periodRecord', 'rpm/project/periodRecord/index', '', 1, 0, 'C', '0', '0', 'rpm:periodRecord:list', 'date', 103, 1, NOW(), NULL, NULL, '月度与阶段执行情况采集'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1910 OR component = 'rpm/project/periodRecord/index');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1911, '填报查询', 1910, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:periodRecord:query', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1911);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1912, '填报新增', 1910, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:periodRecord:add', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1912);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1913, '填报修改', 1910, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:periodRecord:edit', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1913);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1914, '填报删除', 1910, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:periodRecord:remove', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1914);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id FROM sys_menu WHERE perms IN (
  'rpm:periodRecord:list','rpm:periodRecord:query','rpm:periodRecord:add','rpm:periodRecord:edit','rpm:periodRecord:remove'
);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_role_menu WHERE role_id = 2001;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_role_menu WHERE role_id = 2002;
