INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
SELECT 20035, '000000', 11, '已完结', 'COMPLETED', 'rpm_project_status', 'rpm-project-status-completed', 'success', 'N', 103, 1, sysdate(), '在研项目结题完结（系统完结）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_project_status' AND dict_value = 'COMPLETED');
