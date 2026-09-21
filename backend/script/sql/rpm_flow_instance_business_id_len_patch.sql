-- Warm-Flow 主库补丁：flow_instance.business_id 放宽到 128。
-- 背景（2026-09-21）：RPM 工作流幂等键为 entityId:flowCode[:version]（RpmWorkflowBusinessKeys）。
-- 雪花 ID 19 位 + ':rpm_project_pre_apply:1' 合计 43 字符，超出官方 DDL varchar(40)，
-- Outbox 起流 INSERT 报 "Data too long for column 'business_id'"，业务单据卡在 FAILED。
-- 执行库：主库（本机 ry_vue_5.x；远程 base_hk_project_v2）。幂等可重复执行。
ALTER TABLE flow_instance MODIFY COLUMN business_id VARCHAR(128) NOT NULL COMMENT '业务id';
