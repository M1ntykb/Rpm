-- 主库：升类申报 / 开放合作 字典 + 菜单（幂等）
-- 目标库：ry_vue_5.x

INSERT INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT
  (SELECT IFNULL(MAX(t.dict_id), 0) + 1 FROM sys_dict_type t),
  '000000', '计划用途', 'rpm_plan_purpose', 103, 1, SYSDATE(), NULL, NULL, '科研-申报计划用途'
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type d WHERE d.dict_type = 'rpm_plan_purpose');

INSERT INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT
  (SELECT IFNULL(MAX(t.dict_id), 0) + 1 FROM sys_dict_type t),
  '000000', '项目赛道', 'rpm_project_kind', 103, 1, SYSDATE(), NULL, NULL, '科研-项目赛道'
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type d WHERE d.dict_type = 'rpm_project_kind');

INSERT INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT
  (SELECT IFNULL(MAX(t.dict_id), 0) + 1 FROM sys_dict_type t),
  '000000', '升类申报状态', 'rpm_upgrade_status', 103, 1, SYSDATE(), NULL, NULL, '科研-升类申报状态'
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type d WHERE d.dict_type = 'rpm_upgrade_status');

INSERT INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT
  (SELECT IFNULL(MAX(t.dict_id), 0) + 1 FROM sys_dict_type t),
  '000000', '合作方式', 'rpm_coop_mode', 103, 1, SYSDATE(), NULL, NULL, '科研-合作研发方式'
FROM dual
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type d WHERE d.dict_type = 'rpm_coop_mode');

SET @base_code := (SELECT IFNULL(MAX(d.dict_code), 0) FROM sys_dict_data d);

INSERT INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT @base_code + x.ord, '000000', x.dict_sort, x.dict_label, x.dict_value, x.dict_type, '', x.list_class, x.is_default, 103, 1, SYSDATE(), NULL, NULL, x.remark
FROM (
  SELECT 1 AS ord, 1 AS dict_sort, '新报窗口' AS dict_label, 'NEW_APPLY' AS dict_value, 'rpm_plan_purpose' AS dict_type, 'primary' AS list_class, 'Y' AS is_default, 'C类新报' AS remark
  UNION ALL SELECT 2, 2, '升级窗口', 'UPGRADE', 'rpm_plan_purpose', 'success', 'N', 'A/B类升级'
  UNION ALL SELECT 3, 3, '开放性课题', 'OPEN_TOPIC', 'rpm_plan_purpose', 'warning', 'N', ''
  UNION ALL SELECT 4, 4, '合作研发', 'COOP_RD', 'rpm_plan_purpose', 'info', 'N', ''
  UNION ALL SELECT 5, 1, '标准项目', 'STANDARD', 'rpm_project_kind', 'primary', 'Y', 'A/B/C'
  UNION ALL SELECT 6, 2, '开放性课题', 'OPEN_TOPIC', 'rpm_project_kind', 'warning', 'N', ''
  UNION ALL SELECT 7, 3, '合作研发', 'COOP_RD', 'rpm_project_kind', 'success', 'N', ''
  UNION ALL SELECT 8, 1, '草稿', 'DRAFT', 'rpm_upgrade_status', 'info', 'Y', ''
  UNION ALL SELECT 9, 2, '审批中', 'APPROVING', 'rpm_upgrade_status', 'warning', 'N', ''
  UNION ALL SELECT 10, 3, '已通过', 'APPROVED', 'rpm_upgrade_status', 'success', 'N', ''
  UNION ALL SELECT 11, 4, '已驳回', 'REJECTED', 'rpm_upgrade_status', 'danger', 'N', ''
  UNION ALL SELECT 12, 1, '联合研发', 'JOINT', 'rpm_coop_mode', 'primary', 'Y', ''
  UNION ALL SELECT 13, 2, '委托研发', 'ENTRUST', 'rpm_coop_mode', 'success', 'N', ''
  UNION ALL SELECT 14, 3, '共建平台', 'COBUILD', 'rpm_coop_mode', 'warning', 'N', ''
) x
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_data d WHERE d.dict_type = x.dict_type AND d.dict_value = x.dict_value
);

