ALTER TABLE rpm_project
    ADD COLUMN oss_storage_ym  varchar(7)  NULL COMMENT 'OSS固化年月 yyyy/MM' AFTER apply_attachment_oss_ids,
    ADD COLUMN oss_storage_dir varchar(200) NULL COMMENT 'OSS固化项目目录 projectId_name' AFTER oss_storage_ym;
