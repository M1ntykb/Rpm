-- =============================================================================
-- 远程从库验证（执行库：rpm_research_project）
-- 全部为 SELECT / SHOW。
-- =============================================================================

-- 1) 状态变更申请表存在且含流程实例列
SELECT TABLE_NAME
FROM information_schema.TABLES
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME = 'rpm_project_status_request';

SHOW COLUMNS FROM rpm_project_status_request LIKE 'flow_instance_id';

-- 2) 里程碑扩展列（进度跟踪）
SHOW COLUMNS FROM rpm_project_milestone LIKE 'milestone_type';
SHOW COLUMNS FROM rpm_project_milestone LIKE 'report_period';
SHOW COLUMNS FROM rpm_project_milestone LIKE 'document_url';
SHOW COLUMNS FROM rpm_project_milestone LIKE 'attachment_oss_ids';
