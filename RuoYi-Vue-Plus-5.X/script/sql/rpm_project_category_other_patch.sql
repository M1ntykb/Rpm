-- ============================================================================================
-- 项目类别字典补丁：新增 O=其他
-- 执行库：ry_vue_5.x
-- ============================================================================================

INSERT INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 20014, '000000', 4, '其他', 'O', 'rpm_project_category', '', 'info', 'N', 103, 1, SYSDATE(), NULL, NULL, '科研-自定义其他类别'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_dict_data
    WHERE dict_type = 'rpm_project_category'
      AND dict_value = 'O'
      AND tenant_id = '000000'
);
