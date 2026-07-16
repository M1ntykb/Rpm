-- ============================================================================================
-- 预算执行双通道：日常报销 / 统一报销
-- 执行库：slave（rpm_budget_execution 在从库）
-- ============================================================================================

SET @col_exists := (
    SELECT COUNT(1) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_budget_execution' AND COLUMN_NAME = 'execution_type'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE rpm_budget_execution ADD COLUMN execution_type varchar(20) NOT NULL DEFAULT ''DAILY'' COMMENT ''执行通道（DAILY日常报销/UNIFIED统一报销）'' AFTER summary',
    'SELECT ''execution_type already exists'' AS msg');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO sys_dict_type
SELECT 215, '000000', '预算执行通道', 'rpm_budget_execution_type', 103, 1, sysdate(), NULL, NULL, '科研-经费执行报销通道'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'rpm_budget_execution_type');

INSERT INTO sys_dict_data
SELECT 20150, '000000', 1, '日常报销', 'DAILY', 'rpm_budget_execution_type', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_budget_execution_type' AND dict_value = 'DAILY');

INSERT INTO sys_dict_data
SELECT 20151, '000000', 2, '统一报销', 'UNIFIED', 'rpm_budget_execution_type', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_budget_execution_type' AND dict_value = 'UNIFIED');
