-- 仅从库 rpm_research_project：里程碑表扩展列（若列已存在会报错，可忽略）
ALTER TABLE rpm_project_milestone
    ADD COLUMN milestone_type varchar(32) DEFAULT NULL COMMENT '节点类型（字典 rpm_milestone_type）' AFTER milestone_desc,
    ADD COLUMN report_period varchar(64) DEFAULT NULL COMMENT '报告周期/期次（如 2024-03、2024年第12周）' AFTER milestone_type,
    ADD COLUMN document_url varchar(500) DEFAULT NULL COMMENT '报告或文档外链地址' AFTER completion_note,
    ADD COLUMN attachment_oss_ids varchar(500) DEFAULT NULL COMMENT '附件OSS主键，逗号分隔' AFTER document_url;
