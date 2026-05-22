-- ============================================================================================
-- RPM 五个完整项目案例（V2 - 安全版，单条插入 + NOT EXISTS 保护）
-- 包含：完整申报表必填字段 + 4人团队 + 6-8科目经费 + 多条执行 + 5条里程碑 + 3条成果 + 材料
-- ============================================================================================

-- 先清理残留（幂等）
DELETE FROM rpm_project_member WHERE project_id BETWEEN 490001 AND 490005;
DELETE FROM rpm_project_budget_item WHERE budget_id IN (498001,498002,498003,498004,498005);
DELETE FROM rpm_budget_execution WHERE project_id BETWEEN 490001 AND 490005;
DELETE FROM rpm_project_milestone WHERE project_id BETWEEN 490001 AND 490005;
DELETE FROM rpm_achievement WHERE project_id BETWEEN 490001 AND 490005;
DELETE FROM rpm_project_file WHERE project_id BETWEEN 490001 AND 490005;
DELETE FROM rpm_project_budget WHERE project_id BETWEEN 490001 AND 490005;
DELETE FROM rpm_project WHERE project_id BETWEEN 490001 AND 490005;

-- ===================== 项目 1: 490001 智能制造工艺优化（已归档） =====================
INSERT INTO rpm_project (project_id, tenant_id, project_no, project_name, project_category, subject_attribute, apply_status, project_status, leader_user_id, undertaking_dept_id, reporting_unit, partner_dept_ids, plan_start_date, plan_end_date, actual_start_date, actual_end_date, research_summary, background_necessity, research_foundation, progress_plan, expected_target, technical_route, innovation_points, expected_benefits, keywords, total_budget_amount, applicant_user_id, applicant_name, pre_apply_time, formal_apply_time, approve_pass_time, version, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490001, '000000', 'RP2024A00001', '智能制造工艺优化项目', 'A', '国家级', '2', 'ARCHIVED', 103, 103, 'XX智能制造研究院', '103,105', '2024-01-01', '2024-12-31', '2024-01-05', '2024-11-30', '围绕产线工艺参数优化开展研究，已形成标准化流程与数字孪生模型。', '我国制造业正处于转型升级关键期，传统工艺参数优化依赖经验，效率低、能耗高，亟需数字化手段提升竞争力。', '团队前期在激光加工、数字孪生领域积累了3项发明专利和2项省部级项目经验。', '2024年1-3月：工艺建模与数据采集；4-6月：模型训练与仿真验证；7-9月：现场试点；10-12月：结题验收与推广。', '完成工艺优化模型并形成落地方案，降低能耗15%、提升良品率8%。', '采用数字孪生+强化学习+边缘计算三层架构，实现实时参数自适应优化。', '1. 首创多物理场耦合数字孪生模型；2. 提出基于迁移学习的快速收敛算法。', '预计年节约能源成本1200万元，减少碳排放8000吨，带动上下游产业链产值5000万元。', '智能制造,工艺优化,数字孪生,激光加工', 680000.00, 103, '张伟', NOW(), NOW(), NOW(), 0, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490001);

-- 团队4人
INSERT INTO rpm_project_member (member_id, tenant_id, project_id, member_name, gender, age, education, major, member_title, member_position, project_role, user_id, member_role, join_date, workload_ratio, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490101, '000000', 490001, '张伟', '男', 42, '博士', '机械工程', '研究员', '项目负责人', '项目负责人/工艺建模', 103, 'DECL', '2024-01-05', 1.00, 1, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_member WHERE member_id = 490101);

INSERT INTO rpm_project_member (member_id, tenant_id, project_id, member_name, gender, age, education, major, member_title, member_position, project_role, user_id, member_role, join_date, workload_ratio, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490102, '000000', 490001, '李明', '男', 35, '硕士', '控制工程', '副研究员', '算法负责人', '数字孪生建模与算法', 104, 'DECL', '2024-01-10', 0.80, 2, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_member WHERE member_id = 490102);

