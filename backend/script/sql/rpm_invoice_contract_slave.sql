-- ============================================================================================
-- 发票识别记录 + 项目合同 + 预算执行发票关联列
-- 执行库：slave（rpm_research_project）
-- ============================================================================================

CREATE TABLE IF NOT EXISTS rpm_invoice_record
(
    invoice_id           bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id            varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id           bigint(20)     NOT NULL                   COMMENT '项目ID',
    undertaking_dept_id  bigint(20)     DEFAULT NULL               COMMENT '承担部门（冗余，数据权限）',
    leader_user_id       bigint(20)     DEFAULT NULL               COMMENT '项目负责人（冗余，数据权限）',
    budget_execution_id  bigint(20)     DEFAULT NULL               COMMENT '关联预算执行ID',
    oss_id               bigint(20)     DEFAULT NULL               COMMENT '发票附件OSS ID',
    invoice_type         varchar(64)    DEFAULT NULL               COMMENT '发票类型',
    invoice_code         varchar(32)    DEFAULT NULL               COMMENT '发票代码',
    invoice_number       varchar(64)    DEFAULT NULL               COMMENT '发票号码',
    invoice_date         date           DEFAULT NULL               COMMENT '开票日期',
    check_code           varchar(64)    DEFAULT NULL               COMMENT '校验码',
    tax_amount           decimal(18, 2) DEFAULT NULL               COMMENT '税额（元）',
    amount_with_tax      decimal(18, 2) DEFAULT NULL               COMMENT '价税合计（元）',
    buyer_name           varchar(200)   DEFAULT NULL               COMMENT '购方名称',
    seller_name          varchar(200)   DEFAULT NULL               COMMENT '销方名称',
    collect_method       varchar(20)    DEFAULT 'UPLOAD'           COMMENT '采集方式 UPLOAD/OCR/XML/EXTERNAL',
    parse_status         varchar(20)    DEFAULT 'SUCCESS'          COMMENT '解析状态 SUCCESS/PARTIAL/FAILED',
    parse_message        varchar(500)   DEFAULT NULL               COMMENT '解析说明',
    raw_text             varchar(2000)  DEFAULT NULL               COMMENT '原始识别文本截断',
    remark               varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept          bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by            bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time          datetime                                  COMMENT '创建时间',
    update_by            bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time          datetime                                  COMMENT '更新时间',
    del_flag             char(1)        DEFAULT '0'                COMMENT '删除标志（0代表存在 1代表删除）',
    PRIMARY KEY (invoice_id),
    KEY idx_rpm_inv_project (project_id),
    KEY idx_rpm_inv_number (invoice_number),
    KEY idx_rpm_inv_exec (budget_execution_id)
) ENGINE = innodb COMMENT = '科研项目发票识别记录';

CREATE TABLE IF NOT EXISTS rpm_project_contract
(
    contract_id              bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id                varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id               bigint(20)     NOT NULL                   COMMENT '项目ID',
    undertaking_dept_id      bigint(20)     DEFAULT NULL               COMMENT '承担部门（冗余，数据权限）',
    leader_user_id           bigint(20)     DEFAULT NULL               COMMENT '项目负责人（冗余，数据权限）',
    applicant_name           varchar(64)    DEFAULT NULL               COMMENT '申请人',
    apply_date               date           DEFAULT NULL               COMMENT '申请日期',
    contract_no              varchar(64)    DEFAULT NULL               COMMENT '合同编号',
    apply_dept_name          varchar(100)   DEFAULT NULL               COMMENT '申请部门',
    contract_name            varchar(200)   NOT NULL                   COMMENT '合同名称',
    legal_entity             varchar(200)   DEFAULT NULL               COMMENT '法人主体',
    party_a                  varchar(200)   DEFAULT NULL               COMMENT '甲方单位',
    party_b                  varchar(200)   DEFAULT NULL               COMMENT '乙方单位',
    amount_excl_tax          decimal(18, 2) DEFAULT NULL               COMMENT '不含税金额（元）',
    tax_rate                 decimal(8, 4)  DEFAULT NULL               COMMENT '合同税率（%）',
    amount_incl_tax          decimal(18, 2) DEFAULT NULL               COMMENT '含税金额（元）',
    currency                 varchar(16)    DEFAULT 'CNY'              COMMENT '币别',
    exchange_rate            decimal(18, 6) DEFAULT 1.000000           COMMENT '汇率',
    amount_cny               decimal(18, 2) DEFAULT NULL               COMMENT '人民币金额（元）',
    contract_type            varchar(32)    DEFAULT NULL               COMMENT '合同类型',
    contract_status          varchar(32)    DEFAULT 'DRAFT'            COMMENT '合同状态',
    start_date               date           DEFAULT NULL               COMMENT '开工/开始日期',
    end_date                 date           DEFAULT NULL               COMMENT '竣工/结束日期',
    sign_date                date           DEFAULT NULL               COMMENT '签订日期',
    party_a_contact          varchar(64)    DEFAULT NULL               COMMENT '甲方负责人',
    party_a_phone            varchar(64)    DEFAULT NULL               COMMENT '甲方联系方式',
    copies                   int            DEFAULT 2                  COMMENT '合同份数',
    main_clauses             varchar(2000)  DEFAULT NULL               COMMENT '合同主要条款',
    risk_assessment          varchar(2000)  DEFAULT NULL               COMMENT '内部风险评估情况',
    review_opinion_followup  varchar(2000)  DEFAULT NULL               COMMENT '评审组意见落实情况',
    stamped_uploaded         char(1)        DEFAULT '0'                COMMENT '是否已上传双章合同（0否 1是）',
    main_oss_id              bigint(20)     DEFAULT NULL               COMMENT '合同正文OSS',
    attachment_oss_ids       varchar(500)   DEFAULT NULL               COMMENT '附件OSS ID列表（逗号分隔）',
    remark                   varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept              bigint(20)     DEFAULT NULL               COMMENT '创建部门',
    create_by                bigint(20)     DEFAULT NULL               COMMENT '创建者',
    create_time              datetime                                  COMMENT '创建时间',
    update_by                bigint(20)     DEFAULT NULL               COMMENT '更新者',
    update_time              datetime                                  COMMENT '更新时间',
    del_flag                 char(1)        DEFAULT '0'                COMMENT '删除标志（0代表存在 1代表删除）',
    PRIMARY KEY (contract_id),
    KEY idx_rpm_ctr_project (project_id),
    KEY idx_rpm_ctr_no (contract_no),
    KEY idx_rpm_ctr_status (contract_status)
) ENGINE = innodb COMMENT = '科研项目合同台账';

SET @col_exists := (
    SELECT COUNT(1) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'rpm_budget_execution' AND COLUMN_NAME = 'invoice_record_id'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE rpm_budget_execution ADD COLUMN invoice_record_id bigint(20) DEFAULT NULL COMMENT ''关联发票识别记录ID'' AFTER execution_type, ADD COLUMN invoice_oss_id bigint(20) DEFAULT NULL COMMENT ''发票附件OSS ID'' AFTER invoice_record_id',
    'SELECT ''invoice columns already exist'' AS msg');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
