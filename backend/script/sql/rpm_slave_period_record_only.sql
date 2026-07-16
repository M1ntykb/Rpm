CREATE TABLE IF NOT EXISTS rpm_project_period_record
(
    record_id          bigint(20)      NOT NULL COMMENT '主键',
    tenant_id          varchar(20)     DEFAULT '000000' COMMENT '租户编号',
    project_id         bigint(20)      NOT NULL COMMENT '项目ID',
    record_mode        varchar(16)     NOT NULL COMMENT 'MONTHLY PHASE',
    biz_year_month     varchar(7)      DEFAULT NULL COMMENT 'YYYY-MM',
    phase_name         varchar(200)    DEFAULT NULL COMMENT '阶段名称',
    report_date        date            DEFAULT NULL COMMENT '填报日期',
    progress_summary   text COMMENT '进展',
    equipment_usage    text COMMENT '设备',
    personnel_note     text COMMENT '人员',
    remark             varchar(500)    DEFAULT NULL,
    create_dept        bigint(20)      DEFAULT NULL,
    create_by          bigint(20)      DEFAULT NULL,
    create_time        datetime        DEFAULT NULL,
    update_by          bigint(20)      DEFAULT NULL,
    update_time        datetime        DEFAULT NULL,
    del_flag           char(1)         DEFAULT '0',
    PRIMARY KEY (record_id),
    KEY idx_rpm_period_proj_mode_ym (project_id, record_mode, biz_year_month),
    KEY idx_rpm_period_proj (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目月度/阶段填报';
