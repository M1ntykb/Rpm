-- =============================================================================
-- 阶段一角色冒烟（B1）：三类科研角色可见「我发起的」菜单（menu_id=11629）
-- 背景：workflow 补丁将 11629 的 perms 置为 workflow:task:start，专员种子若未显式绑 11629，
--       左侧「我的任务 → 我发起的」可能对 rpm_specialist 不可见，导致 B1 不完整。
-- 库：主库（如 ry_vue_5.x），幂等 INSERT IGNORE
-- =============================================================================

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, 11629
FROM sys_role r
WHERE r.role_key IN ('rpm_specialist', 'rpm_manager', 'rpm_admin')
  AND IFNULL(r.del_flag, '0') = '0';
