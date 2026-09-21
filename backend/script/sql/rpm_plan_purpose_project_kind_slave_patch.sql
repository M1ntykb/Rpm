-- 从库：申报计划用途 + 项目赛道（幂等）
-- 目标库：rpm_research_project

SET @col_exists := (
  SELECT COUNT(*)
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'rpm_apply_plan'
    AND column_name = 'plan_purpose'
);
SET @ddl := IF(
  @col_exists = 0,
  'ALTER TABLE rpm_apply_plan ADD COLUMN plan_purpose varchar(32) NOT NULL DEFAULT ''NEW_APPLY'' COMMENT ''计划用途：NEW_APPLY/UPGRADE/OPEN_TOPIC/COOP_RD'' AFTER project_category',
  'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE rpm_apply_plan
SET plan_purpose = 'UPGRADE'
WHERE UPPER(project_category) IN ('A', 'B')
  AND IFNULL(plan_purpose, '') <> 'UPGRADE';

SET @kind_exists := (
  SELECT COUNT(*)
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'rpm_project'
    AND column_name = 'project_kind'
);
SET @kind_ddl := IF(
  @kind_exists = 0,
  'ALTER TABLE rpm_project ADD COLUMN project_kind varchar(32) NOT NULL DEFAULT ''STANDARD'' COMMENT ''项目赛道：STANDARD/OPEN_TOPIC/COOP_RD'' AFTER project_category',
  'SELECT 1'
);
PREPARE kind_stmt FROM @kind_ddl;
EXECUTE kind_stmt;
DEALLOCATE PREPARE kind_stmt;

UPDATE rpm_project
SET project_kind = 'STANDARD'
WHERE project_kind IS NULL OR project_kind = '';

INSERT INTO rpm_apply_plan
(plan_id, tenant_id, plan_name, plan_year, plan_code, project_category, plan_purpose, undertaking_dept_id,
 publish_time, apply_start_time, apply_end_time, plan_status, can_pre_apply, can_formal_apply,
 annual_budget_limit, single_budget_limit, guide_content, remark, create_dept, create_by, create_time, del_flag)
SELECT 300011, '000000', '2026年度C类新报窗口', 2026, 'PLAN-2026-C-NEW', 'C', 'NEW_APPLY', NULL,
       NOW(), DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 365 DAY), '1', 'Y', 'Y',
       NULL, NULL, 'C类新项目申报窗口', '升级改造回填', 103, 1, NOW(), '0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_plan WHERE plan_id = 300011 OR plan_code = 'PLAN-2026-C-NEW');

INSERT INTO rpm_apply_plan
(plan_id, tenant_id, plan_name, plan_year, plan_code, project_category, plan_purpose, undertaking_dept_id,
 publish_time, apply_start_time, apply_end_time, plan_status, can_pre_apply, can_formal_apply,
 annual_budget_limit, single_budget_limit, guide_content, remark, create_dept, create_by, create_time, del_flag)
SELECT 300012, '000000', '2026年度C升B升级窗口', 2026, 'PLAN-2026-B-UPG', 'B', 'UPGRADE', NULL,
       NOW(), DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 365 DAY), '1', 'Y', 'Y',
       NULL, NULL, '已立项C类升级B类', '升级改造回填', 103, 1, NOW(), '0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_plan WHERE plan_id = 300012 OR plan_code = 'PLAN-2026-B-UPG');

INSERT INTO rpm_apply_plan
(plan_id, tenant_id, plan_name, plan_year, plan_code, project_category, plan_purpose, undertaking_dept_id,
 publish_time, apply_start_time, apply_end_time, plan_status, can_pre_apply, can_formal_apply,
 annual_budget_limit, single_budget_limit, guide_content, remark, create_dept, create_by, create_time, del_flag)
SELECT 300015, '000000', '2026年度B升A升级窗口', 2026, 'PLAN-2026-A-UPG', 'A', 'UPGRADE', NULL,
       NOW(), DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 365 DAY), '1', 'Y', 'Y',
       NULL, NULL, '已立项B类升级A类', '升级改造回填', 103, 1, NOW(), '0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_plan WHERE plan_id = 300015 OR plan_code = 'PLAN-2026-A-UPG');

INSERT INTO rpm_apply_plan
(plan_id, tenant_id, plan_name, plan_year, plan_code, project_category, plan_purpose, undertaking_dept_id,
 publish_time, apply_start_time, apply_end_time, plan_status, can_pre_apply, can_formal_apply,
 annual_budget_limit, single_budget_limit, guide_content, remark, create_dept, create_by, create_time, del_flag)
SELECT 300013, '000000', '2026年度开放性课题申报', 2026, 'PLAN-2026-K', 'O', 'OPEN_TOPIC', NULL,
       NOW(), DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 365 DAY), '1', 'Y', 'Y',
       NULL, NULL, '开放性课题窗口', '升级改造回填', 103, 1, NOW(), '0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_plan WHERE plan_id = 300013 OR plan_code = 'PLAN-2026-K');

INSERT INTO rpm_apply_plan
(plan_id, tenant_id, plan_name, plan_year, plan_code, project_category, plan_purpose, undertaking_dept_id,
 publish_time, apply_start_time, apply_end_time, plan_status, can_pre_apply, can_formal_apply,
 annual_budget_limit, single_budget_limit, guide_content, remark, create_dept, create_by, create_time, del_flag)
SELECT 300014, '000000', '2026年度合作研发申报', 2026, 'PLAN-2026-H', 'O', 'COOP_RD', NULL,
       NOW(), DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 365 DAY), '1', 'Y', 'Y',
       NULL, NULL, '合作研发窗口', '升级改造回填', 103, 1, NOW(), '0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_plan WHERE plan_id = 300014 OR plan_code = 'PLAN-2026-H');
