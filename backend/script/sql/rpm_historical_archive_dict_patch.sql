-- ============================================================================================
-- 历史项目归档：字典（主库 ry_vue_5.x）
-- 幂等：可重复执行；执行后请刷新 sys_dict 缓存
-- ============================================================================================

INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 20029, '000000', 0, '历史补录草稿', 'HISTORICAL_DRAFT', 'rpm_project_status', 'rpm-project-status-historical-draft', 'info', 'N', 103, 1, NOW(), NULL, NULL, '历史项目归档补录草稿'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_project_status' AND dict_value = 'HISTORICAL_DRAFT'
);

INSERT INTO sys_dict_type (dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 213, '000000', '项目录入来源', 'rpm_project_entry_source', 103, 1, NOW(), NULL, NULL, '科研-项目录入来源'
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'rpm_project_entry_source');

INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 21301, '000000', 1, '系统流转', 'SYSTEM', 'rpm_project_entry_source', '', 'primary', 'Y', 103, 1, NOW(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_project_entry_source' AND dict_value = 'SYSTEM');

INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 21302, '000000', 2, '历史补录', 'HISTORICAL', 'rpm_project_entry_source', '', 'warning', 'N', 103, 1, NOW(), NULL, NULL, ''
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_project_entry_source' AND dict_value = 'HISTORICAL');
