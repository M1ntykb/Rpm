-- ============================================================================================
-- 项目终止 / 系统完结状态字典补数
-- 执行库：ry_vue_5.x
-- 说明：TERMINATED=在研项目主动终止；COMPLETED=结题完结（submitComplete 写入）
-- ============================================================================================

INSERT INTO sys_dict_data
SELECT 20030, '000000', 9, '已终止', 'TERMINATED', 'rpm_project_status', 'rpm-project-status-terminated', 'danger', 'N', 103, 1, sysdate(), NULL, NULL, '在研项目主动终止'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_project_status' AND dict_value = 'TERMINATED');

-- dict_code 20031/20032 在本库已被其他字典占用，COMPLETED 使用 20033
INSERT INTO sys_dict_data
SELECT 20035, '000000', 11, '已完结', 'COMPLETED', 'rpm_project_status', 'rpm-project-status-completed', 'success', 'N', 103, 1, sysdate(), NULL, NULL, '在研项目结题完结（系统完结）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_project_status' AND dict_value = 'COMPLETED');

-- 项目终止按钮权限（与 RpmProjectController.submitTerminate 对齐）
-- 注：1796 已被「项目导出」占用，使用 1935
INSERT IGNORE INTO sys_menu VALUES
(1935, '项目终止', 1701, 9, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:submitTerminate', '#', 103, 1, sysdate(), NULL, NULL, '在研项目主动终止');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2001, 1935 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2002, 1935 FROM DUAL;
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) SELECT 2003, 1935 FROM DUAL;
