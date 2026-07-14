-- 历史归档路径固化（在含 rpm_project 的库执行，本环境常为 rpm_research_project）
ALTER TABLE rpm_project
    ADD COLUMN oss_archive_ym  varchar(7)  NULL COMMENT '归档OSS固化年月 yyyy/MM' AFTER oss_storage_dir,
    ADD COLUMN oss_archive_dir varchar(200) NULL COMMENT '归档OSS固化项目目录' AFTER oss_archive_ym;

-- 用户附件年月固化（在含 sys_user 的库执行）
ALTER TABLE sys_user
    ADD COLUMN oss_storage_ym varchar(7) NULL COMMENT '用户OSS固化年月 yyyy/MM' AFTER avatar;
