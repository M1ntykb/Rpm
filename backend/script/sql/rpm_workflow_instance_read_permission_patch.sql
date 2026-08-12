-- ============================================================================================
-- BE-02 参与者只读通道配套授权（幂等，2026-08-12 业务确认）
-- 背景：流程实例只读接口（getInfo / flowHisTaskList / instanceVariable）的 Controller 注解
--   为 workflow:instance:query / workflow:instance:variable，普通审批参与角色默认没有该权限，
--   会被注解层拦截（403），无法查看自己参与流程的审批记录与流程进度。
-- 方案：给 rpm 三类业务角色补绑「流程实例查询 + 流程实例变量」功能权限（菜单 11823 / 11826）。
-- 安全性：注解层仅为第一道闸；服务层 assertInstanceReadAccess 仍限制为
--   「发起人 / 任务参与者（待办·转办·委托·抄送·历史办理·协作）/ 管理通道」，
--   写操作（updateVariable 等）仍由 assertInstanceAccess 拦截非发起人，语义不降级。
-- 执行库：ry_vue_5.x（MySQL；其他库型请按相同 menu_id/perms 自行适配）
-- 前置依赖：需先执行 security_audit_workflow_permission_patch_20260805.sql（创建菜单 11823-11827）
-- 已于 2026-08-12 在 ry_vue_5.x 实际执行并验证（含 11827 绑定 rpm_admin）
-- ============================================================================================

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
JOIN sys_menu m ON m.menu_id IN (11823, 11826)
WHERE r.role_key IN ('rpm_specialist', 'rpm_manager', 'rpm_admin')
  AND r.del_flag = '0';

-- 科研管理员恢复「流程实例全局管理」：11621 菜单已绑 rpm_admin，若缺 manage 权限，
-- 管理员在流程实例页只能看到本人发起的流程（BE-02 整改前的既有全局管理能力回退）。
-- 该权限允许跨发起人管理全部流程实例，仅授予受信管理员角色。
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
JOIN sys_menu m ON m.menu_id = 11827
WHERE r.role_key = 'rpm_admin'
  AND r.del_flag = '0';
