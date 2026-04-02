-- ============================================================================================
-- 申报规则补丁：对齐《科研项目申报表》新增结构化字段（A类示例）
-- 执行库：rpm_research_project
-- ============================================================================================

INSERT INTO rpm_apply_rule
(rule_id, tenant_id, project_category, apply_stage, rule_code, rule_name, field_code, check_type, check_expr, error_message, sort_order, status, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 310101, '000000', 'A', '1', 'RULE-A-PRE-BACKGROUND', '预申报-背景必要性必填', 'background_necessity', 'REQUIRED', NULL,
       '请填写项目研究背景、目的、意义与必要性', 11, '0', NULL, 103, 1, SYSDATE(), NULL, NULL, '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_rule WHERE rule_id = 310101);

INSERT INTO rpm_apply_rule
(rule_id, tenant_id, project_category, apply_stage, rule_code, rule_name, field_code, check_type, check_expr, error_message, sort_order, status, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 310102, '000000', 'A', '1', 'RULE-A-PRE-FOUNDATION', '预申报-研究基础必填', 'research_foundation', 'REQUIRED', NULL,
       '请填写研究工作基础及条件', 12, '0', NULL, 103, 1, SYSDATE(), NULL, NULL, '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_rule WHERE rule_id = 310102);

INSERT INTO rpm_apply_rule
(rule_id, tenant_id, project_category, apply_stage, rule_code, rule_name, field_code, check_type, check_expr, error_message, sort_order, status, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 310103, '000000', 'A', '1', 'RULE-A-PRE-PROGRESS', '预申报-进度安排必填', 'progress_plan', 'REQUIRED', NULL,
       '请填写项目进度安排', 13, '0', NULL, 103, 1, SYSDATE(), NULL, NULL, '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_rule WHERE rule_id = 310103);

INSERT INTO rpm_apply_rule
(rule_id, tenant_id, project_category, apply_stage, rule_code, rule_name, field_code, check_type, check_expr, error_message, sort_order, status, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 310104, '000000', 'A', '2', 'RULE-A-FORMAL-TECH', '正式申报-技术路线必填', 'technical_route', 'REQUIRED', NULL,
       '请填写研究方法与技术路线', 14, '0', NULL, 103, 1, SYSDATE(), NULL, NULL, '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_rule WHERE rule_id = 310104);

INSERT INTO rpm_apply_rule
(rule_id, tenant_id, project_category, apply_stage, rule_code, rule_name, field_code, check_type, check_expr, error_message, sort_order, status, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 310105, '000000', 'A', '2', 'RULE-A-FORMAL-INNOVATION', '正式申报-创新点必填', 'innovation_points', 'REQUIRED', NULL,
       '请填写创新点及关键技术问题', 15, '0', NULL, 103, 1, SYSDATE(), NULL, NULL, '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_rule WHERE rule_id = 310105);

INSERT INTO rpm_apply_rule
(rule_id, tenant_id, project_category, apply_stage, rule_code, rule_name, field_code, check_type, check_expr, error_message, sort_order, status, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 310106, '000000', 'A', '2', 'RULE-A-FORMAL-BENEFIT', '正式申报-效益应用必填', 'expected_benefits', 'REQUIRED', NULL,
       '请填写预期经济/社会效益与成果应用', 16, '0', NULL, 103, 1, SYSDATE(), NULL, NULL, '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_apply_rule WHERE rule_id = 310106);

-- 校验
SELECT rule_id, project_category, apply_stage, rule_code, field_code, check_type, sort_order, status
FROM rpm_apply_rule
WHERE rule_id BETWEEN 310101 AND 310106
ORDER BY rule_id;
