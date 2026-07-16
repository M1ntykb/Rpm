-- RPM-EPIC-TIME：月度/阶段填报 — 人员工时与设备使用明细（从库 rpm_research_project）
-- 已建库请在本库执行；新环境亦已并入 rpm_research_project.sql 文末。

CREATE TABLE IF NOT EXISTS rpm_project_period_personnel
(
    line_id        bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id      varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    record_id      bigint(20)      NOT NULL                   COMMENT '填报记录ID',
    project_id     bigint(20)      NOT NULL                   COMMENT '项目ID',
    person_name    varchar(64)     NOT NULL                   COMMENT '人员姓名',
    role_title     varchar(64)     DEFAULT NULL               COMMENT '角色/职称',
    work_hours     decimal(10, 2)  NOT NULL                   COMMENT '工时（小时）',
    work_content   varchar(500)    DEFAULT NULL               COMMENT '工作内容摘要',
    sort_order     int(11)         DEFAULT 0                  COMMENT '排序',
    create_dept    bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by      bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time    datetime                                   COMMENT '创建时间',
    update_by      bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time    datetime                                   COMMENT '更新时间',
    del_flag       char(1)         DEFAULT '0'                COMMENT '删除标志',
    PRIMARY KEY (line_id),
    KEY idx_rpm_period_personnel_record (record_id),
    KEY idx_rpm_period_personnel_proj (project_id, person_name)
) ENGINE = innodb COMMENT = '项目填报-人员工时明细';

CREATE TABLE IF NOT EXISTS rpm_project_period_equipment
(
    line_id         bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id       varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    record_id       bigint(20)      NOT NULL                   COMMENT '填报记录ID',
    project_id      bigint(20)      NOT NULL                   COMMENT '项目ID',
    equipment_name  varchar(128)    NOT NULL                   COMMENT '设备名称',
    usage_hours     decimal(10, 2)  DEFAULT NULL               COMMENT '使用时长（小时）',
    usage_desc      varchar(500)    DEFAULT NULL               COMMENT '用途说明',
    sort_order      int(11)         DEFAULT 0                  COMMENT '排序',
    create_dept     bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by       bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time     datetime                                   COMMENT '创建时间',
    update_by       bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time     datetime                                   COMMENT '更新时间',
    del_flag        char(1)         DEFAULT '0'                COMMENT '删除标志',
    PRIMARY KEY (line_id),
    KEY idx_rpm_period_equipment_record (record_id),
    KEY idx_rpm_period_equipment_proj (project_id)
) ENGINE = innodb COMMENT = '项目填报-设备使用明细';
