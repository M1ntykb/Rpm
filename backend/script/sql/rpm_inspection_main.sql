-- =============================================================================
-- RPM + 工作流 主库一键巡检（只读 SELECT，可定期跑）
-- 库：主库（如 ry_vue_5.x），含 sys_*、flow_*、warm-flow 表
-- =============================================================================

-- 1) 科研流程定义是否发布
SELECT 'flow_definition_rpm' AS chk, flow_code, version, is_publish, activity_status
FROM flow_definition
WHERE flow_code IN ('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change', 'rpm_project_acceptance')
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

-- 7) 机读门禁（PASS/FAIL）：用于脚本快速判定
-- 约束：
--   - 三条科研流程定义至少存在一条已发布版本
--   - USER 节点必须配置 form_path；若留空，仅允许 rpm_* 走前端回退并应在后续固化
--   - 关键 workflow 菜单 perms 必须存在
SELECT 'gate_flow_publish_count' AS chk,
       CASE
           WHEN (SELECT COUNT(*)
                 FROM flow_definition
                 WHERE flow_code IN ('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change', 'rpm_project_acceptance')
                   AND IFNULL(del_flag, '0') = '0'
                   AND is_publish = '1') >= 3 THEN 'PASS'
           ELSE 'FAIL'
           END AS result,
       'expect >=3 published flow definitions for rpm_*' AS detail;

SELECT 'gate_user_task_form_path' AS chk,
       CASE
           WHEN (SELECT COUNT(*)
                 FROM flow_node n
                          INNER JOIN flow_definition d ON n.definition_id = d.id
                 WHERE d.flow_code IN ('rpm_project_approval', 'rpm_project_status_request', 'rpm_project_change')
                   AND IFNULL(d.del_flag, '0') = '0'
                   AND IFNULL(n.del_flag, '0') = '0'
                   AND UPPER(IFNULL(n.node_type, '')) NOT IN ('START', 'END', '0', '2')
                   AND IFNULL(n.form_path, '') = '') = 0 THEN 'PASS'
           ELSE 'FAIL'
           END AS result,
       'expect all non-start/end nodes have form_path configured' AS detail;

SELECT 'gate_workflow_perms_exist' AS chk,
       CASE
           WHEN (SELECT COUNT(DISTINCT perms)
                 FROM sys_menu
                 WHERE perms IN ('workflow:task:list', 'workflow:task:approve', 'workflow:task:monitor', 'workflow:task:start')) = 4
               THEN 'PASS'
           ELSE 'FAIL'
           END AS result,
       'expect workflow:task:list/approve/monitor/start all present in sys_menu' AS detail;
