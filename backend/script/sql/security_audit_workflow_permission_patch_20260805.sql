-- 2026-08-05 安全审计 BE-02：工作流实例功能权限与全局管理权限（MySQL）
-- 幂等执行；请在应用升级前备份 sys_menu / sys_role_menu。

UPDATE sys_menu
SET perms = 'workflow:instance:list', update_time = sysdate()
WHERE menu_id = 11621;

INSERT IGNORE INTO sys_menu VALUES
(11823, '流程实例查询', 11621, 1, '#', '', '', 1, 0, 'F', '0', '0', 'workflow:instance:query', '#', 103, 1, sysdate(), NULL, NULL, '查询流程实例详情、历史与变量'),
(11824, '流程实例删除', 11621, 2, '#', '', '', 1, 0, 'F', '0', '0', 'workflow:instance:remove', '#', 103, 1, sysdate(), NULL, NULL, '删除运行中或历史流程实例'),
(11825, '流程实例操作', 11621, 3, '#', '', '', 1, 0, 'F', '0', '0', 'workflow:instance:edit', '#', 103, 1, sysdate(), NULL, NULL, '撤销、作废、终止、激活或挂起流程实例'),
(11826, '流程实例变量', 11621, 4, '#', '', '', 1, 0, 'F', '0', '0', 'workflow:instance:variable', '#', 103, 1, sysdate(), NULL, NULL, '查看或修改流程实例变量'),
(11827, '流程实例全局管理', 11621, 5, '#', '', '', 1, 0, 'F', '0', '0', 'workflow:instance:manage', '#', 103, 1, sysdate(), NULL, NULL, '允许跨发起人管理全部流程实例；仅授予受信管理员');
