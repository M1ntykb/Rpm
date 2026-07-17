-- ============================================================================================
-- 审批管理菜单补丁（顶级目录 path=rpmApproval，勿与里程碑详情菜单 ID 冲突）
-- 执行库：ry_vue_5.x
-- 推荐：新环境执行后，再执行 rpm_menu_restructure_and_approval_fix.sql 以调整顺序与二级目录
-- ============================================================================================

-- 顶级目录：审批管理（menu_id 1900，避免与里程碑详情 1875 等冲突）
INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1900, '审批管理', 0, 2, 'rpmApproval', NULL, '', 1, 0, 'M', '0', '0', '', 'finished', 103, 1, SYSDATE(), NULL, NULL, '科研项目申报审批目录'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 0 AND path = 'rpmApproval');

-- 页面菜单：审批管理
INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1901, '审批办理', (SELECT menu_id FROM sys_menu WHERE parent_id = 0 AND path = 'rpmApproval' ORDER BY menu_id LIMIT 1), 1, 'manage', 'rpm/approval/manage/index', '', 1, 0, 'C', '0', '0', 'rpm:approval:list', 'approval', 103, 1, SYSDATE(), NULL, NULL, '预申报与正式申报审批'
FROM DUAL
WHERE EXISTS (SELECT 1 FROM sys_menu WHERE parent_id = 0 AND path = 'rpmApproval')
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE component = 'rpm/approval/manage/index');

-- 按钮权限：查询
INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1902, '审批管理查询', (SELECT menu_id FROM sys_menu WHERE component = 'rpm/approval/manage/index' LIMIT 1), 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:approval:query', '#', 103, 1, SYSDATE(), NULL, NULL, ''
FROM DUAL
WHERE EXISTS (SELECT 1 FROM sys_menu WHERE component = 'rpm/approval/manage/index')
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'rpm:approval:query');

-- 按钮权限：审批
INSERT INTO sys_menu
(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 1903, '审批操作', (SELECT menu_id FROM sys_menu WHERE component = 'rpm/approval/manage/index' LIMIT 1), 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:approval:approve', '#', 103, 1, SYSDATE(), NULL, NULL, ''
FROM DUAL
WHERE EXISTS (SELECT 1 FROM sys_menu WHERE component = 'rpm/approval/manage/index')
  AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE perms = 'rpm:approval:approve');
