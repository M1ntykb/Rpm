-- 修复：menu_id 1796 已被「项目导出」占用，改用 1935 挂载项目终止权限
INSERT IGNORE INTO sys_menu VALUES
(1935, '项目终止', 1701, 9, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:submitTerminate', '#', 103, 1, sysdate(), NULL, NULL, '在研项目主动终止');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1935 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2002, 1935 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2003, 1935 FROM DUAL;

-- COMPLETED 字典：若 dict_value 已存在则跳过；若仅 dict_id 冲突则按 value 补
INSERT INTO sys_dict_data
SELECT 20031, '000000', 10, '已完结', 'COMPLETED', 'rpm_project_status', 'rpm-project-status-completed', 'success', 'N', 103, 1, sysdate(), NULL, NULL, '在研项目结题完结（系统完结）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_project_status' AND dict_value = 'COMPLETED');