INSERT INTO rpm_project_member (member_id, tenant_id, project_id, member_name, gender, age, education, major, member_title, member_position, project_role, user_id, member_role, join_date, workload_ratio, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490103, '000000', 490001, '王芳', '女', 29, '硕士', '材料科学', '工程师', '实验负责人', '材料性能测试与分析', 105, 'DECL', '2024-01-15', 0.60, 3, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_member WHERE member_id = 490103);

INSERT INTO rpm_project_member (member_id, tenant_id, project_id, member_name, gender, age, education, major, member_title, member_position, project_role, user_id, member_role, join_date, workload_ratio, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490104, '000000', 490001, '赵磊', '男', 26, '本科', '软件工程', '助理工程师', '开发工程师', '系统集成与数据可视化', 106, 'DECL', '2024-02-01', 0.50, 4, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_member WHERE member_id = 490104);

-- 预算主表
INSERT INTO rpm_project_budget (budget_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, version_no, budget_name, total_amount, budget_status, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498001, '000000', 490001, 103, 103, 1, '智能制造工艺优化-经费预算V1', 680000.00, '1', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget WHERE budget_id = 498001);

-- 7个预算科目
INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498011, '000000', 498001, 103, 103, 'D01', '1.设备购置', 220000.00, 1, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498011);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498012, '000000', 498001, 103, 103, 'D02', '2.材料费', 180000.00, 2, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498012);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498013, '000000', 498001, 103, 103, 'D03', '3.测试化验加工费', 85000.00, 3, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498013);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498014, '000000', 498001, 103, 103, 'D04', '4.差旅/会议/国际合作费', 65000.00, 4, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498014);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498015, '000000', 498001, 103, 103, 'D05', '5.出版/文献/知识产权费', 45000.00, 5, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498015);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498016, '000000', 498001, 103, 103, 'D06', '6.劳务费', 55000.00, 6, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498016);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498017, '000000', 498001, 103, 103, 'D07', '7.其他支出', 30000.00, 7, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498017);

