-- ============================================================================================
-- 可选示例：一条已发布的申报计划 + 若干分类差异化规则（需已执行 rpm_apply_extension.sql）
-- 请按实际租户 tenant_id、年度、部门等修改后再执行
-- ============================================================================================

-- 示例：2026 年度 A 类申报计划（全租户部门、已发布）
INSERT INTO rpm_apply_plan
(plan_id, tenant_id, plan_name, plan_year, plan_code, project_category, undertaking_dept_id,
 publish_time, apply_start_time, apply_end_time, plan_status, can_pre_apply, can_formal_apply,
 annual_budget_limit, single_budget_limit, guide_content, attachment_oss_ids, remark,
 create_dept, create_by, create_time, update_by, update_time, del_flag)
VALUES
(300001, '000000', '2026年度A类内部项目申报', 2026, 'PLAN-2026-A', 'A', NULL,
 sysdate(), date_sub(sysdate(), interval 1 day), date_add(sysdate(), interval 180 day), '1', 'Y', 'Y',
 5000000.00, 500000.00, '示例指南：请填写研究内容与考核指标。', NULL, '示例数据',
 103, 1, sysdate(), NULL, NULL, '0');

-- 示例规则：A 类 · 预申报阶段 — 预期目标必填、预算区间 1~50 万
INSERT INTO rpm_apply_rule
(rule_id, tenant_id, project_category, apply_stage, rule_code, rule_name, field_code, check_type, check_expr,
 error_message, sort_order, status, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
VALUES
(310001, '000000', 'A', '1', 'RULE-A-PRE-TARGET', '预申报-预期目标必填', 'expected_target', 'REQUIRED', NULL,
 '请填写预期目标与考核指标', 1, '0', NULL, 103, 1, sysdate(), NULL, NULL, '0');

INSERT INTO rpm_apply_rule
(rule_id, tenant_id, project_category, apply_stage, rule_code, rule_name, field_code, check_type, check_expr,
 error_message, sort_order, status, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
VALUES
(310002, '000000', 'A', '1', 'RULE-A-PRE-BUDGET', '预申报-预算区间', 'total_budget_amount', 'RANGE', '10000,500000',
 '预算总额需在 1 万至 50 万之间', 2, '0', NULL, 103, 1, sysdate(), NULL, NULL, '0');
