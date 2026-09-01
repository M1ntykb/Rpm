-- 从库：开放性课题 / 合作研发扩展表（幂等）
-- 目标库：rpm_research_project

CREATE TABLE IF NOT EXISTS rpm_project_open_ext
(
    project_id           bigint(20)     NOT NULL                   COMMENT '项目ID',
    tenant_id            varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    open_year            int            DEFAULT NULL               COMMENT '开放年度',
    guide_name           varchar(200)   DEFAULT NULL               COMMENT '指南名称',
    host_unit            varchar(200)   DEFAULT NULL               COMMENT '依托单位',
    applicant_org        varchar(200)   DEFAULT NULL               COMMENT '申报人所在单位',
    eligibility_note     varchar(1000)  DEFAULT NULL               COMMENT '申报资格说明',
    guide_oss_ids        varchar(500)   DEFAULT NULL               COMMENT '指南附件 OSS，逗号分隔',
    create_dept          bigint(20)     DEFAULT NULL,
    create_by            bigint(20)     DEFAULT NULL,
    create_time          datetime,
    update_by            bigint(20)     DEFAULT NULL,
    update_time          datetime,
    PRIMARY KEY (project_id)
) ENGINE = innodb COMMENT = '开放性课题扩展信息';

CREATE TABLE IF NOT EXISTS rpm_project_coop_ext
(
    project_id           bigint(20)     NOT NULL                   COMMENT '项目ID',
    tenant_id            varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    partner_org_name     varchar(200)   DEFAULT NULL               COMMENT '合作单位',
    partner_contact      varchar(100)   DEFAULT NULL               COMMENT '合作方联系人',
    cooperation_mode     varchar(32)    DEFAULT NULL               COMMENT '合作方式',
    ip_arrangement       varchar(1000)  DEFAULT NULL               COMMENT '知识产权约定',
    self_funding         decimal(18,2)  DEFAULT NULL               COMMENT '己方经费（元）',
    partner_funding      decimal(18,2)  DEFAULT NULL               COMMENT '对方经费（元）',
    agreement_oss_ids    varchar(500)   DEFAULT NULL               COMMENT '协议附件 OSS，逗号分隔',
    create_dept          bigint(20)     DEFAULT NULL,
    create_by            bigint(20)     DEFAULT NULL,
    create_time          datetime,
    update_by            bigint(20)     DEFAULT NULL,
    update_time          datetime,
    PRIMARY KEY (project_id)
) ENGINE = innodb COMMENT = '合作研发扩展信息';
