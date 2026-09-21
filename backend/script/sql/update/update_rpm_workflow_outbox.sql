-- 将 mint 09-07 草稿 Outbox（aggregate_type / outbox_status）对齐到已合入 FIND-02 官方 schema。
-- 官方定义：script/sql/rpm_workflow_outbox_module.sql（含 claim_token）。
--
-- 规则（可重复执行）：
-- 1) 表不存在 → 按官方 CREATE
-- 2) 已是官方列（有 idempotency_key）→ 只补 claim_token（若缺）
-- 3) 仍是草稿列（有 aggregate_type、无 idempotency_key）且 0 行 → DROP 后按官方重建
-- 4) 草稿列且已有数据 → 报错退出，禁止丢数据
--
-- 在从库 rpm_research_project 执行。

SET NAMES utf8mb4;
SET @db := DATABASE();

SET @exists := (
  SELECT COUNT(*)
  FROM information_schema.tables
  WHERE table_schema = @db
    AND table_name = 'rpm_workflow_outbox'
);

SET @has_old := (
  SELECT COUNT(*)
  FROM information_schema.columns
  WHERE table_schema = @db
    AND table_name = 'rpm_workflow_outbox'
    AND column_name = 'aggregate_type'
);

SET @has_official := (
  SELECT COUNT(*)
  FROM information_schema.columns
  WHERE table_schema = @db
    AND table_name = 'rpm_workflow_outbox'
    AND column_name = 'idempotency_key'
);

SET @row_cnt := IF(@exists = 0, 0, (SELECT COUNT(*) FROM rpm_workflow_outbox));

SET @err := IF(@has_old > 0 AND @has_official = 0 AND @row_cnt > 0,
  'rpm_workflow_outbox still uses draft schema and has rows; refuse DROP. Backup then migrate manually.',
  NULL);
SET @guard := IF(@err IS NULL,
  'SELECT 1',
  CONCAT('SIGNAL SQLSTATE ''45000'' SET MESSAGE_TEXT = ''', @err, ''''));
PREPARE guard_stmt FROM @guard;
EXECUTE guard_stmt;
DEALLOCATE PREPARE guard_stmt;

SET @drop_sql := IF(@has_old > 0 AND @has_official = 0 AND @row_cnt = 0,
  'DROP TABLE rpm_workflow_outbox',
  'SELECT ''skip drop: not an empty draft table'' AS msg');
PREPARE drop_stmt FROM @drop_sql;
EXECUTE drop_stmt;
DEALLOCATE PREPARE drop_stmt;

CREATE TABLE IF NOT EXISTS rpm_workflow_outbox
(
    outbox_id           bigint(20)      NOT NULL                   COMMENT '主键',
    tenant_id           varchar(20)     DEFAULT '000000'           COMMENT '租户编号',
    idempotency_key     varchar(160)    NOT NULL                   COMMENT 'tenantId|businessId，跨库起流幂等键',
    flow_code           varchar(64)     NOT NULL                   COMMENT 'Warm-Flow 流程编码',
    business_id         varchar(128)    NOT NULL                   COMMENT 'Warm-Flow businessId（entityId:flowCode[:version]）',
    entity_type         varchar(32)     NOT NULL                   COMMENT 'PROJECT/CLOSURE_REQUEST/STATUS_REQUEST/CHANGE/ACCEPTANCE/TERMINATE/UPGRADE',
    entity_id           bigint(20)      NOT NULL                   COMMENT '业务主键',
    project_id          bigint(20)      NOT NULL                   COMMENT '项目ID',
    payload_json        mediumtext      NOT NULL                   COMMENT 'StartProcess 快照 JSON',
    status              varchar(20)     NOT NULL                   COMMENT 'PENDING/PROCESSING/FAILED/SUCCEEDED/DEAD/REVERTED',
    attempt_count       int(11)         NOT NULL DEFAULT 0         COMMENT '已尝试次数',
    max_attempts        int(11)         NOT NULL DEFAULT 8         COMMENT '最大尝试次数',
    next_retry_time     datetime        DEFAULT NULL               COMMENT '下次可执行时间',
    last_error          varchar(1000)   DEFAULT NULL               COMMENT '最近一次失败摘要',
    flow_instance_id    bigint(20)      DEFAULT NULL               COMMENT '已启动的流程实例ID',
    initiator_user_id   bigint(20)      DEFAULT NULL               COMMENT '提交人（调度补偿起流时回放）',
    initiator_dept_id   bigint(20)      DEFAULT NULL               COMMENT '提交人部门',
    processed_time      datetime        DEFAULT NULL               COMMENT '成功处理时间',
    claim_token         varchar(36)     DEFAULT NULL               COMMENT '本次领取令牌，条件回写防多节点互踩',
    create_dept         bigint(20)      DEFAULT NULL               COMMENT '创建部门',
    create_by           bigint(20)      DEFAULT NULL               COMMENT '创建者',
    create_time         datetime                                   COMMENT '创建时间',
    update_by           bigint(20)      DEFAULT NULL               COMMENT '更新者',
    update_time         datetime                                   COMMENT '更新时间',
    PRIMARY KEY (outbox_id),
    UNIQUE KEY uk_rpm_wf_outbox_idem (idempotency_key),
    KEY idx_rpm_wf_outbox_due (status, next_retry_time),
    KEY idx_rpm_wf_outbox_entity (entity_type, entity_id, status),
    KEY idx_rpm_wf_outbox_project (project_id, status)
) ENGINE = innodb COMMENT = '科研工作流起流 Outbox（从库）';

-- 官方表若早于 claim_token 补丁建出，这里再幂等补列
SET @has_claim := (
  SELECT COUNT(*)
  FROM information_schema.columns
  WHERE table_schema = @db
    AND table_name = 'rpm_workflow_outbox'
    AND column_name = 'claim_token'
);
SET @claim_sql := IF(@has_claim = 0,
  'ALTER TABLE rpm_workflow_outbox ADD COLUMN claim_token varchar(36) DEFAULT NULL COMMENT ''本次领取令牌，条件回写防多节点互踩'' AFTER processed_time',
  'SELECT ''claim_token already exists, skip'' AS msg');
PREPARE claim_stmt FROM @claim_sql;
EXECUTE claim_stmt;
DEALLOCATE PREPARE claim_stmt;

SELECT
  COLUMN_NAME,
  COLUMN_TYPE
FROM information_schema.columns
WHERE table_schema = @db
  AND table_name = 'rpm_workflow_outbox'
ORDER BY ORDINAL_POSITION;
