-- ============================================================================================
-- 经费管理综合看板 + 成果归集中心 菜单与权限
-- 执行库：ry_vue_5.x
-- 前置：已执行 rpm_project_menu_dict.sql（1700 科研管理目录）
-- ============================================================================================

-- 经费管理（综合看板，独立菜单）
INSERT IGNORE INTO sys_menu VALUES
(1830, '经费管理', 1700, 12, 'budgetManage', 'rpm/project/budgetManage/index', '', 1, 0, 'C', '0', '0', 'rpm:budgetManage:list', 'dataBoard', 103, 1, sysdate(), NULL, NULL, '项目经费总览与版本快照，跳转维护预算/明细/执行');
INSERT IGNORE INTO sys_menu VALUES
(1831, '经费看板查询', 1830, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budgetManage:query', '#', 103, 1, sysdate(), NULL, NULL, '');

-- 成果归集中心（只读汇览与导出，登记仍在「成果登记」）
INSERT IGNORE INTO sys_menu VALUES
(1840, '成果归集', 1700, 13, 'achievementCollection', 'rpm/project/achievementCollection/index', '', 1, 0, 'C', '0', '0', 'rpm:achievementCollection:list', 'histogram', 103, 1, sysdate(), NULL, NULL, '按项目归集统计与清单导出');
INSERT IGNORE INTO sys_menu VALUES
(1841, '归集查询', 1840, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:achievementCollection:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1842, '归集导出', 1840, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:achievementCollection:export', '#', 103, 1, sysdate(), NULL, NULL, '');
