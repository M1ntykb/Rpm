-- Gap dict types: ids 203-205 taken by rpm_plan_rule_menu_dict.sql; use 208-210. DB: ry_vue_5.x

INSERT IGNORE INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(208, '000000', 'Milestone status', 'rpm_milestone_status', 103, 1, sysdate(), NULL, NULL, 'RPM milestone status'),
(209, '000000', 'Achievement type', 'rpm_achv_type', 103, 1, sysdate(), NULL, NULL, 'RPM achievement type'),
(210, '000000', 'Budget status', 'rpm_budget_status', 103, 1, sysdate(), NULL, NULL, 'RPM budget status');

INSERT IGNORE INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(20801, '000000', 1, 'Not started', '0', 'rpm_milestone_status', '', 'info', 'Y', 103, 1, sysdate(), NULL, NULL, ''),
(20802, '000000', 2, 'In progress', '1', 'rpm_milestone_status', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20803, '000000', 3, 'Done', '2', 'rpm_milestone_status', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20804, '000000', 4, 'Delayed', '3', 'rpm_milestone_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20901, '000000', 1, 'Paper', 'PAPER', 'rpm_achv_type', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20902, '000000', 2, 'Patent', 'PATENT', 'rpm_achv_type', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20903, '000000', 3, 'Software copyright', 'SOFTWARE_COPYRIGHT', 'rpm_achv_type', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20904, '000000', 4, 'Book', 'BOOK', 'rpm_achv_type', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20905, '000000', 5, 'Award', 'AWARD', 'rpm_achv_type', '', 'danger', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20906, '000000', 6, 'Standard', 'STANDARD', 'rpm_achv_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20907, '000000', 7, 'Other', 'OTHER', 'rpm_achv_type', '', '', 'Y', 103, 1, sysdate(), NULL, NULL, ''),
(21001, '000000', 1, 'Draft', '0', 'rpm_budget_status', '', 'info', 'Y', 103, 1, sysdate(), NULL, NULL, ''),
(21002, '000000', 2, 'Submitted', '1', 'rpm_budget_status', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(21003, '000000', 3, 'Locked', '2', 'rpm_budget_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(21004, '000000', 4, 'Void', '3', 'rpm_budget_status', '', 'danger', 'N', 103, 1, sysdate(), NULL, NULL, '');
