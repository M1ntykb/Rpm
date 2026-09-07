-- FIND-02：Transactional Outbox（从库 rpm_research_project）。
-- 本脚本仅入库，不在本窗口对 127.0.0.1 / 172.16.17.102 执行。
-- 幂等：表已存在则跳过。

SET @exist := (
  SELECT COUNT(1)
  FROM information_schema.tables
  WHERE table_schema = DATABASE()
    AND table_name = 'rpm_workflow_outbox'
);
SET @sql := IF(@exist = 0,
  'CREATE TABLE rpm_workflow_outbox (
    outbox_id         bigint(20)     NOT NULL                   COMMENT ''主键'',
    tenant_id         varchar(20)    DEFAULT ''000000''           COMMENT ''租户编号'',
    aggregate_type    varchar(32)    NOT NULL                   COMMENT ''PROJECT / CLOSURE_REQUEST'',
    aggregate_id      bigint(20)     NOT NULL                   COMMENT ''业务聚合主键'',
    project_id        bigint(20)     DEFAULT NULL               COMMENT ''关联项目主键（便于回写 flow_instance_id）'',
    flow_code         varchar(64)    NOT NULL                   COMMENT ''Warm-Flow 流程编码'',
    business_id       varchar(128)   NOT NULL                   COMMENT ''幂等键，与起流 businessId 一致'',
    payload_json      text                                      COMMENT ''StartProcess 变量 JSON'',
    outbox_status     varchar(16)    NOT NULL DEFAULT ''PENDING'' COMMENT ''PENDING/PROCESSING/SUCCEEDED/FAILED/DEAD'',
    attempt_count     int(11)        DEFAULT 0                  COMMENT ''已尝试次数'',
    next_retry_time   datetime       DEFAULT NULL               COMMENT ''下次重试时间'',
    last_error        varchar(500)   DEFAULT NULL               COMMENT ''最近一次失败摘要'',
    flow_instance_id  bigint(20)     DEFAULT NULL               COMMENT ''成功后的流程实例 ID'',
    create_dept       bigint(20)     DEFAULT NULL               COMMENT ''创建部门'',
    create_by         bigint(20)     DEFAULT NULL               COMMENT ''创建者'',
    create_time       datetime                                  COMMENT ''创建时间'',
    update_by         bigint(20)     DEFAULT NULL               COMMENT ''更新者'',
    update_time       datetime                                  COMMENT ''更新时间'',
    PRIMARY KEY (outbox_id),
    UNIQUE KEY uk_rpm_wf_outbox_biz (tenant_id, business_id),
    KEY idx_rpm_wf_outbox_retry (outbox_status, next_retry_time)
  ) ENGINE = InnoDB COMMENT = ''工作流起流 Outbox''',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