-- 升类申报（申报立项 2100 下；图标 trending-up，Lucide 上升趋势）
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2210, '升类申报', 2100, 4, 'upgrade', 'rpm/project/upgrade/index', '', 1, 0, 'C', '0', '0', 'rpm:upgrade:list', 'trending-up', 103, 1, NOW(), NULL, NULL, 'C→B / B→A 升类申报')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), path = VALUES(path), component = VALUES(component), perms = VALUES(perms), icon = VALUES(icon), status = '0';

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
 (2211, '升类申报查询', 2210, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:upgrade:query', '#', 103, 1, NOW(), NULL, NULL, '按钮'),
 (2212, '升类申报新增', 2210, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:upgrade:add', '#', 103, 1, NOW(), NULL, NULL, '按钮'),
 (2213, '升类申报修改', 2210, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:upgrade:edit', '#', 103, 1, NOW(), NULL, NULL, '按钮'),
 (2214, '升类申报提交', 2210, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:upgrade:submit', '#', 103, 1, NOW(), NULL, NULL, '按钮'),
 (2215, '升类申报删除', 2210, 5, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:upgrade:remove', '#', 103, 1, NOW(), NULL, NULL, '按钮')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), perms = VALUES(perms), status = '0';

-- 其他科研项目目录（原「开放与合作」，插在申报立项与项目执行之间）
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2200, '其他科研项目', 1700, 2, 'special', '', '', 1, 0, 'M', '0', '0', '', 'category', 103, 1, NOW(), NULL, NULL, '开放性课题与合作研发')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), path = VALUES(path), component = VALUES(component), order_num = VALUES(order_num), menu_type = VALUES(menu_type), icon = VALUES(icon), status = '0';

UPDATE sys_menu SET order_num = 3, update_time = NOW() WHERE menu_id = 2101;
UPDATE sys_menu SET order_num = 4, update_time = NOW() WHERE menu_id = 1850;
UPDATE sys_menu SET order_num = 5, update_time = NOW() WHERE menu_id = 1930;
UPDATE sys_menu SET order_num = 6, update_time = NOW() WHERE menu_id = 1860;
UPDATE sys_menu SET order_num = 7, update_time = NOW() WHERE menu_id = 2102;

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
 (2220, '开放性课题申报', 2200, 1, 'openApply', 'rpm/special/open/apply/index', '', 1, 0, 'C', '0', '0', 'rpm:openTopic:list', 'international', 103, 1, NOW(), NULL, NULL, '开放性课题申报'),
 (2230, '合作研发申报', 2200, 2, 'coopApply', 'rpm/special/coop/apply/index', '', 1, 0, 'C', '0', '0', 'rpm:coopRd:list', 'company', 103, 1, NOW(), NULL, NULL, '合作研发申报'),
 (2240, '开放性课题管理', 2200, 3, 'openManage', 'rpm/special/open/manage/index', '', 1, 0, 'C', '0', '0', 'rpm:openTopic:query', 'list', 103, 1, NOW(), NULL, NULL, '开放性课题管理'),
 (2250, '合作研发管理', 2200, 4, 'coopManage', 'rpm/special/coop/manage/index', '', 1, 0, 'C', '0', '0', 'rpm:coopRd:query', 'clipboard', 103, 1, NOW(), NULL, NULL, '合作研发管理')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), path = VALUES(path), component = VALUES(component), perms = VALUES(perms), icon = VALUES(icon), status = '0';

INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
 (2221, '开放课题查询', 2220, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:openTopic:query', '#', 103, 1, NOW(), NULL, NULL, '按钮'),
 (2222, '开放课题新增', 2220, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:openTopic:add', '#', 103, 1, NOW(), NULL, NULL, '按钮'),
 (2231, '合作研发查询', 2230, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:coopRd:query', '#', 103, 1, NOW(), NULL, NULL, '按钮'),
 (2232, '合作研发新增', 2230, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:coopRd:add', '#', 103, 1, NOW(), NULL, NULL, '按钮')
ON DUPLICATE KEY UPDATE perms = VALUES(perms), status = '0';

INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2001, 2210), (2001, 2211), (2001, 2212), (2001, 2213), (2001, 2214), (2001, 2215),
  (2002, 2210), (2002, 2211), (2002, 2212), (2002, 2213), (2002, 2214), (2002, 2215),
  (2003, 2210), (2003, 2211), (2003, 2212), (2003, 2213), (2003, 2214), (2003, 2215),
  (2001, 2200), (2002, 2200), (2003, 2200),
  (2001, 2220), (2001, 2221), (2001, 2222),
  (2002, 2220), (2002, 2221), (2002, 2222),
  (2003, 2220), (2003, 2221), (2003, 2222),
  (2001, 2230), (2001, 2231), (2001, 2232),
  (2002, 2230), (2002, 2231), (2002, 2232),
  (2003, 2230), (2003, 2231), (2003, 2232),
  (2001, 2240), (2002, 2240), (2003, 2240),
  (2001, 2250), (2002, 2250), (2003, 2250);
