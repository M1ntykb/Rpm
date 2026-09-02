-- ------------------------------------------------------------
-- RPM 审批超时催办模块（2026-09-02，业务优化 5.2）
-- 幂等：同一申请单每天最多催办一次
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS rpm_approval_urge_log
(
    log_id             bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id          varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    biz_type           varchar(30)     NOT NULL                   COMMENT '申请类型：TERMINATE/CHANGE/STATUS_REQ/ACCEPTANCE/CLOSURE_REQ/PROJECT_APPLY',
    biz_id             bigint(20)      NOT NULL                   COMMENT '申请单ID（PROJECT_APPLY 时为项目ID）',
    urge_date          varchar(10)     NOT NULL                   COMMENT '催办日期 yyyy-MM-dd',
    urge_time          datetime        DEFAULT NULL               COMMENT '催办执行时间',
    create_time        datetime                                   COMMENT '创建时间',
    remark             varchar(500)    DEFAULT NULL               COMMENT '备注',
    PRIMARY KEY (log_id),
    UNIQUE KEY uk_rpm_approval_urge (tenant_id, biz_type, biz_id, urge_date),
    KEY idx_rpm_approval_urge_biz (biz_type, biz_id)
) ENGINE = innodb COMMENT = '审批超时催办日志（幂等）';
