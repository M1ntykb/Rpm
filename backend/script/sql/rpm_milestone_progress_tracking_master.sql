-- 仅主库 ry_vue_5.x：里程碑节点类型字典（从 rpm_milestone_progress_tracking_patch.sql 拆出）
INSERT IGNORE INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
-- dict_id 勿用 206：与既有 rpm_rule_apply_stage 冲突，统一使用 207
(207, '000000', '里程碑节点类型', 'rpm_milestone_type', 103, 1, sysdate(), NULL, NULL, '科研-里程碑（进度报告/验收/结题等）');

INSERT IGNORE INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(20601, '000000', 1, '周/月度科研报告', 'PROGRESS_REPORT', 'rpm_milestone_type', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, '周期性进度汇报材料'),
(20602, '000000', 2, '中期检查/验收', 'MID_TERM', 'rpm_milestone_type', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '中期评估、中期报告等'),
(20603, '000000', 3, '结题/验收报告', 'FINAL_CLOSURE', 'rpm_milestone_type', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, '结题材料、验收结论等'),
(20604, '000000', 4, '阶段成果/交付物', 'DELIVERABLE', 'rpm_milestone_type', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, '非报告类关键交付节点'),
(20605, '000000', 5, '其他关键节点', 'OTHER', 'rpm_milestone_type', '', '', 'Y', 103, 1, sysdate(), NULL, NULL, '自定义节点');
