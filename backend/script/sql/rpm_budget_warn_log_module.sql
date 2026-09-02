-- ------------------------------------------------------------
-- RPM 预算执行预警模块（2026-09-02，业务优化 5.1）
-- 幂等日志：同一项目同一预警类型同一档位只提醒一次
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS rpm_budget_warn_log
(
    log_id             bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id          varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    project_id         bigint(20)      NOT NULL                   COMMENT '项目ID',
    warn_type          varchar(20)     NOT NULL                   COMMENT '预警类型：RATE=执行率越档 IDLE=连续零执行',
    warn_key           varchar(40)     NOT NULL                   COMMENT '档位标识：RATE_80/RATE_100/IDLE_3M 等',
    rate_percent       decimal(7,2)    DEFAULT NULL               COMMENT '触发时执行率快照（0-100，可超100）',
    remind_time        datetime        DEFAULT NULL               COMMENT '提醒执行时间',
    create_time        datetime                                   COMMENT '创建时间',
    update_time        datetime                                   COMMENT '更新时间',
    remark             varchar(500)    DEFAULT NULL               COMMENT '备注',
    PRIMARY KEY (log_id),
    UNIQUE KEY uk_rpm_budget_warn (tenant_id, project_id, warn_type, warn_key),
    KEY idx_rpm_budget_warn_project (project_id),
    KEY idx_rpm_budget_warn_time (remind_time)
) ENGINE = innodb COMMENT = '预算执行预警日志（幂等）';
