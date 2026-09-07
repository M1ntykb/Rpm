-- ------------------------------------------------------------
-- FIND-02 Transactional Outbox（从库 rpm_research_project）
-- RPM 本地事务登记起流意图；消费者在主库幂等启动 Warm-Flow 后回写 flow_instance_id
-- 已有库：可重复执行（CREATE IF NOT EXISTS）
-- 新环境：亦已并入 rpm_research_project.sql
-- ------------------------------------------------------------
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
