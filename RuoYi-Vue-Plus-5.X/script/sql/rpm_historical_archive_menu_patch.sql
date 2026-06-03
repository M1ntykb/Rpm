-- ============================================================================================
-- 历史项目归档菜单与权限（主库 sys_menu）
-- menu_id 使用 1880–1886，避免与审批管理(1780)冲突
-- 幂等：可重复执行
-- ============================================================================================

-- 清理误挂到审批管理(1780)下的历史归档按钮（旧版补丁撞号产物）
DELETE FROM sys_role_menu WHERE menu_id IN (1784, 1785, 1786);
DELETE FROM sys_menu WHERE menu_id IN (1784, 1785, 1786) AND perms LIKE 'rpm:projectArchive:%';

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1880, '历史项目归档', 1700, 10, 'historicalArchive', 'rpm/project/historicalArchive/index', '', 1, 0, 'C', '0', '0', 'rpm:projectArchive:list', 'documentation', 103, 1, SYSDATE(), NULL, NULL, '历史项目补录与资料补全'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1880);

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1881, '历史归档查询', 1880, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectArchive:query', '#', 103, 1, SYSDATE(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1881);

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1882, '历史归档新增', 1880, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectArchive:add', '#', 103, 1, SYSDATE(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1882);

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1883, '历史归档修改', 1880, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectArchive:edit', '#', 103, 1, SYSDATE(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1883);

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1884, '历史归档确认', 1880, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectArchive:confirm', '#', 103, 1, SYSDATE(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1884);

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1885, '历史归档删除', 1880, 5, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectArchive:remove', '#', 103, 1, SYSDATE(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1885);

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1886, '结题资料补全', 1880, 6, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:projectArchive:supplement', '#', 103, 1, SYSDATE(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1886);

-- 超级管理员 + RPM 演示角色
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 1, 1880 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 1, 1881 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 1, 1882 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 1, 1883 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 1, 1884 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 1, 1885 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 1, 1886 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1880 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1881 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1882 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1883 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1884 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1885 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1886 FROM DUAL;
