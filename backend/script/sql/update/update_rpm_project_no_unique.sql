-- 幂等：为 rpm_project.project_no 补租户内唯一约束（FIND-11）。
-- 若已存在 uk_rpm_project_no 则跳过；若历史数据有重复编号，本脚本会失败，需先清洗。
SET @exist := (
  SELECT COUNT(1)
  FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'rpm_project'
    AND index_name = 'uk_rpm_project_no'
);
SET @sql := IF(@exist = 0,
  'ALTER TABLE rpm_project ADD UNIQUE KEY uk_rpm_project_no (tenant_id, project_no)',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
