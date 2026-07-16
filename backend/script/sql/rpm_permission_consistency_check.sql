-- ============================================================================================
-- RPM 角色权限一致性核验（只读查询）
-- 执行库：ry_vue_5.x
-- 作用：核验 rpm_specialist / rpm_manager / rpm_admin 的关键权限是否符合矩阵
-- ============================================================================================

-- 1) 三角色 workflow 权限分布
SELECT r.role_key, m.perms, COUNT(*) AS cnt
FROM sys_role r
JOIN sys_role_menu rm ON rm.role_id = r.role_id
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE r.role_key IN ('rpm_specialist', 'rpm_manager', 'rpm_admin')
  AND m.perms IN (
    'workflow:task:list', 'workflow:task:approve', 'workflow:task:monitor', 'workflow:task:start',
    'rpm:approval:list','rpm:approval:query','rpm:approval:approve',
    'rpm:milestone:list','rpm:milestone:query','rpm:milestone:add','rpm:milestone:edit','rpm:milestone:remove',
    'rpm:budgetExec:list','rpm:budgetExec:query','rpm:budgetExec:add','rpm:budgetExec:edit','rpm:budgetExec:remove',
    'rpm:achievement:list','rpm:achievement:query','rpm:achievement:add','rpm:achievement:edit','rpm:achievement:remove',
    'rpm:achievement:export',
    'rpm:budget:list','rpm:budget:query','rpm:budget:add','rpm:budget:edit','rpm:budget:remove',
    'rpm:budget:export',
    'rpm:budgetItem:list','rpm:budgetItem:query','rpm:budgetItem:add','rpm:budgetItem:edit','rpm:budgetItem:remove',
    'rpm:changeReq:list','rpm:changeReq:add','rpm:statusReq:approve','rpm:periodRecord:list','rpm:projectFile:list'
  )
GROUP BY r.role_key, m.perms
ORDER BY r.role_key, m.perms;

-- 2) should-have 检查：矩阵关键权限存在性
SELECT e.role_key, e.perms, IF(COUNT(m.menu_id) > 0, 'OK', 'MISSING') AS check_result
FROM (
    SELECT 'rpm_specialist' AS role_key, 'workflow:task:list' AS perms
    UNION ALL SELECT 'rpm_manager', 'workflow:task:list'
    UNION ALL SELECT 'rpm_manager', 'workflow:task:approve'
    UNION ALL SELECT 'rpm_admin', 'workflow:task:list'
    UNION ALL SELECT 'rpm_admin', 'workflow:task:approve'
    UNION ALL SELECT 'rpm_admin', 'workflow:task:monitor'
    UNION ALL SELECT 'rpm_admin', 'workflow:task:start'
    UNION ALL SELECT 'rpm_manager', 'rpm:approval:list'
    UNION ALL SELECT 'rpm_manager', 'rpm:approval:approve'
    UNION ALL SELECT 'rpm_admin', 'rpm:approval:list'
    UNION ALL SELECT 'rpm_admin', 'rpm:approval:approve'
) e
LEFT JOIN sys_role r ON r.role_key = e.role_key
LEFT JOIN sys_role_menu rm ON rm.role_id = r.role_id
LEFT JOIN sys_menu m ON m.menu_id = rm.menu_id AND m.perms = e.perms
GROUP BY e.role_key, e.perms
ORDER BY e.role_key, e.perms;

-- 3) should-not-have 检查：越权点（结果非空即需处理）
-- 注意：「我发起的」入口菜单（常见 menu_id=11629，perms=workflow:task:start）为阶段一设计内权限，已排除，避免误报
SELECT r.role_key, m.perms, rm.menu_id
FROM sys_role r
JOIN sys_role_menu rm ON rm.role_id = r.role_id
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE (r.role_key = 'rpm_specialist' AND m.perms IN ('workflow:task:approve', 'workflow:task:monitor'))
   OR (r.role_key = 'rpm_specialist' AND m.perms = 'workflow:task:start' AND rm.menu_id NOT IN (11629))
   OR (r.role_key = 'rpm_manager' AND m.perms = 'workflow:task:monitor')
   OR (r.role_key = 'rpm_manager' AND m.perms = 'workflow:task:start' AND rm.menu_id NOT IN (11629))
ORDER BY r.role_key, m.perms;

-- 4) should-have 检查：在研模块关键权限（专员必须具备）
SELECT e.role_key, e.perms, IF(COUNT(m.menu_id) > 0, 'OK', 'MISSING') AS check_result
FROM (
    SELECT 'rpm_specialist' AS role_key, 'rpm:milestone:list' AS perms
    UNION ALL SELECT 'rpm_specialist', 'rpm:milestone:add'
    UNION ALL SELECT 'rpm_specialist', 'rpm:budgetExec:list'
    UNION ALL SELECT 'rpm_specialist', 'rpm:budgetExec:add'
    UNION ALL SELECT 'rpm_specialist', 'rpm:achievement:list'
    UNION ALL SELECT 'rpm_specialist', 'rpm:achievement:add'
    UNION ALL SELECT 'rpm_specialist', 'rpm:achievement:export'
    UNION ALL SELECT 'rpm_specialist', 'rpm:budget:list'
    UNION ALL SELECT 'rpm_specialist', 'rpm:budget:add'
    UNION ALL SELECT 'rpm_specialist', 'rpm:budget:export'
    UNION ALL SELECT 'rpm_specialist', 'rpm:budgetItem:list'
    UNION ALL SELECT 'rpm_specialist', 'rpm:budgetItem:add'
) e
LEFT JOIN sys_role r ON r.role_key = e.role_key
LEFT JOIN sys_role_menu rm ON rm.role_id = r.role_id
LEFT JOIN sys_menu m ON m.menu_id = rm.menu_id AND m.perms = e.perms
GROUP BY e.role_key, e.perms
ORDER BY e.role_key, e.perms;

-- 5) should-have：变更/状态/填报/材料（矩阵常用项，菜单缺失时 MISSING）
SELECT e.role_key, e.perms, IF(COUNT(m.menu_id) > 0, 'OK', 'MISSING') AS check_result
FROM (
    SELECT 'rpm_specialist' AS role_key, 'rpm:changeReq:list' AS perms
    UNION ALL SELECT 'rpm_specialist', 'rpm:changeReq:add'
    UNION ALL SELECT 'rpm_admin', 'rpm:statusReq:approve'
    UNION ALL SELECT 'rpm_specialist', 'rpm:periodRecord:list'
    UNION ALL SELECT 'rpm_specialist', 'rpm:projectFile:list'
) e
LEFT JOIN sys_role r ON r.role_key = e.role_key
LEFT JOIN sys_role_menu rm ON rm.role_id = r.role_id
LEFT JOIN sys_menu m ON m.menu_id = rm.menu_id AND m.perms = e.perms
GROUP BY e.role_key, e.perms
ORDER BY e.role_key, e.perms;
