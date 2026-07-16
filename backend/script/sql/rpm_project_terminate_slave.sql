-- 从库 rpm_research_project：项目终止申请

CREATE TABLE IF NOT EXISTS rpm_project_terminate

(

    terminate_id        bigint(20)    NOT NULL COMMENT '主键',

    tenant_id           varchar(20)   DEFAULT '000000' COMMENT '租户',

    project_id          bigint(20)    NOT NULL COMMENT '项目ID',

    undertaking_dept_id bigint(20)    DEFAULT NULL COMMENT '承担部门（与项目主表冗余，数据权限）',

    leader_user_id      bigint(20)    DEFAULT NULL COMMENT '项目负责人（与项目主表冗余，数据权限）',

    apply_reason        varchar(2000) DEFAULT NULL COMMENT '终止说明',

    terminate_status    varchar(20)   NOT NULL DEFAULT 'SUBMITTED' COMMENT 'SUBMITTED/APPROVED/REJECTED',

    approve_remark      varchar(500)  DEFAULT NULL COMMENT '审批意见',

    submit_user_id      bigint(20)    DEFAULT NULL COMMENT '提交人',

    approve_user_id     bigint(20)    DEFAULT NULL COMMENT '审批人',

    submit_time         datetime      DEFAULT NULL COMMENT '提交时间',

    finish_time         datetime      DEFAULT NULL COMMENT '审批结束时间',

    flow_instance_id    bigint(20)    DEFAULT NULL COMMENT '工作流实例ID（warm-flow）',

    remark              varchar(500)  DEFAULT NULL COMMENT '备注',

    create_dept         bigint(20)    DEFAULT NULL,

    create_by           bigint(20)    DEFAULT NULL,

    create_time         datetime      DEFAULT NULL,

    update_by           bigint(20)    DEFAULT NULL,

    update_time         datetime      DEFAULT NULL,

    del_flag            char(1)       DEFAULT '0',

    PRIMARY KEY (terminate_id),

    KEY idx_rpm_terminate_project (project_id),

    KEY idx_rpm_terminate_status (terminate_status),

    KEY idx_rpm_terminate_flow (flow_instance_id)

) ENGINE = innodb COMMENT ='项目终止申请';


