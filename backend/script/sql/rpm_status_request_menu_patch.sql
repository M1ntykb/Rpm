-- 主库：项目状态变更申请菜单与权限（menu_id 1820~1823）
-- 执行库：ry_vue_5.x / base_hk_project_v2

INSERT IGNORE INTO sys_menu VALUES
(1820, '状态变更申请', 1700, 11, 'statusRequest', 'rpm/project/statusRequest/index', '', 1, 0, 'C', '0', '0', 'rpm:statusReq:list', 'switch', 103, 1, sysdate(), NULL, NULL, '在研项目生命周期状态变更申请');
INSERT IGNORE INTO sys_menu VALUES
(1821, '状态变更查询', 1820, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:statusReq:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1822, '状态变更提交', 1820, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:statusReq:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1823, '状态变更审批', 1820, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:statusReq:approve', '#', 103, 1, sysdate(), NULL, NULL, '科研管理员审批');
