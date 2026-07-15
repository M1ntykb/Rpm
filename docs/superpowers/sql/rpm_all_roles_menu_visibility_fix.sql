-- ============================================================================================
-- 三角色侧栏可见性修复 +「全员可查」基线
-- 根因：负责人/管理员有子菜单但缺父目录 1700/1780/1850/1860，侧栏只剩「我的任务」
-- 策略：
--   1) 全员：RPM 业务模块至少 list/query（可看）
--   2) 专员：填报/提交（无 approve；计划/规则/归档确认等管理写不授予）
--   3) 负责人：专员能力 + 审批
--   4) 管理员：负责人 + 计划/规则维护 + 归档管理 + 流程监控
-- 草稿仅本人可见：属数据范围，不在本脚本改菜单
-- ============================================================================================

SET NAMES utf8mb4;
USE `ry_vue_5.x`;

-- 终止申请菜单可见
UPDATE sys_menu SET visible = '0', update_time = sysdate() WHERE menu_id = 1940 AND visible <> '0';

-- ---------------------------------------------------------------------------
-- A. 父目录：三角色必绑（侧栏树根）
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key IN ('rpm_specialist', 'rpm_manager', 'rpm_admin')
  AND r.del_flag = '0'
  AND m.menu_id IN (1700, 1850, 1860, 1930, 11618);

-- 审批管理父目录：负责人/管理员
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, 1780
FROM sys_role r
WHERE r.role_key IN ('rpm_manager', 'rpm_admin') AND r.del_flag = '0';

-- ---------------------------------------------------------------------------
-- B. 全员可查基线：所有 rpm:*:list / rpm:*:query + 我的任务页 + OSS 上传
--    （不含 *:approve / 计划规则写 / 归档确认 等，那些按角色另授）
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
JOIN sys_menu m ON m.status = '0'
WHERE r.role_key IN ('rpm_specialist', 'rpm_manager', 'rpm_admin')
  AND r.del_flag = '0'
  AND (
    m.menu_id IN (11619, 11629, 11632, 11633, 11821, 1601)
    OR (
      m.perms IS NOT NULL
      AND m.perms <> ''
      AND (
        m.perms LIKE 'rpm:%:list'
        OR m.perms LIKE 'rpm:%:query'
      )
      -- 审批管理 list/query 仅负责人/管理员（专员不进审批台）
      AND NOT (
        r.role_key = 'rpm_specialist'
        AND m.perms IN ('rpm:approval:list', 'rpm:approval:query')
      )
    )
  );

-- ---------------------------------------------------------------------------
-- C. 专员写能力（填报/提交；无 approve）
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id
FROM sys_menu
WHERE status = '0'
  AND menu_id NOT IN (
    1705, 1710, 1711, 1712, 1715, 1716, 1717,
    1781, 1782, 1783,
    1823, 1873, 1882, 1883, 1884, 1885, 1886,
    1934, 1943, 1948
  )
  AND perms IN (
    'rpm:project:add','rpm:project:edit','rpm:project:export',
    'rpm:project:submitPre','rpm:project:submitFormal','rpm:project:submitClosure','rpm:project:submitTerminate',
    'rpm:milestone:add','rpm:milestone:edit','rpm:milestone:remove',
    'rpm:processRecord:edit',
    'rpm:periodRecord:add','rpm:periodRecord:edit','rpm:periodRecord:remove',
    'rpm:budget:add','rpm:budget:edit','rpm:budget:remove',
    'rpm:budgetItem:add','rpm:budgetItem:edit','rpm:budgetItem:remove',
    'rpm:budgetExec:add','rpm:budgetExec:edit','rpm:budgetExec:remove',
    'rpm:achievement:add','rpm:achievement:edit','rpm:achievement:remove',
    'rpm:projectFile:add','rpm:projectFile:edit','rpm:projectFile:remove',
    'rpm:acceptance:add',
    'rpm:changeReq:add',
    'rpm:statusReq:add',
    'rpm:terminate:add',
    'rpm:collectionSubmit:add',
    'workflow:task:list','workflow:task:start',
    'system:oss:upload'
  );

-- ---------------------------------------------------------------------------
-- D. 负责人 = 专员菜单 ∪ 审批
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id FROM sys_role_menu WHERE role_id = 2001;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2002, menu_id
FROM sys_menu
WHERE status = '0'
  AND (
    menu_id IN (1780, 1781, 1782, 1783, 11820)
    OR perms IN (
      'workflow:task:approve',
      'rpm:approval:list','rpm:approval:query','rpm:approval:approve',
      'rpm:changeReq:approve','rpm:statusReq:approve','rpm:acceptance:approve','rpm:terminate:approve'
    )
  );

