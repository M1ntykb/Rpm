-- 申报表异步解析任务表（从库 rpm_research_project）
-- 远端缺失时补建，供 Docker / OCR 异步灰度使用

CREATE TABLE IF NOT EXISTS `rpm_apply_form_parse_task` (
  `task_id` bigint NOT NULL AUTO_INCREMENT COMMENT 'task id',
  `project_id` bigint NOT NULL COMMENT 'project id',
  `oss_id` bigint NOT NULL COMMENT 'oss id',
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT 'tenant',
  `task_status` varchar(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RUNNING/SUCCESS/FAILED/CANCELED',
  `stage` varchar(40) DEFAULT NULL COMMENT 'stage',
  `progress` int DEFAULT '0' COMMENT '0-100',
  `enable_ocr` tinyint DEFAULT '0' COMMENT 'enable ocr',
  `via_ocr` tinyint DEFAULT NULL COMMENT 'via ocr',
  `result_vo_json` mediumtext COMMENT 'result json',
  `fail_code` varchar(40) DEFAULT NULL,
  `fail_msg` varchar(500) DEFAULT NULL,
  `file_md5` varchar(64) DEFAULT NULL,
  `started_time` datetime DEFAULT NULL,
  `finished_time` datetime DEFAULT NULL,
  `elapsed_ms` bigint DEFAULT NULL,
  `create_dept` bigint DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `del_flag` char(1) DEFAULT '0',
  PRIMARY KEY (`task_id`),
  KEY `idx_project_oss` (`project_id`,`oss_id`,`task_status`),
  KEY `idx_tenant_status` (`tenant_id`,`task_status`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='apply form async parse task';
