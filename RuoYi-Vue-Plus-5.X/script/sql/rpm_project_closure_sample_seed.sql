-- ============================================================================================
-- 项目结题归档示例数据（rpm_project_closure）
-- 执行库：rpm_research_project
-- ============================================================================================

INSERT INTO rpm_project_closure
(closure_id, tenant_id, project_id, closure_summary, acceptance_result, acceptance_date, archive_box_no,
 archive_location, archive_time, archive_user_id, digital_archive_path, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 590001, '000000', 490001,
       '项目已完成既定工艺优化目标，形成标准化工艺参数模板并完成产线试运行。',
       '通过（专家组一致同意）', '2024-11-25', 'A-2024-001',
       '科技档案室A区-01柜', NOW(), 1, '/archive/rpm/490001/',
       '归档示例数据', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_closure WHERE project_id = 490001 AND del_flag = '0');

INSERT INTO rpm_project_closure
(closure_id, tenant_id, project_id, closure_summary, acceptance_result, acceptance_date, archive_box_no,
 archive_location, archive_time, archive_user_id, digital_archive_path, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 590002, '000000', 490002,
       '项目完成网关可靠性改造，核心模块稳定运行并通过阶段性验收。',
       '通过（附优化建议）', '2025-02-18', 'B-2025-002',
       '科技档案室B区-03柜', NOW(), 1, '/archive/rpm/490002/',
       '结题示例数据', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_closure WHERE project_id = 490002 AND del_flag = '0');
