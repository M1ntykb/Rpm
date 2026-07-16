-- ============================================================================================
-- 成果发布门户字段
-- 执行库：slave（rpm_achievement 在从库）
-- ============================================================================================

SET @pub_flag_exists := (
    SELECT COUNT(1) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_achievement' AND COLUMN_NAME = 'is_published'
);
SET @ddl1 := IF(@pub_flag_exists = 0,
    'ALTER TABLE rpm_achievement ADD COLUMN is_published char(1) NOT NULL DEFAULT ''0'' COMMENT ''是否已发布（0否1是）'' AFTER remark',
    'SELECT ''is_published already exists'' AS msg');
PREPARE stmt1 FROM @ddl1;
EXECUTE stmt1;
DEALLOCATE PREPARE stmt1;

SET @pub_time_exists := (
    SELECT COUNT(1) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_achievement' AND COLUMN_NAME = 'publish_time'
);
SET @ddl2 := IF(@pub_time_exists = 0,
    'ALTER TABLE rpm_achievement ADD COLUMN publish_time datetime DEFAULT NULL COMMENT ''门户发布时间'' AFTER is_published',
    'SELECT ''publish_time already exists'' AS msg');
PREPARE stmt2 FROM @ddl2;
EXECUTE stmt2;
DEALLOCATE PREPARE stmt2;
