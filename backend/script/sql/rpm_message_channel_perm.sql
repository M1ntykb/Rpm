-- RPM 消息通道专用权限串（2026-08-04 安全整改）
-- 背景：RpmMessageController 原借用 rpm:periodRecord:query/edit 权限串（语义不符），
--       已改为 rpm:message:channel:query / rpm:message:channel:test，本脚本补齐菜单权限与角色授权。
-- 幂等：按 perms 判重；menu_id 1980/1981 选用未占用段（已确认 1900-1975 段内无冲突）。
-- 执行：mysql -uroot -p ry_vue_5.x < script/sql/rpm_message_channel_perm.sql（主库）

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1980, '通道状态查询', 1899, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:message:channel:query', '#', 103, 1, NOW(), NULL, NULL, 'RPM消息通道联调状态查询（运维）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'rpm:message:channel:query');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1981, '通道测试投递', 1899, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:message:channel:test', '#', 103, 1, NOW(), NULL, NULL, 'RPM消息通道测试投递（仅发当前用户）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'rpm:message:channel:test');

-- 部门负责人 / 科研管理员授予通道权限（超级管理员 *:*:* 天然豁免；科研专员 2001 不授）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_menu WHERE perms IN ('rpm:message:channel:query', 'rpm:message:channel:test');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_menu WHERE perms IN ('rpm:message:channel:query', 'rpm:message:channel:test');
