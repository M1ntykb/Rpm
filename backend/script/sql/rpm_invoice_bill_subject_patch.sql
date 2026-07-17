-- ============================================================================================
-- 账单上传：预算科目分类字段（申报经费预算表叶子科目）
-- 执行库：slave（rpm_research_project）
-- ============================================================================================

SET @col_exists := (
    SELECT COUNT(1) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_invoice_record' AND COLUMN_NAME = 'subject_code'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE rpm_invoice_record ADD COLUMN subject_code varchar(32) DEFAULT NULL COMMENT ''账单分类科目编码（申报经费预算表）'' AFTER seller_name, ADD COLUMN subject_name varchar(200) DEFAULT NULL COMMENT ''账单分类科目名称'' AFTER subject_code, ADD KEY idx_rpm_inv_subject (subject_code)',
    'SELECT ''subject columns already exist'' AS msg');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
