-- ============================================================================================
-- 科研项目-申报扩展（申报计划 + 分类差异化校验）
-- 参考：金蝶科研产品介绍中的“项目申报计划发布、分类差异化管理、提交自动校验”
-- 在 rpm_research_project.sql 之后执行
-- ============================================================================================

-- ----------------------------
-- 1、项目申报计划（按年度/部门/类别发布）
-- ----------------------------
CREATE TABLE rpm_apply_plan
(
    plan_id               bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id             varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    plan_name             varchar(200)    NOT NULL                   COMMENT '计划名称',
    plan_year             int(4)          NOT NULL                   COMMENT '计划年度',
    plan_code             varchar(64)     DEFAULT NULL               COMMENT '计划编号（租户内唯一）',
    project_category      char(1)         NOT NULL                   COMMENT '适用项目类别（A/B/C）',
    undertaking_dept_id   bigint(20)      DEFAULT NULL               COMMENT '限定申报部门（为空表示全租户）',
    publish_time          datetime        DEFAULT NULL               COMMENT '发布时间',
    apply_start_time      datetime        NOT NULL                   COMMENT '申报开始时间',
    apply_end_time        datetime        NOT NULL                   COMMENT '申报截止时间',
    plan_status           char(1)         NOT NULL DEFAULT '0'       COMMENT '状态（0草稿 1已发布 2已截止 3已停用）',
    can_pre_apply         char(1)         NOT NULL DEFAULT 'Y'       COMMENT '是否允许预申报（Y/N）',
    can_formal_apply      char(1)         NOT NULL DEFAULT 'Y'       COMMENT '是否允许正式申报（Y/N）',
    annual_budget_limit   decimal(18, 2)  DEFAULT NULL               COMMENT '年度总预算上限（元）',
    single_budget_limit   decimal(18, 2)  DEFAULT NULL               COMMENT '单项目预算上限（元）',
    guide_content         text                                       COMMENT '申报指南内容',
    attachment_oss_ids    varchar(1000)   DEFAULT NULL               COMMENT '指南附件OSS ID，逗号分隔',
    remark                varchar(500)    DEFAULT NULL               COMMENT '备注',
    create_dept           bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by             bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time           datetime                                   COMMENT '创建时间',
    update_by             bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time           datetime                                   COMMENT '更新时间',
    del_flag              char(1)         DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (plan_id),
    UNIQUE KEY uk_rpm_apply_plan_code (tenant_id, plan_code),
    KEY idx_rpm_apply_plan_year (tenant_id, plan_year),
    KEY idx_rpm_apply_plan_status (tenant_id, plan_status)
) ENGINE = innodb COMMENT = '科研项目申报计划表';


-- ----------------------------
-- 2、项目与申报计划关联（一个项目在某个计划下发起）
-- ----------------------------
CREATE TABLE rpm_project_apply
(
    apply_id              bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id             varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    project_id            bigint(20)      NOT NULL                   COMMENT '项目ID',
    plan_id               bigint(20)      NOT NULL                   COMMENT '申报计划ID',
    apply_batch_no        varchar(64)     DEFAULT NULL               COMMENT '批次号',
    submit_count          int(11)         NOT NULL DEFAULT 0         COMMENT '提交次数',
    latest_submit_time    datetime        DEFAULT NULL               COMMENT '最近提交时间',
    latest_submit_stage   char(1)         DEFAULT '0'                COMMENT '最近提交阶段（0草稿 1预申报 2正式申报）',
    apply_channel         varchar(32)     DEFAULT NULL               COMMENT '申报渠道（ONLINE/OFFLINE/IMPORT）',
    remark                varchar(500)    DEFAULT NULL               COMMENT '备注',
    create_dept           bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by             bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time           datetime                                   COMMENT '创建时间',
    update_by             bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time           datetime                                   COMMENT '更新时间',
    del_flag              char(1)         DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (apply_id),
    UNIQUE KEY uk_rpm_project_apply (project_id, plan_id),
    KEY idx_rpm_project_apply_plan (plan_id)
) ENGINE = innodb COMMENT = '科研项目申报关联表';


