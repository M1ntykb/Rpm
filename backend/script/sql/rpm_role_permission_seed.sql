-- ============================================================================================
-- 科研模块角色与权限初始化（建议在 ry_vue_5.x 执行）
-- 目标角色：
-- 1) 科研专员    rpm_specialist
-- 2) 部门负责人  rpm_manager
-- 3) 科研管理员  rpm_admin
-- ============================================================================================

-- 角色（固定ID，避免和现有 1~4 冲突）
INSERT IGNORE INTO sys_role
(role_id, tenant_id, role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(2001, '000000', '科研专员',   'rpm_specialist', 101, '5', 1, 1, '0', '0', 103, 1, sysdate(), NULL, NULL, '科研项目填报与提交'),
(2002, '000000', '部门负责人', 'rpm_manager',    102, '2', 1, 1, '0', '0', 103, 1, sysdate(), NULL, NULL, '可办理审批任务'),
(2003, '000000', '科研管理员', 'rpm_admin',      103, '1', 1, 1, '0', '0', 103, 1, sysdate(), NULL, NULL, '计划规则维护与流程监控');

-- ========================================
-- 科研专员权限
-- ========================================
-- 项目申报（浏览、查询、新增、编辑、删除、预申报、正式申报）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, m.menu_id
FROM sys_menu m
WHERE m.perms IN (
  'rpm:project:list', 'rpm:project:query', 'rpm:project:add', 'rpm:project:edit', 'rpm:project:remove',
  'rpm:project:export',
  'rpm:project:submitPre', 'rpm:project:submitFormal', 'rpm:project:submitClosure',
  'rpm:milestone:list', 'rpm:milestone:query', 'rpm:milestone:add', 'rpm:milestone:edit', 'rpm:milestone:remove',
  'rpm:budgetExec:list', 'rpm:budgetExec:query', 'rpm:budgetExec:add', 'rpm:budgetExec:edit', 'rpm:budgetExec:remove',
  'rpm:achievement:list', 'rpm:achievement:query', 'rpm:achievement:add', 'rpm:achievement:edit', 'rpm:achievement:remove',
  'rpm:achievement:export',
  'rpm:budget:list', 'rpm:budget:query', 'rpm:budget:add', 'rpm:budget:edit', 'rpm:budget:remove',
  'rpm:budget:export',
  'rpm:budgetItem:list', 'rpm:budgetItem:query', 'rpm:budgetItem:add', 'rpm:budgetItem:edit', 'rpm:budgetItem:remove',
  'rpm:statusReq:list', 'rpm:statusReq:query', 'rpm:statusReq:add'
);

-- 工作流我的任务基础浏览（兼容老菜单无 perms 的情况）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, m.menu_id
FROM sys_menu m
WHERE m.perms = 'workflow:task:list'
   OR m.menu_id IN (11618, 11619, 11632, 11633);

-- 「我发起的」：补丁后 perms=workflow:task:start，需显式绑菜单 11629，否则专员侧栏缺入口（阶段一 B1）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2001, 11629);

-- ========================================
-- 部门负责人权限（在科研专员基础上增加审批）
-- ========================================
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, rm.menu_id FROM sys_role_menu rm WHERE rm.role_id = 2001;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, m.menu_id
FROM sys_menu m
WHERE m.perms = 'workflow:task:approve';

-- ========================================
-- 科研管理员权限（在负责人基础上增加计划/规则与监控）
-- ========================================
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, rm.menu_id FROM sys_role_menu rm WHERE rm.role_id = 2002;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, m.menu_id
FROM sys_menu m
WHERE m.perms IN (
  'rpm:plan:list','rpm:plan:query','rpm:plan:add','rpm:plan:edit','rpm:plan:remove',
  'rpm:rule:list','rpm:rule:query','rpm:rule:add','rpm:rule:edit','rpm:rule:remove',
  'rpm:statusReq:approve',
  'workflow:task:monitor','workflow:task:start'
);

-- 监控菜单兜底（若菜单 perms 尚未补齐）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, m.menu_id
FROM sys_menu m
WHERE m.menu_id IN (11630, 11631);

