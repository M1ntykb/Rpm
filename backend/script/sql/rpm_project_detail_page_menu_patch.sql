-- ============================================================================================
-- 项目详情独立页隐藏菜单注册
-- 用途：项目管理抽屉「新窗口打开」/ 浏览器直达整页详情（/rpm/execution/projectDetail?projectId=xxx）
-- 说明：visible='1' 隐藏不出现在侧栏；参照 1875 项目里程碑详情的隐藏页先例
-- 执行库：ry_vue_5.x（主库）
-- 幂等：可重复执行
-- ============================================================================================

INSERT INTO sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, remark)
VALUES
    (2103, '项目详情', 2101, 99, 'projectDetail', 'rpm/project/manage/detail', '', 1, 0, 'C', '1', '0', 'rpm:project:list', '#', 100, 1, NOW(), '项目详情独立页（隐藏路由，新窗口展示）')
ON DUPLICATE KEY UPDATE
    menu_name = VALUES(menu_name),
    parent_id = VALUES(parent_id),
    path = VALUES(path),
    component = VALUES(component),
    visible = VALUES(visible),
    status = VALUES(status),
    perms = VALUES(perms),
    update_time = NOW();

-- 角色绑定与「项目管理」(1770) 保持一致
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
    (2001, 2103), (2002, 2103), (2003, 2103), (2004, 2103);

-- 校验
SELECT menu_id, parent_id, menu_name, path, component, visible, perms FROM sys_menu WHERE menu_id = 2103;
SELECT role_id, menu_id FROM sys_role_menu WHERE menu_id = 2103 ORDER BY role_id;