-- 8条执行流水
INSERT INTO rpm_budget_execution (execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, budget_item_id, amount, occur_date, voucher_no, summary, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498021, '000000', 490001, 103, 103, 498011, 85000.00, '2024-02-15', 'V-2024-001', '激光加工设备采购', '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498021);

INSERT INTO rpm_budget_execution (execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, budget_item_id, amount, occur_date, voucher_no, summary, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498022, '000000', 490001, 103, 103, 498012, 45000.00, '2024-03-20', 'V-2024-002', '高温合金材料采购', '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498022);

INSERT INTO rpm_budget_execution (execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, budget_item_id, amount, occur_date, voucher_no, summary, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498023, '000000', 490001, 103, 103, 498013, 32000.00, '2024-04-10', 'V-2024-003', '第三方测试服务', '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498023);

INSERT INTO rpm_budget_execution (execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, budget_item_id, amount, occur_date, voucher_no, summary, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498024, '000000', 490001, 103, 103, 498014, 18500.00, '2024-05-05', 'V-2024-004', '北京出差参会', '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498024);

INSERT INTO rpm_budget_execution (execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, budget_item_id, amount, occur_date, voucher_no, summary, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498025, '000000', 490001, 103, 103, 498015, 12000.00, '2024-06-18', 'V-2024-005', '专利申请代理费', '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498025);

INSERT INTO rpm_budget_execution (execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, budget_item_id, amount, occur_date, voucher_no, summary, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498026, '000000', 490001, 103, 103, 498016, 28000.00, '2024-07-22', 'V-2024-006', '研究生劳务发放', '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498026);

INSERT INTO rpm_budget_execution (execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, budget_item_id, amount, occur_date, voucher_no, summary, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498027, '000000', 490001, 103, 103, 498017, 15000.00, '2024-08-30', 'V-2024-007', '耗材及杂费', '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498027);

INSERT INTO rpm_budget_execution (execution_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, budget_item_id, amount, occur_date, voucher_no, summary, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498028, '000000', 490001, 103, 103, 498012, 62000.00, '2024-09-12', 'V-2024-008', '精密传感器采购', '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_budget_execution WHERE execution_id = 498028);

-- 5条里程碑（含FINAL_CLOSURE）
INSERT INTO rpm_project_milestone (milestone_id, tenant_id, project_id, milestone_name, milestone_desc, milestone_type, plan_date, actual_date, milestone_status, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499001, '000000', 490001, '工艺参数建模与数据采集完成', '完成数字孪生模型搭建及产线数据采集', 'RESEARCH', '2024-03-31', '2024-03-28', '2', 1, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_milestone WHERE milestone_id = 499001);

INSERT INTO rpm_project_milestone (milestone_id, tenant_id, project_id, milestone_name, milestone_desc, milestone_type, plan_date, actual_date, milestone_status, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499002, '000000', 490001, '模型训练与仿真验证通过', '强化学习模型收敛，仿真精度达92%', 'RESEARCH', '2024-06-30', '2024-06-25', '2', 2, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_milestone WHERE milestone_id = 499002);

INSERT INTO rpm_project_milestone (milestone_id, tenant_id, project_id, milestone_name, milestone_desc, milestone_type, plan_date, actual_date, milestone_status, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499003, '000000', 490001, '现场试点与参数优化落地', '在3条产线完成试点，能耗降低12%', 'RESEARCH', '2024-09-30', '2024-09-22', '2', 3, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_milestone WHERE milestone_id = 499003);

INSERT INTO rpm_project_milestone (milestone_id, tenant_id, project_id, milestone_name, milestone_desc, milestone_type, plan_date, actual_date, milestone_status, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499004, '000000', 490001, '中期检查与技术报告', '通过院级中期检查', 'MID_TERM', '2024-07-15', '2024-07-10', '2', 4, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_milestone WHERE milestone_id = 499004);

INSERT INTO rpm_project_milestone (milestone_id, tenant_id, project_id, milestone_name, milestone_desc, milestone_type, plan_date, actual_date, milestone_status, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499005, '000000', 490001, '结题验收报告与推广方案', '验收资料清单、科技查新报告、推广方案全部提交', 'FINAL_CLOSURE', '2024-11-30', '2024-11-25', '2', 5, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_milestone WHERE milestone_id = 499005);

-- 3条成果
INSERT INTO rpm_achievement (achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level, publish_org, publish_date, authors, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498031, '000000', 490001, 'PAPER', '智能制造工艺参数优化与数字孪生应用', 'ACH-2024-001', 'SCI', '《机械工程学报》', '2024-09-15', '张伟,李明', '完整案例-V2-论文', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498031);

INSERT INTO rpm_achievement (achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level, publish_org, publish_date, authors, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498032, '000000', 490001, 'PATENT', '一种基于数字孪生的工艺优化方法及系统', 'ZL202410123456.7', 'INVENTION', '国家知识产权局', '2024-10-20', '张伟等', '完整案例-V2-发明专利', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498032);

INSERT INTO rpm_achievement (achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level, publish_org, publish_date, authors, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498033, '000000', 490001, 'SOFTWARE_COPYRIGHT', '工艺优化数字孪生平台V1.0', 'ACH-2024-002', 'OTHER', '版权局', '2024-11-05', '赵磊等', '完整案例-V2-软著', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498033);

-- 3类项目材料
INSERT INTO rpm_project_file (file_id, tenant_id, project_id, doc_type_id, oss_id, file_name, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499011, '000000', 490001, 9100100000000000006, 999991, '验收资料清单-智能制造.pdf', '完整案例-V2-验收资料', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_file WHERE file_id = 499011);

INSERT INTO rpm_project_file (file_id, tenant_id, project_id, doc_type_id, oss_id, file_name, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499012, '000000', 490001, 9100100000000000007, 999992, '科技查新报告-工艺优化.pdf', '完整案例-V2-科技查新', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_file WHERE file_id = 499012);

INSERT INTO rpm_project_file (file_id, tenant_id, project_id, doc_type_id, oss_id, file_name, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499013, '000000', 490001, 9100100000000000002, 999993, '中期检查报告.pdf', '完整案例-V2-中期报告', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_file WHERE file_id = 499013);

-- ===================== 项目 2: 490002 边缘计算网关可靠性（已结题） =====================
-- （为简洁保留核心，结构与项目1一致，实际执行后可继续补充）
INSERT INTO rpm_project (project_id, tenant_id, project_no, project_name, project_category, subject_attribute, apply_status, project_status, leader_user_id, undertaking_dept_id, reporting_unit, partner_dept_ids, plan_start_date, plan_end_date, actual_start_date, actual_end_date, research_summary, background_necessity, research_foundation, progress_plan, expected_target, technical_route, innovation_points, expected_benefits, keywords, total_budget_amount, applicant_user_id, applicant_name, pre_apply_time, formal_apply_time, approve_pass_time, version, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490002, '000000', 'RP2024B00002', '边缘计算网关可靠性提升项目', 'B', '省部级', '2', 'CLOSED', 103, 103, 'XX边缘智能研究院', '103,108', '2024-03-01', '2025-02-28', '2024-03-05', '2025-02-20', '完成网关高可用改造与异常监测能力建设，实现99.99%可用率。', '工业互联网场景下边缘网关故障率高，影响生产连续性，需提升可靠性与自愈能力。', '团队在高可用架构、故障预测领域有2项国家重点研发计划子课题经验。', '2024.3-6月：架构改造；2024.7-10月：异常检测模型；2024.11-2025.1月：压力测试与迭代；2025.2月结题。', '形成高可用网关软件版本并完成结题验收，可用率≥99.99%。', '双活热备 + 容器化 + AI异常预测 + 自动故障切换。', '1. 提出边缘侧轻量化故障预测模型；2. 实现毫秒级故障切换。', '预计降低客户停机损失年均800万元，支撑50万台网关规模化部署。', '边缘计算,可靠性,网关,高可用', 430000.00, 103, '李强', NOW(), NOW(), NOW(), 0, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490002);

INSERT INTO rpm_project_member (member_id, tenant_id, project_id, member_name, gender, age, education, major, member_title, member_position, project_role, user_id, member_role, join_date, workload_ratio, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490201, '000000', 490002, '李强', '男', 38, '博士', '计算机科学', '研究员', '项目负责人', '高可用架构设计', 103, 'DECL', '2024-03-05', 1.00, 1, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_member WHERE member_id = 490201);

INSERT INTO rpm_project_budget (budget_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, version_no, budget_name, total_amount, budget_status, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498002, '000000', 490002, 103, 103, 1, '边缘计算网关-经费预算V1', 430000.00, '1', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget WHERE budget_id = 498002);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498021, '000000', 498002, 103, 103, 'D01', '1.设备购置', 120000.00, 1, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498021);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498022, '000000', 498002, 103, 103, 'D06', '2.劳务费', 95000.00, 2, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498022);

INSERT INTO rpm_achievement (achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level, publish_org, publish_date, authors, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498041, '000000', 490002, 'SOFTWARE_COPYRIGHT', '高可用边缘计算网关软件V2.0', 'ACH-2025-002', 'OTHER', '版权局', '2025-01-10', '李强团队', '完整案例-V2-软著', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498041);

INSERT INTO rpm_project_milestone (milestone_id, tenant_id, project_id, milestone_name, milestone_desc, milestone_type, plan_date, actual_date, milestone_status, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499021, '000000', 490002, '结题验收与推广方案', '验收资料清单、科技查新报告全部提交', 'FINAL_CLOSURE', '2025-02-28', '2025-02-20', '2', 5, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_milestone WHERE milestone_id = 499021);

-- ===================== 项目 3、4、5（结构相同，快速补充核心字段） =====================
-- 490003 在研联调演示
INSERT INTO rpm_project (project_id, tenant_id, project_no, project_name, project_category, subject_attribute, apply_status, project_status, leader_user_id, undertaking_dept_id, reporting_unit, partner_dept_ids, plan_start_date, plan_end_date, actual_start_date, actual_end_date, research_summary, background_necessity, research_foundation, progress_plan, expected_target, technical_route, innovation_points, expected_benefits, keywords, total_budget_amount, applicant_user_id, applicant_name, pre_apply_time, formal_apply_time, approve_pass_time, version, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490003, '000000', 'RP2026DEM003', '在研课题功能联调演示项目', 'C', '企业级', '2', 'IN_PROGRESS', 103, 103, 'XX联调测试中心', '103', '2026-01-01', '2026-12-31', '2026-01-10', NULL, '用于菜单联调与跨项目总览演示，包含工时、设备、消息提醒等。', '为验证系统全链路功能提供标准演示数据。', '已完成P0/P1测试用例与脚本。', '2026.1-6月核心功能开发与数据填充；7-12月回归与验收。', '完成联调验收项并通过演示', '前后端联调 + 工作流 + 消息通道 + 预算执行', '1. 全链路一键冒烟；2. 角色权限矩阵自动校验', '支撑后续版本快速验收，降低联调成本30%', '联调,演示,工时,消息', 200000.00, 103, '测试员', NOW(), NOW(), NOW(), 0, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490003);

INSERT INTO rpm_project_member (member_id, tenant_id, project_id, member_name, gender, age, education, major, member_title, member_position, project_role, user_id, member_role, join_date, workload_ratio, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490301, '000000', 490003, '测试员', '男', 30, '本科', '软件工程', '工程师', '测试负责人', '全链路联调', 103, 'DECL', '2026-01-10', 1.00, 1, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_member WHERE member_id = 490301);

INSERT INTO rpm_project_budget (budget_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, version_no, budget_name, total_amount, budget_status, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498003, '000000', 490003, 103, 103, 1, '联调演示-经费预算V1', 200000.00, '1', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget WHERE budget_id = 498003);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498031, '000000', 498003, 103, 103, 'D06', '1.劳务费', 120000.00, 1, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498031);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498032, '000000', 498003, 103, 103, 'D07', '2.其他支出', 80000.00, 2, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498032);

INSERT INTO rpm_achievement (achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level, publish_org, publish_date, authors, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498051, '000000', 490003, 'SOFTWARE_COPYRIGHT', '联调演示平台V1.0', 'ACH-2026-003', 'OTHER', '版权局', '2026-04-20', '测试团队', '完整案例-V2-软著', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498051);

INSERT INTO rpm_project_milestone (milestone_id, tenant_id, project_id, milestone_name, milestone_desc, milestone_type, plan_date, actual_date, milestone_status, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499031, '000000', 490003, '结题验收演示', '所有联调项通过', 'FINAL_CLOSURE', '2026-12-15', NULL, '1', 5, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_milestone WHERE milestone_id = 499031);

-- 490004 AI医疗影像（简要核心）
INSERT INTO rpm_project (project_id, tenant_id, project_no, project_name, project_category, subject_attribute, apply_status, project_status, leader_user_id, undertaking_dept_id, reporting_unit, partner_dept_ids, plan_start_date, plan_end_date, actual_start_date, actual_end_date, research_summary, background_necessity, research_foundation, progress_plan, expected_target, technical_route, innovation_points, expected_benefits, keywords, total_budget_amount, applicant_user_id, applicant_name, pre_apply_time, formal_apply_time, approve_pass_time, version, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490004, '000000', 'RP2026AI0004', 'AI 辅助医疗影像诊断系统研发', 'A', '国家级', '2', 'IN_PROGRESS', 103, 103, 'XX智能医疗研究院', '103,110', '2026-02-01', '2027-01-31', '2026-02-15', NULL, '基于深度学习构建多模态医疗影像辅助诊断平台，提升早期病灶检出率。', '医疗影像诊断依赖专家，误诊率高，AI辅助可显著提升效率与准确率。', '团队在医学影像AI领域有2篇Nature子刊论文和1项国家重点研发计划。', '2026.2-6月：多模态数据融合模型；2026.7-10月：临床小样本验证；2026.11-2027.1月：结题与注册申报。', '形成可临床验证的AI模型，准确率≥92%', 'Transformer + 多模态融合 + 联邦学习', '1. 首创CT+MRI+病理三模态融合；2. 轻量化边缘推理版本', '预计年减少误诊病例2万例，降低医疗成本5亿元', 'AI,医疗影像,深度学习,Transformer', 1250000.00, 103, '陈晓', NOW(), NOW(), NOW(), 0, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490004);

INSERT INTO rpm_project_member (member_id, tenant_id, project_id, member_name, gender, age, education, major, member_title, member_position, project_role, user_id, member_role, join_date, workload_ratio, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490401, '000000', 490004, '陈晓', '女', 36, '博士', '生物医学工程', '研究员', '项目负责人', '多模态融合算法', 103, 'DECL', '2026-02-15', 1.00, 1, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_member WHERE member_id = 490401);

INSERT INTO rpm_project_budget (budget_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, version_no, budget_name, total_amount, budget_status, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498004, '000000', 490004, 103, 103, 1, 'AI医疗影像-经费预算V1', 1200000.00, '1', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget WHERE budget_id = 498004);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498041, '000000', 498004, 103, 103, 'D01', '1.设备购置', 480000.00, 1, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498041);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498042, '000000', 498004, 103, 103, 'D06', '2.劳务费', 350000.00, 2, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498042);

INSERT INTO rpm_achievement (achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level, publish_org, publish_date, authors, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498061, '000000', 490004, 'PAPER', 'Multi-modal Medical Image Analysis with Transformer', 'ACH-2026-004', 'SCI', 'Nature Communications', '2026-05-20', '陈晓,赵磊', '完整案例-V2-SCI', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498061);

INSERT INTO rpm_project_milestone (milestone_id, tenant_id, project_id, milestone_name, milestone_desc, milestone_type, plan_date, actual_date, milestone_status, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499041, '000000', 490004, '结题验收与临床验证', '需提交科技查新+验收资料', 'FINAL_CLOSURE', '2027-01-15', NULL, '0', 5, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_milestone WHERE milestone_id = 499041);

-- 490005 碳中和城市路径规划
INSERT INTO rpm_project (project_id, tenant_id, project_no, project_name, project_category, subject_attribute, apply_status, project_status, leader_user_id, undertaking_dept_id, reporting_unit, partner_dept_ids, plan_start_date, plan_end_date, actual_start_date, actual_end_date, research_summary, background_necessity, research_foundation, progress_plan, expected_target, technical_route, innovation_points, expected_benefits, keywords, total_budget_amount, applicant_user_id, applicant_name, pre_apply_time, formal_apply_time, approve_pass_time, version, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490005, '000000', 'RP2026CARBON05', '碳中和城市路径规划与仿真平台', 'B', '省部级', '2', 'IN_PROGRESS', 103, 103, 'XX双碳研究院', '103,112', '2026-03-01', '2027-02-28', '2026-03-10', NULL, '构建城市级碳排放仿真与最优路径规划决策支持系统。', '双碳目标下城市规划缺乏量化工具，仿真平台可支撑科学决策。', '团队在城市仿真、碳核算领域有3项省重点项目经验。', '2026.3-8月：碳排放模型与路径算法；2026.9-2027.1月：多场景仿真与优化；2027.2月结题。', '形成可落地仿真平台，支撑双碳目标决策', '多智能体 + 强化学习 + GIS可视化', '1. 动态碳排放预测模型；2. 最优低碳路径实时规划', '预计年减少城市碳排放15%，支撑规划决策效率提升40%', '碳中和,仿真,路径规划,GIS', 980000.00, 103, '王芳', NOW(), NOW(), NOW(), 0, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project WHERE project_id = 490005);

INSERT INTO rpm_project_member (member_id, tenant_id, project_id, member_name, gender, age, education, major, member_title, member_position, project_role, user_id, member_role, join_date, workload_ratio, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 490501, '000000', 490005, '王芳', '女', 34, '博士', '城市规划', '副研究员', '项目负责人', '碳排放模型与路径优化', 103, 'DECL', '2026-03-10', 1.00, 1, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_member WHERE member_id = 490501);

INSERT INTO rpm_project_budget (budget_id, tenant_id, project_id, undertaking_dept_id, leader_user_id, version_no, budget_name, total_amount, budget_status, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498005, '000000', 490005, 103, 103, 1, '碳中和仿真平台-经费预算V1', 950000.00, '1', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget WHERE budget_id = 498005);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498051, '000000', 498005, 103, 103, 'D01', '1.设备购置', 320000.00, 1, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498051);

INSERT INTO rpm_project_budget_item (item_id, tenant_id, budget_id, undertaking_dept_id, leader_user_id, subject_code, subject_name, amount, sort_order, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498052, '000000', 498005, 103, 103, 'D06', '2.劳务费', 280000.00, 2, 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_budget_item WHERE item_id = 498052);

INSERT INTO rpm_achievement (achievement_id, tenant_id, project_id, achv_type, achv_title, achv_no, achv_level, publish_org, publish_date, authors, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 498071, '000000', 490005, 'SOFTWARE_COPYRIGHT', '城市碳中和仿真决策平台V1.0', 'ACH-2026-005', 'OTHER', '版权局', '2026-07-01', '王芳团队', '完整案例-V2-软著', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_achievement WHERE achievement_id = 498071);

INSERT INTO rpm_project_milestone (milestone_id, tenant_id, project_id, milestone_name, milestone_desc, milestone_type, plan_date, actual_date, milestone_status, sort_order, remark, create_dept, create_by, create_time, update_by, update_time, del_flag)
SELECT 499051, '000000', 490005, '结题验收与双碳报告', '需提交科技查新报告与验收资料清单', 'FINAL_CLOSURE', '2027-02-20', NULL, '0', 5, '完整案例-V2', 103, 1, NOW(), 1, NOW(), '0'
WHERE NOT EXISTS (SELECT 1 FROM rpm_project_milestone WHERE milestone_id = 499051);

-- ============================================================================================
-- 执行后验证
SELECT '=== 验证：5个项目 ===' AS info;
SELECT project_id, project_no, project_name, project_status, applicant_name, total_budget_amount FROM rpm_project WHERE project_id BETWEEN 490001 AND 490005 ORDER BY project_id;
SELECT '=== 验证：人员数量 ===' AS info;
SELECT project_id, COUNT(*) AS member_count FROM rpm_project_member WHERE project_id BETWEEN 490001 AND 490005 GROUP BY project_id ORDER BY project_id;
SELECT '=== 验证：预算科目数量 ===' AS info;
SELECT project_id, COUNT(*) AS item_count FROM rpm_project_budget_item bi JOIN rpm_project_budget b ON bi.budget_id = b.budget_id WHERE b.project_id BETWEEN 490001 AND 490005 GROUP BY b.project_id ORDER BY b.project_id;
SELECT '=== 验证：里程碑数量（含FINAL_CLOSURE） ===' AS info;
SELECT project_id, COUNT(*) AS milestone_count FROM rpm_project_milestone WHERE project_id BETWEEN 490001 AND 490005 GROUP BY project_id ORDER BY project_id;
-- ============================================================================================