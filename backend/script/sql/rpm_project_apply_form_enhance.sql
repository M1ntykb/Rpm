-- ============================================================================================
-- 项目申报表增强：申报人、申报附件（OSS ID 逗号分隔）
-- 执行库：与 rpm_project 相同的数据库
-- 若提示 Duplicate column 说明列已存在，可忽略该行
-- ============================================================================================

-- COMMENT 使用英文，避免在 Windows 管道执行时编码导致 1064
ALTER TABLE rpm_project ADD COLUMN applicant_user_id bigint(20) DEFAULT NULL COMMENT 'applicant user id sys_user';

ALTER TABLE rpm_project ADD COLUMN applicant_name varchar(100) DEFAULT NULL COMMENT 'applicant display name snapshot';

ALTER TABLE rpm_project ADD COLUMN apply_attachment_oss_ids varchar(2000) DEFAULT NULL COMMENT 'apply attachment oss ids comma separated';
