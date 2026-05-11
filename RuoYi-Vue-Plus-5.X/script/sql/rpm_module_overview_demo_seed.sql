-- ============================================================================================
-- RPM 模块总览演示数据：经费 / 预算明细 / 预算执行 / 成果归集 / 字段变更 / 项目材料 / 流程留痕
-- ============================================================================================
-- 前置：
--   1) 建议已执行 rpm_archived_project_sample_seed.sql（490001 归档、490002 结题）
--   2) 建议已执行 rpm_project_file_module 或 rpm_research_project 中的 doc_type 种子（含 9100100000000000002）
--   3) 项目状态均在 IN_RESEARCH_BUSINESS_READ_STATUSES 内；490003 为本脚本补种的「在研」示例项目
-- 执行库：科研库 rpm_research_project（rpm_*）；sys_oss 在主库 ry_vue_5.x，脚本内已用库名限定
-- 幂等：固定主键 + NOT EXISTS，可重复执行
--
-- 联调自检建议（菜单入口）：
--   · 经费管理 / 预算明细 / 预算执行：不选项目应能看到多项目聚合或列表；490003 可测明细「保存」（在研）
--   · 成果归集、字段变更、项目材料：跨项目列表含项目编号/名称列
--   · 流程与留痕：不选项目可见 STATUS_LOG + APPROVAL 混合时间线
-- ============================================================================================

-- ----- 在研示例项目 490003（用于可写场景：预算明细保存、新执行登记等）-----
INSERT INTO rpm_project
(project_id, tenant_id, project_no, project_name, project_category, apply_status, project_status, leader_user_id, undertaking_dept_id,
 plan_start_date, plan_end_date, actual_start_date, actual_end_date, research_summary, expected_target, keywords, total_budget_amount,
 pre_apply_time, formal_apply_time, approve_pass_time, version, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490003, '000000', 'RP2026DEM003', '示例-在研课题（功能联调）', 'C', '2', 'IN_PROGRESS', 103, 103,
       '2026-01-01', '2026-12-31', '2026-01-10', NULL,
       '用于菜单联调与跨项目总览演示。', '完成联调验收项', '联调,演示', 200000.00,
       NOW(), NOW(), NOW(), 0, 'rpm_module_overview_demo_seed', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490003);

