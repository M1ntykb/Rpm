-- ============================================================================================
-- 项目申报表单字段细化补丁（对齐《科研项目申报表》）
-- 执行库：rpm_research_project
-- ============================================================================================

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project'
          AND column_name = 'background_necessity'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN background_necessity text COMMENT ''研究背景、目的、意义与必要性'' AFTER research_summary'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project'
          AND column_name = 'research_foundation'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN research_foundation text COMMENT ''研究工作基础及条件'' AFTER background_necessity'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project'
          AND column_name = 'progress_plan'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN progress_plan text COMMENT ''项目进度安排'' AFTER research_foundation'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project'
          AND column_name = 'technical_route'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN technical_route text COMMENT ''研究方法与技术路线'' AFTER expected_target'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project'
          AND column_name = 'innovation_points'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN innovation_points text COMMENT ''创新点及关键技术问题'' AFTER technical_route'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_project'
          AND column_name = 'expected_benefits'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN expected_benefits text COMMENT ''预期经济/社会效益与成果应用'' AFTER innovation_points'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 《科技研发项目申报表》封面：填报单位、填报日期、申请经费（总经费仍用 total_budget_amount，单位元）
SET @ddl = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'rpm_project' AND column_name = 'reporting_unit'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN reporting_unit varchar(200) DEFAULT NULL COMMENT ''填报单位（如分公司/中心名称）'' AFTER undertaking_dept_id'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'rpm_project' AND column_name = 'apply_fill_date'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN apply_fill_date date DEFAULT NULL COMMENT ''申报表填报日期'' AFTER plan_end_date'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = DATABASE() AND table_name = 'rpm_project' AND column_name = 'applied_budget_amount'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_project ADD COLUMN applied_budget_amount decimal(18,2) DEFAULT NULL COMMENT ''申请经费（元，申报表常为万元需换算）'' AFTER total_budget_amount'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 校验
SELECT
    COLUMN_NAME,
    DATA_TYPE,
    COLUMN_COMMENT
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'rpm_project'
  AND column_name IN (
      'background_necessity',
      'research_foundation',
      'progress_plan',
      'technical_route',
      'innovation_points',
      'expected_benefits',
      'reporting_unit',
      'apply_fill_date',
      'applied_budget_amount'
  )
ORDER BY ordinal_position;
