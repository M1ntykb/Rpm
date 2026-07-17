-- 主库：项目生命周期字典增加「结题审批中」
INSERT INTO sys_dict_data (dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, remark)
SELECT 20036, '000000', 10, '结题审批中', 'CLOSING', 'rpm_project_status', 'rpm-project-status-closing', 'warning', 'N', 103, 1, sysdate(), '在研项目已提交结题完结审批，流程办结前中间态'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_project_status' AND dict_value = 'CLOSING');
