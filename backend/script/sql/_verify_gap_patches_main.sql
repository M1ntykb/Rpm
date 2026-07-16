SELECT 'main_status_dict' AS item, GROUP_CONCAT(dict_value ORDER BY dict_value) AS val
FROM sys_dict_data WHERE dict_type = 'rpm_project_status' AND dict_value IN ('TERMINATED', 'COMPLETED');

SELECT 'main_budget_exec_dict' AS item, COUNT(*) AS val
FROM sys_dict_data WHERE dict_type = 'rpm_budget_execution_type';

SELECT 'main_menu' AS item, CONCAT(menu_id, ':', menu_name, ':', perms) AS val
FROM sys_menu WHERE menu_id IN (1935, 1845, 1846, 1746, 1870, 1871, 1872, 1873)
ORDER BY menu_id;

SELECT 'main_flow_acceptance' AS item, CONCAT(flow_code, ':publish=', is_publish) AS val
FROM flow_definition WHERE flow_code = 'rpm_project_acceptance' AND del_flag = '0';

SELECT 'main_role_bind_2003_accept' AS item, COUNT(*) AS val
FROM sys_role_menu WHERE role_id = 2003 AND menu_id IN (1870, 1871, 1872, 1873);
