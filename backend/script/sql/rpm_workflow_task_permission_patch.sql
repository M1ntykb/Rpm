-- ============================================================================================
-- 工作流任务权限补丁：将审批能力限定为具备明确权限的角色
-- 说明：
-- 1) FlwTaskController 已增加后端权限注解；
-- 2) 需执行本脚本补齐菜单/按钮权限编码，并在角色管理中分配给高权限角色；
-- ============================================================================================

-- 菜单权限编码补齐（原流程菜单多数 perms 为空）
UPDATE sys_menu SET perms = 'workflow:task:list' WHERE menu_id IN (11619, 11632, 11633);
UPDATE sys_menu SET perms = 'workflow:task:monitor' WHERE menu_id = 11631;
UPDATE sys_menu SET perms = 'workflow:instance:list' WHERE menu_id = 11621;
UPDATE sys_menu SET perms = 'workflow:task:start' WHERE menu_id IN (11629);

-- 为“我的任务(11618)”和“流程监控(11630)”增加功能按钮权限（幂等）
INSERT IGNORE INTO sys_menu VALUES (11820, '任务审批办理', 11618, 20, '#', '', '', 1, 0, 'F', '0', '0', 'workflow:task:approve', '#', 103, 1, sysdate(), NULL, NULL, '审批/驳回/终止等办理权限');
INSERT IGNORE INTO sys_menu VALUES (11821, '任务发起',     11618, 21, '#', '', '', 1, 0, 'F', '0', '0', 'workflow:task:start',   '#', 103, 1, sysdate(), NULL, NULL, '发起流程权限');
INSERT IGNORE INTO sys_menu VALUES (11822, '流程监控操作', 11630, 22, '#', '', '', 1, 0, 'F', '0', '0', 'workflow:task:monitor', '#', 103, 1, sysdate(), NULL, NULL, '转派/催办/全局监控权限');

-- 提示：执行后请在“角色管理”中将 workflow:task:approve / monitor 仅授予高权限角色
