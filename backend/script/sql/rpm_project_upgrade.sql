-- 从库：项目升级申报申请表（幂等）
-- 目标库：rpm_research_project

CREATE TABLE IF NOT EXISTS rpm_project_upgrade
(
    upgrade_id           bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id            varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id           bigint(20)     NOT NULL                   COMMENT '项目ID',
    undertaking_dept_id  bigint(20)     DEFAULT NULL               COMMENT '承担部门（与项目主表冗余，数据权限）',
    leader_user_id       bigint(20)     DEFAULT NULL               COMMENT '项目负责人（与项目主表冗余，数据权限）',
    plan_id              bigint(20)     DEFAULT NULL               COMMENT '升级申报计划',
    from_category        char(1)        NOT NULL                   COMMENT '升级前类别 C/B',
    to_category          char(1)        NOT NULL                   COMMENT '升级后类别 B/A',
    upgrade_reason       varchar(2000)  DEFAULT NULL               COMMENT '升级说明',
    before_snapshot      text                                      COMMENT '升级前快照 JSON',
    after_snapshot       text                                      COMMENT '升级后意向快照 JSON',
    upgrade_status       varchar(20)    NOT NULL DEFAULT 'DRAFT'   COMMENT 'DRAFT/APPROVING/APPROVED/REJECTED',
    flow_instance_id     bigint(20)     DEFAULT NULL               COMMENT '工作流实例ID',
    apply_user_id        bigint(20)     DEFAULT NULL               COMMENT '申请人',
    apply_time           datetime       DEFAULT NULL               COMMENT '申请时间',
    finish_time          datetime       DEFAULT NULL               COMMENT '审批结束时间',
    old_project_no       varchar(64)    DEFAULT NULL               COMMENT '升级时项目编号快照（不改号）',
    remark               varchar(500)   DEFAULT NULL               COMMENT '备注',
    create_dept          bigint(20)     DEFAULT NULL,
    create_by            bigint(20)     DEFAULT NULL,
    create_time          datetime,
    update_by            bigint(20)     DEFAULT NULL,
    update_time          datetime,
    del_flag             char(1)        DEFAULT '0',
    PRIMARY KEY (upgrade_id),
    KEY idx_rpm_upg_project (project_id),
    KEY idx_rpm_upg_status (upgrade_status),
    KEY idx_rpm_upg_flow (flow_instance_id)
) ENGINE = innodb COMMENT = '科研项目升级申报申请表';
