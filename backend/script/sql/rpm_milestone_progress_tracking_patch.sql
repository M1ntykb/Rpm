-- ============================================================================================
-- 里程碑「进度跟踪」增强：节点类型字典 + 里程碑表扩展列
-- 1）字典：请在主库 ry_vue_5.x 执行「第一节」
-- 2）表结构：请在从库 rpm_research_project 执行「第二节」（表 rpm_project_milestone 所在库）
-- 若列已存在，跳过第二节中报错的 ADD COLUMN 语句即可
-- ============================================================================================

-- ----------------------------
-- 第一节：主库 ry_vue_5.x — 里程碑节点类型
-- ----------------------------
INSERT IGNORE INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(207, '000000', '里程碑节点类型', 'rpm_milestone_type', 103, 1, sysdate(), NULL, NULL, '科研-里程碑（进度报告/验收/结题等）');

INSERT IGNORE INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(20601, '000000', 1, '周/月度科研报告', 'PROGRESS_REPORT', 'rpm_milestone_type', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, '周期性进度汇报材料'),
(20602, '000000', 2, '中期检查/验收', 'MID_TERM', 'rpm_milestone_type', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '中期评估、中期报告等'),
(20603, '000000', 3, '结题/验收报告', 'FINAL_CLOSURE', 'rpm_milestone_type', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, '结题材料、验收结论等'),
(20604, '000000', 4, '阶段成果/交付物', 'DELIVERABLE', 'rpm_milestone_type', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, '非报告类关键交付节点'),
(20605, '000000', 5, '其他关键节点', 'OTHER', 'rpm_milestone_type', '', '', 'Y', 103, 1, sysdate(), NULL, NULL, '自定义节点');

-- ----------------------------
-- 第二节：从库 rpm_research_project — rpm_project_milestone 扩展
-- ----------------------------
ALTER TABLE rpm_project_milestone
    ADD COLUMN milestone_type varchar(32) DEFAULT NULL COMMENT '节点类型（字典 rpm_milestone_type）' AFTER milestone_desc,
    ADD COLUMN report_period varchar(64) DEFAULT NULL COMMENT '报告周期/期次（如 2024-03、2024年第12周）' AFTER milestone_type,
    ADD COLUMN document_url varchar(500) DEFAULT NULL COMMENT '报告或文档外链地址' AFTER completion_note,
    ADD COLUMN attachment_oss_ids varchar(500) DEFAULT NULL COMMENT '附件OSS主键，逗号分隔' AFTER document_url;
