-- ============================================================================================
-- 在研模块（预算执行）菜单与权限补丁
-- 执行库：ry_vue_5.x
-- 前置：已执行 rpm_project_menu_dict.sql
-- ============================================================================================

INSERT IGNORE INTO sys_menu VALUES
(1730, '预算执行', 1700, 5, 'budgetExecution', 'rpm/project/budgetExecution/index', '', 1, 0, 'C', '0', '0', 'rpm:budgetExec:list', 'money', 103, 1, sysdate(), NULL, NULL, '在研项目预算执行记录');
INSERT IGNORE INTO sys_menu VALUES
(1731, '预算执行查询', 1730, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budgetExec:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1732, '预算执行新增', 1730, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budgetExec:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1733, '预算执行修改', 1730, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budgetExec:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1734, '预算执行删除', 1730, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budgetExec:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
