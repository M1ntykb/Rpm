-- 主库 ry_vue_5.x 健康检查（只读）
SELECT 'MAIN_DB' AS scope, DATABASE() AS db_name;
SELECT COUNT(*) AS sys_user_cnt FROM sys_user WHERE del_flag = '0';
SELECT COUNT(*) AS sys_menu_cnt FROM sys_menu;
SELECT menu_id, perms FROM sys_menu WHERE menu_id IN (1820,1755,1745,1795) ORDER BY menu_id;
SELECT dict_id, dict_type FROM sys_dict_type WHERE dict_type = 'rpm_milestone_type';

SELECT id, flow_code, flow_name, is_publish, version, tenant_id
FROM flow_definition
WHERE flow_code IN ('rpm_project_approval', 'rpm_project_status_request')
ORDER BY flow_code, id;
