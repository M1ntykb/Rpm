SELECT menu_id, perms FROM sys_menu WHERE menu_id IN (1745,1755) OR perms IN ('rpm:budget:export','rpm:achievement:export');
SELECT COUNT(*) AS flow_definition_table FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'flow_definition';
SELECT id, flow_code, flow_name, is_publish FROM flow_definition WHERE flow_code IN ('rpm_project_approval','rpm_project_status_request') ORDER BY flow_code;
