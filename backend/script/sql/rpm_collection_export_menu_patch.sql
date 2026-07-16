-- ============================================================================================
-- 经费/成果「归集导出」按钮权限（菜单草稿）
-- 执行库：ry_vue_5.x（主库）
-- 前置：已执行 rpm_budget_menu_patch / rpm_achievement_menu_patch（菜单 1750、1740 已存在）
-- 权限：rpm:budget:export、rpm:achievement:export
-- ============================================================================================

INSERT IGNORE INTO sys_menu VALUES
(1755, '经费归集导出', 1750, 5, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budget:export', '#', 103, 1, sysdate(), NULL, NULL, '导出经费归集 Excel（与总览口径一致）');

INSERT IGNORE INTO sys_menu VALUES
(1745, '成果归集导出', 1740, 5, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:achievement:export', '#', 103, 1, sysdate(), NULL, NULL, '导出成果归集 Excel（与统计口径一致）');
