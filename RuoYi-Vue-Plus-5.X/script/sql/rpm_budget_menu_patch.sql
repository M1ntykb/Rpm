-- ============================================================================================
-- 在研模块（预算主表 + 预算明细）菜单与权限补丁
-- 执行库：ry_vue_5.x
-- 前置：已执行 rpm_project_menu_dict.sql
-- ============================================================================================

-- 字典：预算状态
INSERT IGNORE INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(205, '000000', '预算状态', 'rpm_budget_status', 103, 1, sysdate(), NULL, NULL, '科研-预算状态');

INSERT IGNORE INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(20501, '000000', 1, '草稿', '0', 'rpm_budget_status', '', 'info', 'Y', 103, 1, sysdate(), NULL, NULL, ''),
(20502, '000000', 2, '已提交', '1', 'rpm_budget_status', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20503, '000000', 3, '已锁定', '2', 'rpm_budget_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20504, '000000', 4, '已作废', '3', 'rpm_budget_status', '', 'danger', 'N', 103, 1, sysdate(), NULL, NULL, '');

-- 菜单：预算主表
INSERT IGNORE INTO sys_menu VALUES
(1750, '项目预算', 1700, 7, 'budget', 'rpm/project/budget/index', '', 1, 0, 'C', '0', '0', 'rpm:budget:list', 'wallet', 103, 1, sysdate(), NULL, NULL, '在研项目预算主表');
INSERT IGNORE INTO sys_menu VALUES
(1751, '预算查询', 1750, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budget:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1752, '预算新增', 1750, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budget:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1753, '预算修改', 1750, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budget:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1754, '预算删除', 1750, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budget:remove', '#', 103, 1, sysdate(), NULL, NULL, '');

-- 菜单：预算明细
INSERT IGNORE INTO sys_menu VALUES
(1760, '预算明细', 1700, 8, 'budgetItem', 'rpm/project/budget/item/index', '', 1, 0, 'C', '0', '0', 'rpm:budgetItem:list', 'tickets', 103, 1, sysdate(), NULL, NULL, '在研项目预算明细');
INSERT IGNORE INTO sys_menu VALUES
(1761, '预算明细查询', 1760, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budgetItem:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1762, '预算明细新增', 1760, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budgetItem:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1763, '预算明细修改', 1760, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budgetItem:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1764, '预算明细删除', 1760, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:budgetItem:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
