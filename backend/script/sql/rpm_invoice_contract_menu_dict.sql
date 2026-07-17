-- ============================================================================================
-- 发票识别 / 项目合同：菜单、字典、角色权限
-- 执行库：master（ry_vue_5.x）
-- 前置：科研经费目录 menu_id=1850 已存在（rpm_menu_restructure_and_approval_fix.sql）
-- ============================================================================================

-- 字典：合同状态
INSERT INTO sys_dict_type
SELECT 230, '000000', '科研合同状态', 'rpm_contract_status', 103, 1, sysdate(), NULL, NULL, '科研-项目合同状态'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'rpm_contract_status');

INSERT INTO sys_dict_data
SELECT 20230, '000000', 1, '草稿', 'DRAFT', 'rpm_contract_status', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_contract_status' AND dict_value = 'DRAFT');
INSERT INTO sys_dict_data
SELECT 20231, '000000', 2, '生效', 'EFFECTIVE', 'rpm_contract_status', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_contract_status' AND dict_value = 'EFFECTIVE');
INSERT INTO sys_dict_data
SELECT 20232, '000000', 3, '已到期', 'EXPIRED', 'rpm_contract_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_contract_status' AND dict_value = 'EXPIRED');
INSERT INTO sys_dict_data
SELECT 20233, '000000', 4, '已终止', 'TERMINATED', 'rpm_contract_status', '', 'danger', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_contract_status' AND dict_value = 'TERMINATED');

-- 字典：合同类型
INSERT INTO sys_dict_type
SELECT 231, '000000', '科研合同类型', 'rpm_contract_type', 103, 1, sysdate(), NULL, NULL, '科研-项目合同类型'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'rpm_contract_type');

INSERT INTO sys_dict_data
SELECT 20240, '000000', 1, '研发合作', 'RESEARCH_COOP', 'rpm_contract_type', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_contract_type' AND dict_value = 'RESEARCH_COOP');
INSERT INTO sys_dict_data
SELECT 20241, '000000', 2, '技术服务', 'TECH_SERVICE', 'rpm_contract_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_contract_type' AND dict_value = 'TECH_SERVICE');
INSERT INTO sys_dict_data
SELECT 20242, '000000', 3, '技术开发', 'TECH_DEV', 'rpm_contract_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_contract_type' AND dict_value = 'TECH_DEV');
INSERT INTO sys_dict_data
SELECT 20243, '000000', 4, '设备采购', 'EQUIPMENT', 'rpm_contract_type', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_contract_type' AND dict_value = 'EQUIPMENT');
INSERT INTO sys_dict_data
SELECT 20244, '000000', 5, '其他', 'OTHER', 'rpm_contract_type', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'rpm_contract_type' AND dict_value = 'OTHER');

-- 菜单：发票识别（挂科研经费 1850）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1960, '账单上传', 1850, 5, 'invoice', 'rpm/project/invoice/index', '', 1, 0, 'C', '0', '0', 'rpm:invoice:list', 'documentation', 103, 1, NOW(), NULL, NULL, '账单上传与预算科目归类（支持超预算记录）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1960 OR component = 'rpm/project/invoice/index');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1961, '账单查询', 1960, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:invoice:query', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1961);
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1962, '账单新增', 1960, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:invoice:add', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1962);
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1963, '账单修改', 1960, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:invoice:edit', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1963);
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1964, '账单删除', 1960, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:invoice:remove', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1964);
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1965, '账单入账', 1960, 5, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:invoice:toExecution', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1965);
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1966, '账单导出', 1960, 6, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:invoice:export', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1966);

-- 菜单：项目合同
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1970, '项目合同', 1850, 6, 'contract', 'rpm/project/contract/index', '', 1, 0, 'C', '0', '0', 'rpm:contract:list', 'documentation', 103, 1, NOW(), NULL, NULL, '科研项目合同台账'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1970 OR component = 'rpm/project/contract/index');

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1971, '合同查询', 1970, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:contract:query', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1971);
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1972, '合同新增', 1970, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:contract:add', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1972);
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1973, '合同修改', 1970, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:contract:edit', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1973);
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1974, '合同删除', 1970, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:contract:remove', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1974);
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1975, '合同导出', 1970, 5, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:contract:export', '#', 103, 1, NOW(), NULL, NULL, ''
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1975);

-- 若 1850 不存在则回挂 1700（避免同表 UPDATE+子查询报 1093）
UPDATE sys_menu m
LEFT JOIN (SELECT menu_id FROM sys_menu WHERE menu_id = 1850) t ON 1 = 1
SET m.parent_id = 1700
WHERE m.menu_id IN (1960, 1970)
  AND t.menu_id IS NULL;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id FROM sys_menu WHERE perms IN (
  'rpm:invoice:list','rpm:invoice:query','rpm:invoice:add','rpm:invoice:edit','rpm:invoice:remove','rpm:invoice:toExecution','rpm:invoice:export',
  'rpm:contract:list','rpm:contract:query','rpm:contract:add','rpm:contract:edit','rpm:contract:remove','rpm:contract:export'
);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_role_menu WHERE role_id = 2001 AND menu_id IN (1960,1961,1962,1963,1964,1965,1966,1970,1971,1972,1973,1974,1975);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_role_menu WHERE role_id = 2002 AND menu_id IN (1960,1961,1962,1963,1964,1965,1966,1970,1971,1972,1973,1974,1975);