-- ----- 490001：预算 + 明细 + 执行 + 成果 -----
INSERT INTO rpm_project_budget (
    budget_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    version_no, budget_name, total_amount, budget_status,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498001, '000000', 490001, p.undertaking_dept_id, p.leader_user_id,
    1, '演示-经费总览预算V1', 120000.00, '1',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490001
  AND NOT EXISTS (SELECT 1 FROM rpm_project_budget WHERE budget_id = 498001);

INSERT INTO rpm_project_budget_item (
    item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id,
    subject_code, subject_name, amount, sort_order,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498011, '000000', 498001, p.undertaking_dept_id, p.leader_user_id,
    'D02', '　1.材料', 50000.00, 2,
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490001
  AND EXISTS (SELECT 1 FROM rpm_project_budget b WHERE b.budget_id = 498001 AND b.project_id = 490001)
  AND NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498011);

INSERT INTO rpm_budget_execution (
    execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    budget_item_id, amount, occur_date, voucher_no, summary, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498021, '000000', 490001, p.undertaking_dept_id, p.leader_user_id,
    498011, 12000.00, DATE_SUB(CURDATE(), INTERVAL 2 MONTH), 'V-DEMO-001', '演示：材料费执行', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490001
  AND EXISTS (SELECT 1 FROM rpm_project_budget_item i WHERE i.item_id = 498011)
  AND NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498021);

INSERT INTO rpm_achievement (
    achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level,
    publish_org, publish_date, authors, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498031, '000000', 490001, 'PAPER', '演示论文：智能制造工艺综述', 'ACH-DEMO-001', 'OTHER',
    '演示期刊', DATE_SUB(CURDATE(), INTERVAL 30 DAY), '演示作者', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490001
  AND NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498031);

-- ----- 490002：预算 + 明细 + 执行 + 字段变更（已通过） -----
INSERT INTO rpm_project_budget (
    budget_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    version_no, budget_name, total_amount, budget_status,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498002, '000000', 490002, p.undertaking_dept_id, p.leader_user_id,
    1, '演示-经费总览预算V1', 80000.00, '1',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490002
  AND NOT EXISTS (SELECT 1 FROM rpm_project_budget WHERE budget_id = 498002);

INSERT INTO rpm_project_budget_item (
    item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id,
    subject_code, subject_name, amount, sort_order,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498012, '000000', 498002, p.undertaking_dept_id, p.leader_user_id,
    'D06', '　1.工资、薪金', 30000.00, 7,
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490002
  AND EXISTS (SELECT 1 FROM rpm_project_budget b WHERE b.budget_id = 498002 AND b.project_id = 490002)
  AND NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498012);

INSERT INTO rpm_budget_execution (
    execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    budget_item_id, amount, occur_date, voucher_no, summary, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498022, '000000', 490002, p.undertaking_dept_id, p.leader_user_id,
    498012, 8000.00, DATE_SUB(CURDATE(), INTERVAL 1 MONTH), 'V-DEMO-002', '演示：人员费用', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490002
  AND EXISTS (SELECT 1 FROM rpm_project_budget_item i WHERE i.item_id = 498012)
  AND NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498022);

INSERT INTO rpm_achievement (
    achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level,
    publish_org, publish_date, authors, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498032, '000000', 490002, 'PATENT', '演示专利：网关可靠性装置', 'ACH-DEMO-002', 'OTHER',
    '国家知识产权局', DATE_SUB(CURDATE(), INTERVAL 60 DAY), '演示发明人', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490002
  AND NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498032);

INSERT INTO rpm_project_change (
    change_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    change_title, change_content, before_snapshot, after_snapshot, change_status,
    flow_instance_id, apply_user_id, apply_time, finish_time, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498041, '000000', 490002, p.undertaking_dept_id, p.leader_user_id,
    '演示：计划结题日调整', '用于跨项目「字段变更申请」列表示例', '{}', '{}', 'APPROVED',
    NULL, p.leader_user_id, NOW(), NOW(), 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490002
  AND NOT EXISTS (SELECT 1 FROM rpm_project_change WHERE change_id = 498041);

-- ----- 490001：补充一条当月执行（便于「近 N 个月」汇总非零）-----
INSERT INTO rpm_budget_execution (
    execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    budget_item_id, amount, occur_date, voucher_no, summary, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498025, '000000', 490001, p.undertaking_dept_id, p.leader_user_id,
    498011, 3500.00, CURDATE(), 'V-DEMO-003', '演示：当月材料补充', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490001
  AND EXISTS (SELECT 1 FROM rpm_project_budget_item i WHERE i.item_id = 498011)
  AND NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498025);

-- ----- 490003：预算 + 明细 + 执行 + 成果 + 待审批字段变更 -----
INSERT INTO rpm_project_budget (
    budget_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    version_no, budget_name, total_amount, budget_status,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498003, '000000', 490003, p.undertaking_dept_id, p.leader_user_id,
    1, '演示-在研项目预算V1', 200000.00, '1',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490003
  AND NOT EXISTS (SELECT 1 FROM rpm_project_budget WHERE budget_id = 498003);

INSERT INTO rpm_project_budget_item (
    item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id,
    subject_code, subject_name, amount, sort_order,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498013, '000000', 498003, p.undertaking_dept_id, p.leader_user_id,
    'D03', '　2.燃料', 25000.00, 3,
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490003
  AND EXISTS (SELECT 1 FROM rpm_project_budget b WHERE b.budget_id = 498003 AND b.project_id = 490003)
  AND NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498013);

INSERT INTO rpm_budget_execution (
    execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    budget_item_id, amount, occur_date, voucher_no, summary, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498023, '000000', 490003, p.undertaking_dept_id, p.leader_user_id,
    498013, 15000.00, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 'V-DEMO-010', '演示：在研项目执行', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490003
  AND EXISTS (SELECT 1 FROM rpm_project_budget_item i WHERE i.item_id = 498013)
  AND NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498023);

INSERT INTO rpm_achievement (
    achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level,
    publish_org, publish_date, authors, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498033, '000000', 490003, 'SOFTWARE_COPYRIGHT', '演示软著：联调测试软件V1.0', 'ACH-DEMO-003', 'OTHER',
    '版权局', DATE_SUB(CURDATE(), INTERVAL 7 DAY), '演示著作权人', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490003
  AND NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498033);

INSERT INTO rpm_project_change (
    change_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    change_title, change_content, before_snapshot, after_snapshot, change_status,
    flow_instance_id, apply_user_id, apply_time, finish_time, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498042, '000000', 490003, p.undertaking_dept_id, p.leader_user_id,
    '演示：待审批的字段变更', '用于列表中「待审批」状态展示', '{"demo":true}', '{"demo":true}', 'APPROVING',
    NULL, p.leader_user_id, NOW(), NULL, 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490003
  AND NOT EXISTS (SELECT 1 FROM rpm_project_change WHERE change_id = 498042);

INSERT INTO rpm_project_change (
    change_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    change_title, change_content, before_snapshot, after_snapshot, change_status,
    flow_instance_id, apply_user_id, apply_time, finish_time, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498043, '000000', 490001, p.undertaking_dept_id, p.leader_user_id,
    '演示：已驳回的字段变更', '用于列表中「已驳回」状态展示', '{}', '{}', 'REJECTED',
    NULL, p.leader_user_id, NOW(), NOW(), 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490001
  AND NOT EXISTS (SELECT 1 FROM rpm_project_change WHERE change_id = 498043);

-- ----- 流程留痕：结构化履历 + 审批留痕（processTrace 聚合）-----
INSERT INTO rpm_project_status_log (
    log_id, tenant_id, project_id, change_type, field_code, before_value, after_value, change_reason, operator_id, operate_time, remark
)
SELECT
    498051, '000000', 490001, 'PROJECT_STATUS', 'project_status', 'IN_PROGRESS', 'ARCHIVED', '演示：结题归档写入履历', 1, DATE_SUB(NOW(), INTERVAL 15 DAY), 'rpm_module_overview_demo_seed'
FROM rpm_project p
WHERE p.project_id = 490001
  AND NOT EXISTS (SELECT 1 FROM rpm_project_status_log WHERE log_id = 498051);

INSERT INTO rpm_project_status_log (
    log_id, tenant_id, project_id, change_type, field_code, before_value, after_value, change_reason, operator_id, operate_time, remark
)
SELECT
    498052, '000000', 490002, 'APPLY_STATUS', 'apply_status', '1', '2', '演示：正式申报通过', 1, DATE_SUB(NOW(), INTERVAL 20 DAY), 'rpm_module_overview_demo_seed'
FROM rpm_project p
WHERE p.project_id = 490002
  AND NOT EXISTS (SELECT 1 FROM rpm_project_status_log WHERE log_id = 498052);

INSERT INTO rpm_project_status_log (
    log_id, tenant_id, project_id, change_type, field_code, before_value, after_value, change_reason, operator_id, operate_time, remark
)
SELECT
    498053, '000000', 490003, 'PROJECT_STATUS', 'project_status', 'APPROVING', 'IN_PROGRESS', '演示：立项进入在研', 1, DATE_SUB(NOW(), INTERVAL 3 DAY), 'rpm_module_overview_demo_seed'
FROM rpm_project p
WHERE p.project_id = 490003
  AND NOT EXISTS (SELECT 1 FROM rpm_project_status_log WHERE log_id = 498053);

INSERT INTO rpm_project_approval (
    approval_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    approval_stage, approval_title, flow_instance_id, node_code, approver_user_id,
    approval_result, approval_opinion, approval_time, sort_order, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498061, '000000', 490001, p.undertaking_dept_id, p.leader_user_id,
    'PRE_APPLY', '演示-预申报审批（通过）', NULL, NULL, 1,
    '1', '同意进入正式申报', DATE_SUB(NOW(), INTERVAL 90 DAY), 1, 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490001
  AND NOT EXISTS (SELECT 1 FROM rpm_project_approval WHERE approval_id = 498061);

INSERT INTO rpm_project_approval (
    approval_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    approval_stage, approval_title, flow_instance_id, node_code, approver_user_id,
    approval_result, approval_opinion, approval_time, sort_order, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498062, '000000', 490001, p.undertaking_dept_id, p.leader_user_id,
    'FORMAL_APPLY', '演示-正式申报审批（通过）', NULL, NULL, 1,
    '1', '准予立项', DATE_SUB(NOW(), INTERVAL 88 DAY), 2, 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490001
  AND NOT EXISTS (SELECT 1 FROM rpm_project_approval WHERE approval_id = 498062);

INSERT INTO rpm_project_approval (
    approval_id, tenant_id, project_id, undertaking_dept_id, leader_user_id,
    approval_stage, approval_title, flow_instance_id, node_code, approver_user_id,
    approval_result, approval_opinion, approval_time, sort_order, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498063, '000000', 490003, p.undertaking_dept_id, p.leader_user_id,
    'FORMAL_APPLY', '演示-在研项目正式申报（通过）', NULL, NULL, 1,
    '1', '准予在研执行', DATE_SUB(NOW(), INTERVAL 5 DAY), 1, 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM rpm_project p
WHERE p.project_id = 490003
  AND NOT EXISTS (SELECT 1 FROM rpm_project_approval WHERE approval_id = 498063);

-- ----- 占位 OSS（主库）+ 项目材料（科研库）-----
INSERT INTO `ry_vue_5.x`.sys_oss (
    oss_id, tenant_id, file_name, original_name, file_suffix, url,
    create_dept, create_time, create_by, update_time, update_by, service
)
SELECT
    498099099, '000000', 'rpm-demo-placeholder.txt', 'rpm-demo-placeholder.txt', 'txt',
    'https://example.com/rpm-demo-placeholder.txt',
    103, NOW(), 1, NOW(), 1, 'minio'
WHERE NOT EXISTS (SELECT 1 FROM `ry_vue_5.x`.sys_oss WHERE oss_id = 498099099);

INSERT INTO rpm_project_file (
    file_id, tenant_id, project_id, doc_type_id, oss_id, file_name, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498081, '000000', 490001, 9100100000000000002, 498099099,
    '演示-执行过程材料说明.txt', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490001)
  AND EXISTS (SELECT 1 FROM `ry_vue_5.x`.sys_oss WHERE oss_id = 498099099)
  AND NOT EXISTS (SELECT 1 FROM rpm_project_file WHERE file_id = 498081);

INSERT INTO rpm_project_file (
    file_id, tenant_id, project_id, doc_type_id, oss_id, file_name, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498082, '000000', 490002, 9100100000000000004, 498099099,
    '演示-经费相关附件说明.txt', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490002)
  AND EXISTS (SELECT 1 FROM `ry_vue_5.x`.sys_oss WHERE oss_id = 498099099)
  AND NOT EXISTS (SELECT 1 FROM rpm_project_file WHERE file_id = 498082);

INSERT INTO rpm_project_file (
    file_id, tenant_id, project_id, doc_type_id, oss_id, file_name, remark,
    create_dept, create_by, create_time, update_by, update_time, del_flag
)
SELECT
    498083, '000000', 490003, 9100100000000000002, 498099099,
    '演示-在研过程周报摘要.txt', 'rpm_module_overview_demo_seed',
    103, 1, NOW(), 1, NOW(), '0'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490003)
  AND EXISTS (SELECT 1 FROM `ry_vue_5.x`.sys_oss WHERE oss_id = 498099099)
  AND NOT EXISTS (SELECT 1 FROM rpm_project_file WHERE file_id = 498083);
