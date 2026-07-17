-- ============================================================================================
-- 账单上传：适配报销单 / 外币收据等多样化凭证字段
-- 执行库：slave（rpm_research_project）
-- ============================================================================================

SET @c1 := (SELECT COUNT(1) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_invoice_record' AND COLUMN_NAME = 'summary');
SET @ddl1 := IF(@c1 = 0,
    'ALTER TABLE rpm_invoice_record ADD COLUMN summary varchar(500) DEFAULT NULL COMMENT ''摘要/费用说明'' AFTER subject_name',
    'SELECT 1');
PREPARE s1 FROM @ddl1; EXECUTE s1; DEALLOCATE PREPARE s1;

SET @c2 := (SELECT COUNT(1) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_invoice_record' AND COLUMN_NAME = 'currency');
SET @ddl2 := IF(@c2 = 0,
    'ALTER TABLE rpm_invoice_record ADD COLUMN currency varchar(16) DEFAULT ''CNY'' COMMENT ''币别'' AFTER amount_with_tax',
    'SELECT 1');
PREPARE s2 FROM @ddl2; EXECUTE s2; DEALLOCATE PREPARE s2;

SET @c3 := (SELECT COUNT(1) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_invoice_record' AND COLUMN_NAME = 'payment_method');
SET @ddl3 := IF(@c3 = 0,
    'ALTER TABLE rpm_invoice_record ADD COLUMN payment_method varchar(64) DEFAULT NULL COMMENT ''支付方式'' AFTER currency',
    'SELECT 1');
PREPARE s3 FROM @ddl3; EXECUTE s3; DEALLOCATE PREPARE s3;

SET @c4 := (SELECT COUNT(1) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_invoice_record' AND COLUMN_NAME = 'dept_name');
SET @ddl4 := IF(@c4 = 0,
    'ALTER TABLE rpm_invoice_record ADD COLUMN dept_name varchar(100) DEFAULT NULL COMMENT ''报销/申请部门'' AFTER payment_method',
    'SELECT 1');
PREPARE s4 FROM @ddl4; EXECUTE s4; DEALLOCATE PREPARE s4;
