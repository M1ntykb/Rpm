-- 工时报表模块已下线：本脚本改为清理菜单，避免历史同步误建回 1915/1916。
-- 原 INSERT 逻辑已废弃，请勿再新增 timesheetReport 菜单。

SET NAMES utf8mb4;

DELETE FROM sys_role_menu WHERE menu_id IN (1915, 1916);
DELETE FROM sys_menu
 WHERE menu_id IN (1915, 1916)
    OR path = 'timesheetReport'
    OR component LIKE '%timesheetReport%';
