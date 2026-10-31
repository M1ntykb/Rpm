-- 从库执行；补正范围独立保存，不挤入会被截断的审批意见列。
CREATE TABLE IF NOT EXISTS rpm_project_correction (
    correction_id bigint NOT NULL,
    tenant_id varchar(20) NOT NULL DEFAULT '000000',
    project_id bigint NOT NULL,
    submit_round int NOT NULL,
    apply_stage varchar(20) NOT NULL,
    source varchar(20) NOT NULL,
    event_key varchar(150) NOT NULL,
    flow_instance_id bigint DEFAULT NULL,
    node_code varchar(100) DEFAULT NULL,
    correction_status varchar(20) NOT NULL DEFAULT 'OPEN',
    opinion text,
    items_json text NOT NULL,
    project_snapshot_json mediumtext NOT NULL,
    create_dept bigint DEFAULT NULL,
    create_by bigint DEFAULT NULL,
    create_time datetime DEFAULT NULL,
    update_by bigint DEFAULT NULL,
    update_time datetime DEFAULT NULL,
    PRIMARY KEY (correction_id),
    UNIQUE KEY uk_correction_event (tenant_id, event_key),
    KEY idx_correction_project_round (tenant_id, project_id, submit_round)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科研项目提交轮次补正范围';
