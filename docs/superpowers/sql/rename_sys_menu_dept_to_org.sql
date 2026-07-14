-- 侧栏「部门管理」更名为「组织管理」（主库）
UPDATE sys_menu
SET menu_name = '组织管理'
WHERE menu_id = 103
  AND path = 'dept';
