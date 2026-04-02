-- ============================================================================================
-- 项目审批记录表扩展：补齐审批意见结构化字段
-- 执行库：rpm_research_project
-- ============================================================================================

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_approval'
          AND column_name = 'unit_opinion'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_approval ADD COLUMN unit_opinion varchar(2000) DEFAULT NULL COMMENT ''申报单位意见'' AFTER approval_opinion'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_approval'
          AND column_name = 'committee_opinion'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_approval ADD COLUMN committee_opinion varchar(2000) DEFAULT NULL COMMENT ''科技创新委员会（专家组）意见'' AFTER unit_opinion'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_approval'
          AND column_name = 'committee_director_opinion'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_approval ADD COLUMN committee_director_opinion varchar(2000) DEFAULT NULL COMMENT ''科技创新委员会主任意见'' AFTER committee_opinion'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project_approval'
          AND column_name = 'remark'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project_approval ADD COLUMN remark varchar(500) DEFAULT NULL COMMENT ''备注'' AFTER sort_order'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
