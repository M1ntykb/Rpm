-- 从库 rpm_research_project。可重复执行；旧月报数据保留，新增列默认为 NULL。
SET @rpm_column_exists := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'rpm_project_period_record' AND column_name = 'report_from');
SET @rpm_statement := IF(@rpm_column_exists = 0, 'ALTER TABLE rpm_project_period_record ADD COLUMN report_from varchar(7) DEFAULT NULL COMMENT ''报告开始月份 YYYY-MM''', 'SELECT 1');
PREPARE rpm_stmt FROM @rpm_statement;
EXECUTE rpm_stmt;
DEALLOCATE PREPARE rpm_stmt;

SET @rpm_column_exists := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'rpm_project_period_record' AND column_name = 'report_to');
SET @rpm_statement := IF(@rpm_column_exists = 0, 'ALTER TABLE rpm_project_period_record ADD COLUMN report_to varchar(7) DEFAULT NULL COMMENT ''报告结束月份 YYYY-MM''', 'SELECT 1');
PREPARE rpm_stmt FROM @rpm_statement;
EXECUTE rpm_stmt;
DEALLOCATE PREPARE rpm_stmt;

SET @rpm_column_exists := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'rpm_project_period_record' AND column_name = 'source_snapshot');
SET @rpm_statement := IF(@rpm_column_exists = 0, 'ALTER TABLE rpm_project_period_record ADD COLUMN source_snapshot longtext DEFAULT NULL COMMENT ''预填来源固定快照 JSON''', 'SELECT 1');
PREPARE rpm_stmt FROM @rpm_statement;
EXECUTE rpm_stmt;
DEALLOCATE PREPARE rpm_stmt;
