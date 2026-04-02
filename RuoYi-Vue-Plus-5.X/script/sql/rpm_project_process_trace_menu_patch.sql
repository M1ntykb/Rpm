-- 流程与留痕聚合页菜单（科研管理 parent_id=1700，权限复用 rpm:project:list / rpm:project:query）

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1920, '流程留痕', 1700, 13, 'processTrace', 'rpm/project/processTrace/index', '', 1, 0, 'C', '0', '0', 'rpm:project:list', 'documentation', 103, 1, NOW(), NULL, NULL, '项目结构化变更履历与预/正式申报审批留痕时间线（只读）'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1920 OR component = 'rpm/project/processTrace/index');

INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1921, '流程留痕查询', 1920, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:query', '#', 103, 1, NOW(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 1920 AND perms = 'rpm:project:query');

-- 与 rpm_master_period_record_only 等脚本一致：科研角色 2001/2002/2003 绑定新菜单（若贵司 role_id 不同请改后再执行）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(2001, 1920), (2001, 1921),
(2002, 1920), (2002, 1921),
(2003, 1920), (2003, 1921);
