-- 从库 rpm_research_project 健康检查（只读）
SELECT 'SLAVE_DB' AS scope, DATABASE() AS db_name;
SELECT COUNT(*) AS rpm_project_cnt FROM rpm_project WHERE del_flag = '0';
SELECT COUNT(*) AS milestone_tbl FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'rpm_project_milestone';
SELECT COUNT(*) AS status_req_tbl FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = 'rpm_project_status_request';
SHOW COLUMNS FROM rpm_project_status_request LIKE 'flow_instance_id';
