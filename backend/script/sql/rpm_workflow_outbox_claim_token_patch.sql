-- 从库 rpm_research_project：为 rpm_workflow_outbox 增加 claim_token（幂等，列已存在则跳过）
-- 多节点陈旧 PROCESSING 回收后，markSucceeded/markFailed 必须带同一 token

SET @db := DATABASE();

SET @exist := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db
      AND TABLE_NAME = 'rpm_workflow_outbox'
      AND COLUMN_NAME = 'claim_token'
);

SET @sql := IF(@exist = 0,
    'ALTER TABLE rpm_workflow_outbox ADD COLUMN claim_token varchar(36) DEFAULT NULL COMMENT ''本次领取令牌，条件回写防多节点互踩'' AFTER processed_time',
    'SELECT ''claim_token already exists, skip'' AS msg'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
