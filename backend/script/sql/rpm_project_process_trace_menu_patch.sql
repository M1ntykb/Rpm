-- 过程记录页菜单（科研管理 parent_id=1700）
-- 新环境：本脚本即可；已有「流程留痕」旧权限环境请再执行 rpm_process_record_menu_patch.sql
-- mysql ... --default-character-set=utf8mb4 ry_vue_5.x < rpm_project_process_trace_menu_patch.sql

SET NAMES utf8mb4;

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1920, '过程记录', 1700, 13, 'processTrace', 'rpm/project/processTrace/index', '', 1, 0, 'C', '0', '0', 'rpm:processRecord:list', 'documentation', 103, 1, NOW(), NULL, NULL, '项目运行期操作时间线（只读聚合）；编辑/导出仅超级管理员'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1920 OR component = 'rpm/project/processTrace/index');

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1921, '过程记录查询', 1920, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:processRecord:query', '#', 103, 1, NOW(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1921 OR (parent_id = 1920 AND perms = 'rpm:processRecord:query'));

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1922, '过程记录编辑', 1920, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:processRecord:edit', '#', 103, 1, NOW(), NULL, NULL, '过程记录导出等管理操作，仅超级管理员'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1922);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(2001, 1920), (2001, 1921),
(2002, 1920), (2002, 1921),
(2003, 1920), (2003, 1921);
