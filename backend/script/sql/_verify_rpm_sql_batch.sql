-- 核验：主库菜单 + 从库表
SELECT menu_id, menu_name, perms FROM sys_menu WHERE menu_id BETWEEN 1820 AND 1823 ORDER BY menu_id;
SELECT dict_id, dict_type FROM sys_dict_type WHERE dict_type = 'rpm_milestone_type';

SELECT COUNT(*) AS status_request_table FROM information_schema.tables
  WHERE table_schema = DATABASE() AND table_name = 'rpm_project_status_request';
