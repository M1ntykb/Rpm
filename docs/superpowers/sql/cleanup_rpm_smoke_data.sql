-- 清理本机冒烟数据（主库 ry_vue_5.x + 从库 rpm_research_project）
-- 保留：主演示账号 2001-2003、演示项目 400001-400003 / 490001-490005、业务项目
-- 注意：PowerShell 管道执行时避免依赖 SQL 内中文 LIKE；优先用显式 ID。
-- 对象存储：执行后需另行 mc rm 对应 file_name（见脚本注释）。

SET NAMES utf8mb4;

USE rpm_research_project;

DROP TEMPORARY TABLE IF EXISTS tmp_smoke_project_ids;
CREATE TEMPORARY TABLE tmp_smoke_project_ids (project_id BIGINT PRIMARY KEY);
INSERT INTO tmp_smoke_project_ids (project_id) VALUES
  (2036452450095759361), -- 123
  (2044959033767411714), -- test1
  (2062050682603507713), -- 未命名草稿
  (2062060397039403009), -- 历史项目补录草稿
  (2062060453020778497),
  (2062060859402616834), -- 冒烟-历史项目补录
  (2062063709683843074),
  (2062063822674198529);

DELETE bi FROM rpm_project_budget_item bi
INNER JOIN rpm_project_budget b ON b.budget_id = bi.budget_id
INNER JOIN tmp_smoke_project_ids t ON t.project_id = b.project_id;
DELETE b FROM rpm_project_budget b INNER JOIN tmp_smoke_project_ids t ON t.project_id = b.project_id;
DELETE x FROM rpm_project_member x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_milestone x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_file x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_apply x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_approval x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_equipment x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_achievement x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_change x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_closure x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_status_log x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_status_request x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_terminate x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_acceptance x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_budget_execution x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_period_equipment x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_period_personnel x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_period_remind_log x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_project_period_record x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_apply_form_parse_task x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE x FROM rpm_apply_validate_log x INNER JOIN tmp_smoke_project_ids t ON t.project_id = x.project_id;
DELETE p FROM rpm_project p INNER JOIN tmp_smoke_project_ids t ON t.project_id = p.project_id;

USE `ry_vue_5.x`;

-- 冒烟 OSS（文件名含 smoke）
DELETE t FROM rpm_research_project.rpm_apply_form_parse_task t
INNER JOIN sys_oss o ON o.oss_id = t.oss_id
WHERE o.original_name LIKE '%smoke%' OR o.file_name LIKE '%smoke%';

DELETE FROM sys_oss
WHERE original_name LIKE '%smoke%' OR file_name LIKE '%smoke%';

-- 冒烟测试账号（不含主演示 2001-2003）
DELETE ur FROM sys_user_role ur
WHERE ur.user_id IN (990001,990002,990003,2000101,2000102,2000103,2000111,2000112,2000113);
DELETE up FROM sys_user_post up
WHERE up.user_id IN (990001,990002,990003,2000101,2000102,2000103,2000111,2000112,2000113);
DELETE FROM sys_user
WHERE user_id IN (990001,990002,990003,2000101,2000102,2000103,2000111,2000112,2000113);

DELETE FROM sys_logininfor
WHERE user_name IN (
  'rpm_specialist_t','rpm_manager_t','rpm_admin_t',
  'rpm_specialist_u1','rpm_manager_u1','rpm_admin_u1'
);

DELETE FROM sys_oper_log
WHERE oper_param LIKE '%smoke%'
   OR title LIKE '%smoke%'
   OR json_result LIKE '%smoke%';

SELECT 'cleanup_rpm_smoke_data done' AS status;
