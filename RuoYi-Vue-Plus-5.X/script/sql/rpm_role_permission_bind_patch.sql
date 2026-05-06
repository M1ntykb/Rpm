-- ============================================================================================
-- 将 rpm 权限菜单绑定到三类科研角色
-- 角色：
-- 2001 rpm_specialist
-- 2002 rpm_manager
-- 2003 rpm_admin
-- ============================================================================================
-- 现场执行顺序（必读，避免“只跑 bind 导致 workflow 按钮缺失”）：
--   1) 先保证 workflow 任务菜单/perms 已存在（如 script/sql/rpm_workflow_task_permission_patch.sql 或全量初始化）
--   2) 若依赖种子菜单，先执行 rpm_role_permission_seed.sql（或与初始化脚本顺序一致）
--   3) 再执行本脚本；负责人/管理员的 workflow:task:approve 等在文末有显式 INSERT 兜底
-- ============================================================================================

-- 科研专员：项目申报相关
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id
FROM sys_menu
WHERE perms IN (
  'rpm:project:list','rpm:project:query','rpm:project:add','rpm:project:edit',
  'rpm:project:export',
  'rpm:project:submitPre','rpm:project:submitFormal','rpm:project:submitClosure',
  'rpm:milestone:list','rpm:milestone:query','rpm:milestone:add','rpm:milestone:edit','rpm:milestone:remove',
  'rpm:budgetExec:list','rpm:budgetExec:query','rpm:budgetExec:add','rpm:budgetExec:edit','rpm:budgetExec:remove',
  'rpm:achievement:list','rpm:achievement:query','rpm:achievement:add','rpm:achievement:edit','rpm:achievement:remove',
  'rpm:achievement:export',
  'rpm:budgetManage:list','rpm:budgetManage:query',
  'rpm:achievementCollection:list','rpm:achievementCollection:query','rpm:achievementCollection:export',
  'rpm:budget:list','rpm:budget:query','rpm:budget:add','rpm:budget:edit','rpm:budget:remove',
  'rpm:budget:export',
  'rpm:budgetItem:list','rpm:budgetItem:query','rpm:budgetItem:add','rpm:budgetItem:edit','rpm:budgetItem:remove',
  'rpm:statusReq:list','rpm:statusReq:query','rpm:statusReq:add',
  'rpm:changeReq:list','rpm:changeReq:query','rpm:changeReq:add',
  'rpm:projectFile:list','rpm:projectFile:query','rpm:projectFile:add','rpm:projectFile:edit','rpm:projectFile:remove',
  'rpm:periodRecord:list','rpm:periodRecord:query','rpm:periodRecord:add','rpm:periodRecord:edit','rpm:periodRecord:remove',
  'workflow:task:list'
);

-- 「我发起的」菜单 11629（阶段一 B1；perms 为 workflow:task:start，不走上一段 perms 列表）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES (2001, 11629);

-- 部门负责人：继承专员 + 审批办理（workflow:task:approve 已在种子脚本中）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id
FROM sys_role_menu
WHERE role_id = 2001;

-- 科研管理员：继承负责人 + 计划规则维护 + workflow 高权限兜底
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id
FROM sys_role_menu
WHERE role_id = 2002;

-- 负责人审批权限显式绑定（避免仅执行 bind_patch 时缺失）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id
FROM sys_menu
WHERE perms IN ('workflow:task:approve');

-- 管理员 workflow 高权限显式绑定（避免历史继承链路不完整）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id
FROM sys_menu
WHERE perms IN ('workflow:task:approve','workflow:task:monitor','workflow:task:start');

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id
FROM sys_menu
WHERE perms IN (
  'rpm:plan:list','rpm:plan:query','rpm:plan:add','rpm:plan:edit','rpm:plan:remove',
  'rpm:rule:list','rpm:rule:query','rpm:rule:add','rpm:rule:edit','rpm:rule:remove',
  'rpm:statusReq:approve',
  'workflow:task:monitor','workflow:task:start'
);

-- 审批管理（rpm:approval:*）：与 script/sql/rpm_approval_role_permission_bind_patch.sql 语义一致，合并进本脚本以减少「漏跑专项补丁」
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
JOIN sys_menu m ON m.perms IN ('rpm:approval:list', 'rpm:approval:query', 'rpm:approval:approve')
WHERE r.role_key IN ('rpm_manager', 'rpm_admin')
  AND r.del_flag = '0';