-- 负责人去掉仅管理员能力（归档写、成果发布写、归集导出、计划/规则写、流程监控）
DELETE rm FROM sys_role_menu rm
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE rm.role_id = 2002
  AND (
    m.perms IN (
      'workflow:task:monitor',
      'rpm:plan:add','rpm:plan:edit','rpm:plan:remove',
      'rpm:rule:add','rpm:rule:edit','rpm:rule:remove',
      'rpm:projectArchive:add','rpm:projectArchive:edit','rpm:projectArchive:confirm',
      'rpm:projectArchive:remove','rpm:projectArchive:supplement',
      'rpm:achievement:publish','rpm:achievementCollection:export'
    )
    OR m.menu_id IN (11630, 11621, 11631, 11822, 1882, 1883, 1884, 1885, 1886, 1746, 1842)
  );

-- ---------------------------------------------------------------------------
-- E. 管理员 = 负责人 ∪ 计划/规则写 ∪ 归档管理 ∪ 流程监控 ∪ 成果发布相关
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id FROM sys_role_menu WHERE role_id = 2002;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2003, menu_id
FROM sys_menu
WHERE status = '0'
  AND (
    menu_id IN (11630, 11621, 11631, 11822)
    OR perms IN (
      'rpm:plan:add','rpm:plan:edit','rpm:plan:remove',
      'rpm:rule:list','rpm:rule:query','rpm:rule:add','rpm:rule:edit','rpm:rule:remove',
      'rpm:projectArchive:add','rpm:projectArchive:edit','rpm:projectArchive:confirm',
      'rpm:projectArchive:remove','rpm:projectArchive:supplement',
      'rpm:achievement:publish','rpm:achievement:export',
      'rpm:achievementCollection:export','rpm:budget:export',
      'workflow:task:monitor','workflow:task:start','workflow:task:approve'
    )
  );

-- 专员去掉误绑的审批/规则写/归档写（若全员 list 未带入则无影响）
DELETE rm FROM sys_role_menu rm
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE rm.role_id = 2001
  AND (
    m.perms IN (
      'workflow:task:approve','workflow:task:monitor',
      'rpm:approval:list','rpm:approval:query','rpm:approval:approve',
      'rpm:plan:add','rpm:plan:edit','rpm:plan:remove',
      'rpm:rule:add','rpm:rule:edit','rpm:rule:remove',
      'rpm:projectArchive:add','rpm:projectArchive:edit','rpm:projectArchive:confirm',
      'rpm:projectArchive:remove','rpm:projectArchive:supplement',
      'rpm:acceptance:approve','rpm:changeReq:approve','rpm:statusReq:approve','rpm:terminate:approve'
    )
    OR m.menu_id IN (1780, 1781, 1782, 1783, 11630, 11621, 11631, 11820, 11822)
  );

-- 负责人去掉仅管理员能力（幂等兜底）
DELETE rm FROM sys_role_menu rm
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE rm.role_id = 2002
  AND (
    m.perms IN (
      'workflow:task:monitor',
      'rpm:plan:add','rpm:plan:edit','rpm:plan:remove',
      'rpm:rule:add','rpm:rule:edit','rpm:rule:remove',
      'rpm:projectArchive:add','rpm:projectArchive:edit','rpm:projectArchive:confirm',
      'rpm:projectArchive:remove','rpm:projectArchive:supplement',
      'rpm:achievement:publish','rpm:achievementCollection:export'
    )
    OR m.menu_id IN (11630, 11621, 11631, 11822, 1882, 1883, 1884, 1885, 1886, 1746, 1842)
  );

-- ---------------------------------------------------------------------------
-- 核验
-- ---------------------------------------------------------------------------
SELECT r.role_key,
       SUM(m.menu_id = 1700) AS has_1700,
       SUM(m.menu_id = 1850) AS has_1850,
       SUM(m.menu_id = 1860) AS has_1860,
       SUM(m.menu_id = 1780) AS has_1780,
       COUNT(*) AS menu_cnt
FROM sys_role r
JOIN sys_role_menu rm ON rm.role_id = r.role_id
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE r.role_key IN ('rpm_specialist', 'rpm_manager', 'rpm_admin')
GROUP BY r.role_key;

SELECT 'specialist_no_approve' AS chk,
       CASE WHEN COUNT(*) = 0 THEN 'PASS' ELSE CONCAT('FAIL:', COUNT(*)) END AS result
FROM sys_role_menu rm
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE rm.role_id = 2001
  AND (m.perms LIKE '%:approve' OR m.perms = 'workflow:task:monitor' OR m.menu_id IN (1780, 1781));

SELECT 'manager_has_approve' AS chk,
       CASE WHEN COUNT(*) > 0 THEN 'PASS' ELSE 'FAIL' END AS result
FROM sys_role_menu rm
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE rm.role_id = 2002 AND m.perms = 'workflow:task:approve';
