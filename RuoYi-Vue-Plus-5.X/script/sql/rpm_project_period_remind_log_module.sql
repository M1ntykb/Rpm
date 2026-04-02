-- 月度/阶段填报提醒日志（幂等）
-- 适用库：rpm_research_project（从库：DS("slave")）

CREATE TABLE IF NOT EXISTS rpm_project_period_remind_log
(
    log_id          bigint(20)     NOT NULL                   COMMENT '主键',
    tenant_id       varchar(20)    DEFAULT '000000'           COMMENT '租户编号',
    project_id      bigint(20)     NOT NULL                   COMMENT '项目ID',
    biz_year_month  varchar(7)      NOT NULL                   COMMENT 'YYYY-MM',
    remind_seq      tinyint(2)     NOT NULL                   COMMENT '1首次提醒 2二次提醒',
    remind_time     datetime        DEFAULT NULL              COMMENT '提醒执行时间',
    create_time     datetime        DEFAULT NULL              COMMENT '创建时间',
    update_time     datetime        DEFAULT NULL              COMMENT '更新时间',
    remark          varchar(500)   DEFAULT NULL              COMMENT '备注',
    PRIMARY KEY (log_id),
    UNIQUE KEY uk_rpm_period_remind (tenant_id, project_id, biz_year_month, remind_seq),
    KEY idx_rpm_period_remind_project (project_id, biz_year_month),
    KEY idx_rpm_period_remind_time (remind_time)
) ENGINE = innodb COMMENT = '项目月度填报提醒日志（幂等）';

