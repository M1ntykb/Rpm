-- 概要设计补充：立项「决议会议纪要」+ 结题「验收资料清单」「科技查新报告」材料类型
-- 从库：rpm_research_project（与 rpm_project_doc_type 同库）
-- 幂等：INSERT IGNORE（含主键 doc_type_id；已存在则跳过）

INSERT IGNORE INTO rpm_project_doc_type (doc_type_id, tenant_id, type_code, type_name, biz_phase, sort_order, status, remark, create_time)
VALUES
(9100100000000000006, '000000', 'RESOLUTION_MINUTES', '决议会议纪要', 'APPLY', 12, '0', '立项/评审决议与会议纪要（概要设计补充）', NOW()),
(9100100000000000007, '000000', 'ACCEPT_MATERIAL_LIST', '验收资料清单', 'ACCEPTANCE', 27, '0', '结题验收支撑材料目录或清单', NOW()),
(9100100000000000008, '000000', 'TECH_NOVELTY_SEARCH', '科技查新报告', 'ACCEPTANCE', 28, '0', '结题/验收用科技查新等材料', NOW());
