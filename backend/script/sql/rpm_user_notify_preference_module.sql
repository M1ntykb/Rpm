-- ------------------------------------------------------------
-- RPM 用户通知偏好模块（2026-09-02，业务优化 5.6）
-- 用户级按业务类型的站内信/SSE 开关；缺省（无记录）= 开启
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS rpm_user_notify_preference
(
    id                 bigint(20)      NOT NULL AUTO_INCREMENT    COMMENT '主键',
    tenant_id          varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    user_id            bigint(20)      NOT NULL                   COMMENT '用户ID',
    biz_type           varchar(30)     NOT NULL                   COMMENT '业务类型：ANNOUNCEMENT/MILESTONE_REMIND/PERIOD_REMIND/BUDGET_WARN/APPROVAL_URGE',
    enabled            char(1)         NOT NULL DEFAULT '1'       COMMENT '是否接收：1是 0否',
    create_time        datetime                                   COMMENT '创建时间',
    update_time        datetime                                   COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_rpm_notify_pref (tenant_id, user_id, biz_type)
) ENGINE = innodb COMMENT = '用户通知偏好（站内信/SSE 按业务类型开关）';
