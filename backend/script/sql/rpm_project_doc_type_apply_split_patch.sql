-- 从库 rpm_research_project：立项材料拆分为开题报告 / 任务书 / 实施方案（概要设计对齐）
-- 幂等：INSERT IGNORE；保留原 APPLY_REPORT 供历史数据兼容

INSERT IGNORE INTO rpm_project_doc_type (doc_type_id, tenant_id, type_code, type_name, biz_phase, sort_order, status, remark, create_time)
VALUES
(9100100000000000009, '000000', 'OPENING_REPORT', '开题报告', 'APPLY', 11, '0', '立项阶段开题报告', NOW()),
(9100100000000000010, '000000', 'TASK_BOOK', '任务书', 'APPLY', 12, '0', '立项阶段任务书', NOW()),
(9100100000000000011, '000000', 'IMPLEMENTATION_PLAN', '实施方案', 'APPLY', 13, '0', '立项阶段实施方案', NOW());
