-- 从库 rpm_research_project：变更申请业务类型（字段变更 / 归集报批）
-- 幂等：按列存在性判断后 ALTER

SET @db := DATABASE();

SELECT COUNT(*) INTO @col_kind FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'rpm_project_change' AND COLUMN_NAME = 'change_kind';
SET @sql_kind := IF(@col_kind = 0,
    'ALTER TABLE rpm_project_change ADD COLUMN change_kind varchar(32) NOT NULL DEFAULT ''FIELD_CHANGE'' COMMENT ''FIELD_CHANGE/COLLECTION_SUBMIT'' AFTER change_content',
    'SELECT ''skip change_kind''');
PREPARE stmt FROM @sql_kind; EXECUTE stmt; DEALLOCATE PREPARE stmt;
