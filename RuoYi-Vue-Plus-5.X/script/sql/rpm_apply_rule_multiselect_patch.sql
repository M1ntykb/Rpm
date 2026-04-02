-- ============================================================================================
-- 申报规则多选改造：项目类别、适用阶段从单值改为一对多关系
-- 执行库：rpm_research_project
-- ============================================================================================

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_apply_rule'
          AND column_name = 'project_category'
    ),
    'ALTER TABLE rpm_apply_rule MODIFY project_category char(1) NULL COMMENT ''兼容旧字段，改用关系表''',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_apply_rule'
          AND column_name = 'apply_stage'
    ),
    'ALTER TABLE rpm_apply_rule MODIFY apply_stage char(1) NULL COMMENT ''兼容旧字段，改用关系表''',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS rpm_apply_rule_category
(
    id               bigint(20)      NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id        varchar(20)     NOT NULL DEFAULT '000000' COMMENT '租户编号',
    rule_id          bigint(20)      NOT NULL                COMMENT '规则ID',
    project_category char(1)         NOT NULL                COMMENT '项目类别（A/B/C）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_rpm_rule_cat (rule_id, project_category),
    KEY idx_rpm_rule_cat (project_category, rule_id)
) ENGINE = innodb COMMENT = '申报规则-项目类别关系表';

CREATE TABLE IF NOT EXISTS rpm_apply_rule_stage
(
    id               bigint(20)      NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id        varchar(20)     NOT NULL DEFAULT '000000' COMMENT '租户编号',
    rule_id          bigint(20)      NOT NULL                COMMENT '规则ID',
    apply_stage      char(1)         NOT NULL                COMMENT '适用阶段（1预申报 2正式申报）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_rpm_rule_stage (rule_id, apply_stage),
    KEY idx_rpm_rule_stage (apply_stage, rule_id)
) ENGINE = innodb COMMENT = '申报规则-适用阶段关系表';

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_apply_rule_category'
          AND column_name = 'tenant_id'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_apply_rule_category ADD COLUMN tenant_id varchar(20) NOT NULL DEFAULT ''000000'' COMMENT ''租户编号'' AFTER id'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = DATABASE()
          AND table_name = 'rpm_apply_rule_stage'
          AND column_name = 'tenant_id'
    ),
    'SELECT 1',
    'ALTER TABLE rpm_apply_rule_stage ADD COLUMN tenant_id varchar(20) NOT NULL DEFAULT ''000000'' COMMENT ''租户编号'' AFTER id'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE rpm_apply_rule_category SET tenant_id = '000000' WHERE tenant_id IS NULL OR tenant_id = '';
UPDATE rpm_apply_rule_stage SET tenant_id = '000000' WHERE tenant_id IS NULL OR tenant_id = '';

INSERT IGNORE INTO rpm_apply_rule_category(tenant_id, rule_id, project_category)
SELECT IFNULL(tenant_id, '000000'), rule_id, project_category
FROM rpm_apply_rule
WHERE project_category IS NOT NULL
  AND project_category <> '';

INSERT IGNORE INTO rpm_apply_rule_stage(tenant_id, rule_id, apply_stage)
SELECT IFNULL(tenant_id, '000000'), rule_id, apply_stage
FROM rpm_apply_rule
WHERE apply_stage IS NOT NULL
  AND apply_stage <> '';
