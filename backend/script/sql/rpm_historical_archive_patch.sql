-- ============================================================================================
-- 历史项目归档：rpm_project 扩展字段
-- 执行库：rpm_research_project（从库）
-- 幂等：可重复执行
-- 字典请执行主库：rpm_historical_archive_dict_patch.sql
-- ============================================================================================

SET @ddl = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'rpm_project' AND column_name = 'entry_source'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN entry_source varchar(16) NOT NULL DEFAULT ''SYSTEM'' COMMENT ''录入来源（SYSTEM/HISTORICAL）'' AFTER apply_attachment_oss_ids'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'rpm_project' AND column_name = 'archive_confirm_time'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN archive_confirm_time datetime DEFAULT NULL COMMENT ''历史归档确认时间'' AFTER entry_source'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'rpm_project' AND column_name = 'archive_confirm_by'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN archive_confirm_by bigint(20) DEFAULT NULL COMMENT ''历史归档确认人'' AFTER archive_confirm_time'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
