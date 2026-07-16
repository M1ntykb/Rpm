-- 项目字段变更申请 菜单与权限（主库）
-- 建议库：ry_vue_5.x
-- 说明：与 ruoyi 5.x sys_menu 字段对齐（无 route_name 列时使用本脚本）

-- 目录（挂在 科研管理 下）
-- 组件须为空字符串：非顶级目录的「菜单类型=M」由后端 SysMenu#getComponentInfo 解析为 ParentView（嵌套 router-view）。
-- 若误填 Layout，前端会再套一层整站 Layout，出现顶栏/侧栏/标签栏重复。
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (1930, '字段变更申请', 1700, 10, 'changeRequest', '', '', 1, 0, 'M', '0', '0', 'rpm:project:list', 'edit', 103, 1, NOW(), NULL, NULL, '项目字段变更申请目录')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), path = VALUES(path), component = VALUES(component), perms = VALUES(perms), status = '0';

-- 页面
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (1931, '字段变更申请列表', 1930, 1, 'index', 'rpm/project/changeRequest/index', '', 1, 0, 'C', '0', '0', 'rpm:changeReq:list', '#', 103, 1, NOW(), NULL, NULL, '字段变更申请页面')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), component = VALUES(component), perms = VALUES(perms), status = '0';

-- 按钮：查询 / 新增 / 审批
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (1932, '字段变更查询', 1931, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:changeReq:query', '#', 103, 1, NOW(), NULL, NULL, '按钮')
ON DUPLICATE KEY UPDATE perms = VALUES(perms), status = '0';

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (1933, '字段变更新增', 1931, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:changeReq:add', '#', 103, 1, NOW(), NULL, NULL, '按钮')
ON DUPLICATE KEY UPDATE perms = VALUES(perms), status = '0';

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (1934, '字段变更审批', 1931, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:changeReq:approve', '#', 103, 1, NOW(), NULL, NULL, '按钮')
ON DUPLICATE KEY UPDATE perms = VALUES(perms), status = '0';

-- 角色绑定（2001 专员、2002 负责人、2003 管理员）
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2001, 1930), (2001, 1931), (2001, 1932), (2001, 1933),
  (2002, 1930), (2002, 1931), (2002, 1932), (2002, 1933),
  (2003, 1930), (2003, 1931), (2003, 1932), (2003, 1933), (2003, 1934);
