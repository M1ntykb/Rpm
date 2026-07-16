-- 一次性核验：概要设计差距补丁（从库 + 主库请分两次 SOURCE）
SELECT 'slave_change_cols' AS item,
       (SELECT GROUP_CONCAT(COLUMN_NAME) FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_project_change'
          AND COLUMN_NAME IN ('is_overdue_extension', 'overdue_reason')) AS val;

SELECT 'slave_acceptance_table' AS item,
       (SELECT COUNT(*) FROM information_schema.TABLES
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_project_acceptance') AS val;

SELECT 'slave_achv_cols' AS item,
       (SELECT GROUP_CONCAT(COLUMN_NAME) FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_achievement'
          AND COLUMN_NAME IN ('is_published', 'publish_time')) AS val;

SELECT 'slave_exec_type_col' AS item,
       (SELECT COUNT(*) FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_budget_execution'
          AND COLUMN_NAME = 'execution_type') AS val;
