-- 从库 rpm_research_project：为项目状态变更申请增加流程实例 ID（幂等，列已存在则跳过）
-- 与 ruoyi-rpm RpmProjectStatusRequestWorkflowHandler / submit 发起流程一致

SET @db := DATABASE();

SET @exist := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db
      AND TABLE_NAME = 'rpm_project_status_request'
      AND COLUMN_NAME = 'flow_instance_id'
);

SET @sql := IF(@exist = 0,
    'ALTER TABLE rpm_project_status_request ADD COLUMN flow_instance_id bigint(20) DEFAULT NULL COMMENT ''工作流实例ID（warm-flow）'' AFTER finish_time, ADD KEY idx_rpm_sreq_flow (flow_instance_id)',
    'SELECT ''flow_instance_id already exists, skip'' AS msg'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
