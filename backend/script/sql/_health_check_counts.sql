SELECT 'export_menu_rows' AS k, COUNT(1) AS v FROM sys_menu WHERE perms IN ('rpm:budget:export','rpm:achievement:export');
SELECT 'flow_status_req' AS k, COUNT(1) AS v FROM flow_definition WHERE flow_code = 'rpm_project_status_request';
SELECT 'flow_project_approval' AS k, COUNT(1) AS v FROM flow_definition WHERE flow_code = 'rpm_project_approval';
