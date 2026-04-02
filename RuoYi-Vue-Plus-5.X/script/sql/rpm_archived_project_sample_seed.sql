-- ============================================================================================
-- 结题归档项目示例数据（rpm_research_project）
-- ============================================================================================

INSERT INTO rpm_project
(project_id, tenant_id, project_no, project_name, project_category, apply_status, project_status, leader_user_id, undertaking_dept_id,
 plan_start_date, plan_end_date, actual_start_date, actual_end_date, research_summary, expected_target, keywords, total_budget_amount,
 pre_apply_time, formal_apply_time, approve_pass_time, version, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490001, '000000', 'RP2024A00001', '示例-智能制造工艺优化项目', 'A', '2', 'ARCHIVED', 103, 103,
       '2024-01-01', '2024-12-31', '2024-01-05', '2024-11-30',
       '围绕产线工艺参数优化开展研究，已形成标准化流程。', '完成工艺优化模型并形成落地方案', '智能制造,工艺优化', 680000.00,
       NOW(), NOW(), NOW(), 0, '示例归档项目（自动补种）', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490001);

INSERT INTO rpm_project
(project_id, tenant_id, project_no, project_name, project_category, apply_status, project_status, leader_user_id, undertaking_dept_id,
 plan_start_date, plan_end_date, actual_start_date, actual_end_date, research_summary, expected_target, keywords, total_budget_amount,
 pre_apply_time, formal_apply_time, approve_pass_time, version, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490002, '000000', 'RP2024B00002', '示例-边缘计算网关可靠性提升项目', 'B', '2', 'CLOSED', 103, 103,
       '2024-03-01', '2025-02-28', '2024-03-05', '2025-02-20',
       '完成网关高可用改造与异常监测能力建设。', '形成高可用网关软件版本并完成结题验收', '边缘计算,可靠性', 430000.00,
       NOW(), NOW(), NOW(), 0, '示例结题项目（自动补种）', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490002);
