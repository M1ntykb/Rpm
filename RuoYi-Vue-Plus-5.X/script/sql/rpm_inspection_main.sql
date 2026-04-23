-- =============================================================================
-- RPM + 工作流 主库一键巡检（只读 SELECT，可定期跑）
-- 库：主库（如 ry_vue_5.x），含 sys_*、flow_*、warm-flow 表
-- =============================================================================

-- 1) 科研流程定义是否发布
SELECT 'flow_definition_rpm' AS chk, flow_code, version, is_publish, activity_status
FROM flow_definition
WHERE flow_code IN ('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change')
  AND IFNULL(del_flag, '0') = '0'
ORDER BY flow_code, version;

-- 2) 科研节点 form_path（中间节点应已配置或依赖前端回退）
SELECT 'flow_node_form_path' AS chk, d.flow_code, n.node_code, n.node_type, n.node_name, n.form_path
FROM flow_node n
         INNER JOIN flow_definition d ON n.definition_id = d.id
WHERE d.flow_code IN ('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change')
  AND IFNULL(d.del_flag, '0') = '0'
  AND IFNULL(n.del_flag, '0') = '0'
ORDER BY d.flow_code, n.node_code;

-- 3) 工作流任务相关菜单 perms
SELECT 'sys_menu_workflow_task' AS chk, menu_id, menu_name, perms
FROM sys_menu
WHERE menu_id IN (11618, 11619, 11629, 11630, 11631, 11632, 11633, 11820, 11821, 11822)
ORDER BY menu_id;

-- 4) 科研角色是否绑定审批按钮（menu_id 11820）
SELECT 'role_menu_approve_11820' AS chk, r.role_id, r.role_key, r.role_name
FROM sys_role_menu rm
         INNER JOIN sys_role r ON r.role_id = rm.role_id
WHERE rm.menu_id = 11820
ORDER BY r.role_id;

-- 5) 常用 RPM 导出/状态变更权限是否存在（菜单层）
SELECT 'sys_menu_rpm_perms_sample' AS chk, menu_id, menu_name, perms
FROM sys_menu
WHERE perms IN ('rpm:project:export', 'rpm:statusReq:add', 'rpm:statusReq:approve', 'rpm:approval:approve')
ORDER BY perms, menu_id;

-- 6) 阶段一角色冒烟（B1~B4，PASS/FAIL 汇总）：见 script/sql/rpm_inspection_phase1_role_smoke.sql
