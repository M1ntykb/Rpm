-- 主库：项目验收评审菜单与权限（menu_id 1870~1873）
-- 执行库：ry_vue_5.x / base_hk_project_v2

INSERT IGNORE INTO sys_menu VALUES
(1870, '验收评审申请', 1700, 12, 'acceptance', 'rpm/project/acceptance/index', '', 1, 0, 'C', '0', '0', 'rpm:acceptance:list', 'checkbox', 103, 1, sysdate(), NULL, NULL, '在研项目验收评审申请，结题前须至少一条已通过记录');
INSERT IGNORE INTO sys_menu VALUES
(1871, '验收评审查询', 1870, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:acceptance:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1872, '验收评审提交', 1870, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:acceptance:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1873, '验收评审审批', 1870, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:acceptance:approve', '#', 103, 1, sysdate(), NULL, NULL, '科研管理员审批');
