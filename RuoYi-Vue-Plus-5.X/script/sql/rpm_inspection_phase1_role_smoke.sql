-- =============================================================================
-- 阶段一角色冒烟：主库只读巡检（对应 docs 中 B1~B4）
-- 库：主库（如 ry_vue_5.x）。期望角色 role_key 为 rpm_specialist / rpm_manager / rpm_admin
-- 依赖标准工作流菜单 ID：11618~11633、11820（与 ry_workflow.sql + rpm_workflow_task_permission_patch 一致）
-- 执行：mysql --database=ry_vue_5.x < script/sql/rpm_inspection_phase1_role_smoke.sql
-- =============================================================================

SELECT 'roles_exist' AS chk,
       CASE
           WHEN (SELECT COUNT(*) FROM sys_role
                 WHERE role_key IN ('rpm_specialist', 'rpm_manager', 'rpm_admin')
                   AND IFNULL(del_flag, '0') = '0') = 3 THEN 'PASS'
           ELSE 'FAIL' END AS result;

-- B1：专员具备「我的任务」目录 + 待办/已办/抄送/我发起的（5 子项含目录共 5 个 ID：11618+4 子页）
SELECT 'B1_specialist_my_task_menus' AS chk,
       CASE
           WHEN (SELECT COUNT(DISTINCT rm.menu_id)
                 FROM sys_role r
                          INNER JOIN sys_role_menu rm ON rm.role_id = r.role_id
                 WHERE r.role_key = 'rpm_specialist'
                   AND IFNULL(r.del_flag, '0') = '0'
                   AND rm.menu_id IN (11618, 11619, 11629, 11632, 11633)) >= 5 THEN 'PASS'
           ELSE 'FAIL' END AS result;

-- B2：专员菜单树中不出现 workflow:task:approve 权限点（含 F 按钮 11820）
SELECT 'B2_specialist_no_task_approve_perm' AS chk,
       CASE
           WHEN (SELECT COUNT(*)
                 FROM sys_role r
                          INNER JOIN sys_role_menu rm ON rm.role_id = r.role_id
                          INNER JOIN sys_menu m ON m.menu_id = rm.menu_id
                 WHERE r.role_key = 'rpm_specialist'
                   AND IFNULL(r.del_flag, '0') = '0'
                   AND IFNULL(m.perms, '') = 'workflow:task:approve') = 0 THEN 'PASS'
           ELSE 'FAIL' END AS result;

-- B3：负责人具备 workflow:task:approve（可办理待办）
SELECT 'B3_manager_has_task_approve' AS chk,
       CASE
           WHEN (SELECT COUNT(*)
                 FROM sys_role r
                          INNER JOIN sys_role_menu rm ON rm.role_id = r.role_id
                          INNER JOIN sys_menu m ON m.menu_id = rm.menu_id
                 WHERE r.role_key = 'rpm_manager'
                   AND IFNULL(r.del_flag, '0') = '0'
                   AND m.perms = 'workflow:task:approve') >= 1 THEN 'PASS'
           ELSE 'FAIL' END AS result;

-- B4：管理员具备审批办理 + 科研审批管理（兜底页）
SELECT 'B4_admin_approve_and_rpm_approval' AS chk,
       CASE
           WHEN (SELECT COUNT(*)
                 FROM sys_role r
                          INNER JOIN sys_role_menu rm ON rm.role_id = r.role_id
                          INNER JOIN sys_menu m ON m.menu_id = rm.menu_id
                 WHERE r.role_key = 'rpm_admin'
                   AND IFNULL(r.del_flag, '0') = '0'
                   AND m.perms = 'workflow:task:approve') >= 1
               AND (SELECT COUNT(*)
                    FROM sys_role r
                             INNER JOIN sys_role_menu rm ON rm.role_id = r.role_id
                             INNER JOIN sys_menu m ON m.menu_id = rm.menu_id
                    WHERE r.role_key = 'rpm_admin'
                      AND IFNULL(r.del_flag, '0') = '0'
                      AND m.perms IN ('rpm:approval:list', 'rpm:approval:query', 'rpm:approval:approve')) >= 1
               THEN 'PASS'
           ELSE 'FAIL' END AS result;
