-- 删除工时报表模块菜单（主库）
SET NAMES utf8mb4;
USE `ry_vue_5.x`;

DELETE FROM sys_role_menu WHERE menu_id IN (1915, 1916);
DELETE FROM sys_menu WHERE menu_id IN (1915, 1916)
   OR path = 'timesheetReport'
   OR component LIKE '%timesheetReport%';
