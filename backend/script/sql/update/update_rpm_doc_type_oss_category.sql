-- 材料类型 OSS 大类映射（在含 rpm_project_doc_type 的库执行，通常 rpm_research_project）
ALTER TABLE rpm_project_doc_type
  ADD COLUMN oss_category varchar(32) NULL COMMENT 'OSS大类 APPLY_FORM/BUDGET/...' AFTER biz_phase;

UPDATE rpm_project_doc_type SET oss_category = 'APPLY_FORM'
 WHERE type_code IN ('APPLY_REPORT','OPENING_REPORT','TASK_BOOK','IMPLEMENTATION_PLAN','RESOLUTION_MINUTES');

UPDATE rpm_project_doc_type SET oss_category = 'BUDGET' WHERE type_code = 'FUNDING_ATTACH';

UPDATE rpm_project_doc_type SET oss_category = 'CLOSURE'
 WHERE type_code IN ('ACCEPT_REPORT','ACCEPT_MATERIAL_LIST','TECH_NOVELTY_SEARCH');

UPDATE rpm_project_doc_type SET oss_category = 'OTHER'
 WHERE type_code IN ('EXEC_RECORD','OTHER') OR oss_category IS NULL;