-- ----------------------------
-- 3、分类差异化申报校验规则
-- ----------------------------
CREATE TABLE rpm_apply_rule
(
    rule_id               bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id             varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    project_category      char(1)         NOT NULL                   COMMENT '项目类别（A/B/C）',
    apply_stage           char(1)         NOT NULL                   COMMENT '适用阶段（1预申报 2正式申报）',
    rule_code             varchar(100)    NOT NULL                   COMMENT '规则编码（租户内唯一）',
    rule_name             varchar(200)    NOT NULL                   COMMENT '规则名称',
    field_code            varchar(100)    NOT NULL                   COMMENT '字段编码（如 expected_target、total_budget_amount）',
    check_type            varchar(32)     NOT NULL                   COMMENT '校验类型（REQUIRED/MIN/MAX/RANGE/REGEX/ENUM）',
    check_expr            varchar(1000)   DEFAULT NULL               COMMENT '校验表达式（如 >=1, <=1000000, ^[A-Z].*）',
    error_message         varchar(500)    NOT NULL                   COMMENT '不通过提示',
    sort_order            int(4)          DEFAULT 0                  COMMENT '排序',
    status                char(1)         DEFAULT '0'                COMMENT '状态（0启用 1停用）',
    remark                varchar(500)    DEFAULT NULL               COMMENT '备注',
    create_dept           bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by             bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time           datetime                                   COMMENT '创建时间',
    update_by             bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time           datetime                                   COMMENT '更新时间',
    del_flag              char(1)         DEFAULT '0'                COMMENT '删除标志（0存在 1删除）',
    PRIMARY KEY (rule_id),
    UNIQUE KEY uk_rpm_apply_rule_code (tenant_id, rule_code),
    KEY idx_rpm_apply_rule_cat_stage (tenant_id, project_category, apply_stage)
) ENGINE = innodb COMMENT = '科研申报规则表';

CREATE TABLE rpm_apply_rule_category
(
    id               bigint(20)      NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id        varchar(20)     NOT NULL DEFAULT '000000' COMMENT '租户编号',
    rule_id          bigint(20)      NOT NULL                COMMENT '规则ID',
    project_category char(1)         NOT NULL                COMMENT '项目类别（A/B/C）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_rpm_rule_cat (rule_id, project_category),
    KEY idx_rpm_rule_cat (project_category, rule_id)
) ENGINE = innodb COMMENT = '申报规则-项目类别关系表';

CREATE TABLE rpm_apply_rule_stage
(
    id               bigint(20)      NOT NULL AUTO_INCREMENT COMMENT '主键',
    tenant_id        varchar(20)     NOT NULL DEFAULT '000000' COMMENT '租户编号',
    rule_id          bigint(20)      NOT NULL                COMMENT '规则ID',
    apply_stage      char(1)         NOT NULL                COMMENT '适用阶段（1预申报 2正式申报）',
    PRIMARY KEY (id),
    UNIQUE KEY uk_rpm_rule_stage (rule_id, apply_stage),
    KEY idx_rpm_rule_stage (apply_stage, rule_id)
) ENGINE = innodb COMMENT = '申报规则-适用阶段关系表';


-- ----------------------------
-- 4、申报校验结果留痕
-- ----------------------------
CREATE TABLE rpm_apply_validate_log
(
    validate_log_id       bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id             varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    project_id            bigint(20)      NOT NULL                   COMMENT '项目ID',
    apply_stage           char(1)         NOT NULL                   COMMENT '校验阶段（1预申报 2正式申报）',
    validate_time         datetime        NOT NULL                   COMMENT '校验时间',
    validate_result       char(1)         NOT NULL                   COMMENT '结果（0通过 1失败）',
    fail_count            int(11)         NOT NULL DEFAULT 0         COMMENT '失败条数',
    validate_detail       text                                       COMMENT '校验详情JSON',
    operator_id           bigint(20)      DEFAULT NULL               COMMENT '操作人',
    remark                varchar(500)    DEFAULT NULL               COMMENT '备注',
    PRIMARY KEY (validate_log_id),
    KEY idx_rpm_validate_project (project_id),
    KEY idx_rpm_validate_time (validate_time)
) ENGINE = innodb COMMENT = '科研申报校验日志表';
