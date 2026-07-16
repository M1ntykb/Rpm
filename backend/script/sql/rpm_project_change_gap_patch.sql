-- 从库 rpm_research_project：字段变更申请扩展（超期延期 + 成员快照已在 JSON 中）
-- 幂等：按列存在性判断后 ALTER

SET @db := DATABASE();

SELECT COUNT(*) INTO @col_overdue FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'rpm_project_change' AND COLUMN_NAME = 'is_overdue_extension';
SET @sql_overdue := IF(@col_overdue = 0,
    'ALTER TABLE rpm_project_change ADD COLUMN is_overdue_extension char(1) DEFAULT ''0'' COMMENT ''是否超期延期申请（0否 1是）'' AFTER remark',
    'SELECT ''skip is_overdue_extension''');
PREPARE stmt FROM @sql_overdue; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SELECT COUNT(*) INTO @col_reason FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'rpm_project_change' AND COLUMN_NAME = 'overdue_reason';
SET @sql_reason := IF(@col_reason = 0,
    'ALTER TABLE rpm_project_change ADD COLUMN overdue_reason varchar(500) DEFAULT NULL COMMENT ''超期延期原因'' AFTER is_overdue_extension',
    'SELECT ''skip overdue_reason''');
PREPARE stmt FROM @sql_reason; EXECUTE stmt; DEALLOCATE PREPARE stmt;
