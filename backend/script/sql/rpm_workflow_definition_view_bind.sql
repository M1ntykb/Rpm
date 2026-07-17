-- ============================================================================================
-- RPM：全员可查看「流程定义图 / 流程进度图」（只读），不可改流程定义
-- 日期：2026-07-16
-- 目标库：主库（含 sys_menu / sys_role_menu）
-- 幂等：可重复执行
-- ============================================================================================
-- 能力说明：
--   1) 流程定义图：侧栏「工作流 → 流程定义」→ 已发布「查看」（warm-flow-ui disabled）
--   2) 流程进度图：过程记录「查看流程图」/ 办理页「流程进度」（instanceId + type=FlowChart）
--   3) 写操作（新增/设计/发布/删除/导入导出/启停）仅绑定 workflow:definition:edit
--      —— 本脚本不对业务角色授予 edit；超管仍按框架 * 权限可维护
-- ============================================================================================

-- 1) 菜单 perms：流程定义目录 = list；设计页（隐藏路由）= query
UPDATE sys_menu
SET perms = 'workflow:definition:list',
    remark = 'RPM：全员可查看流程定义图（只读列表入口）'
WHERE menu_id = 11620;

UPDATE sys_menu
SET perms = 'workflow:definition:query',
    remark = 'RPM：流程设计/查看页（隐藏）；只读查看依赖 definition:list/query'
WHERE menu_id = 11700;

-- 2) 按钮权限（F）
INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache,
  menu_type, visible, status, perms, icon, create_dept, create_by, create_time, remark
)
SELECT 11850, '流程定义查询', 11620, 1, '#', '', NULL, 1, 0,
       'F', '0', '0', 'workflow:definition:query', '#', 103, 1, NOW(),
       '查看流程定义/定义图（只读）'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 11850);

INSERT INTO sys_menu (
  menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache,
  menu_type, visible, status, perms, icon, create_dept, create_by, create_time, remark
)
SELECT 11851, '流程定义维护', 11620, 2, '#', '', NULL, 1, 0,
       'F', '0', '0', 'workflow:definition:edit', '#', 103, 1, NOW(),
       '新增/设计/发布/删除/导入导出/启停；不对业务角色开放'
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 11851);

-- 3) 全员 RPM 角色：定义图入口 + 过程记录（进度图入口）
--    菜单：11616 工作流父目录、11620 流程定义、11700 设计页、11850 query
--    过程记录：1920/1921（科技委等可能此前未绑）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key IN (
    'rpm_specialist', 'rpm_manager', 'rpm_admin',
    'rpm_committee_member', 'rpm_committee_director'
  )
  AND r.del_flag = '0'
  AND m.menu_id IN (11616, 11620, 11700, 11850, 1920, 1921);

-- 4) 显式按 perms 兜底（避免菜单 id 环境境不一致）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
JOIN sys_menu m ON m.perms IN (
    'workflow:definition:list',
    'workflow:definition:query',
    'rpm:processRecord:list',
    'rpm:processRecord:query'
  )
WHERE r.role_key IN (
    'rpm_specialist', 'rpm_manager', 'rpm_admin',
    'rpm_committee_member', 'rpm_committee_director'
  )
  AND r.del_flag = '0';

-- 5) 核验：业务角色不得拥有 definition:edit
SELECT 'rpm_no_definition_edit' AS chk,
       CASE WHEN COUNT(*) = 0 THEN 'PASS' ELSE CONCAT('FAIL:', COUNT(*)) END AS result
FROM sys_role_menu rm
JOIN sys_role r ON r.role_id = rm.role_id
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE r.role_key IN (
    'rpm_specialist', 'rpm_manager', 'rpm_admin',
    'rpm_committee_member', 'rpm_committee_director'
  )
  AND m.perms = 'workflow:definition:edit';

SELECT 'rpm_has_definition_view' AS chk,
       r.role_key,
       COUNT(*) AS menu_cnt
FROM sys_role r
JOIN sys_role_menu rm ON rm.role_id = r.role_id
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE r.role_key IN (
    'rpm_specialist', 'rpm_manager', 'rpm_admin',
    'rpm_committee_member', 'rpm_committee_director'
  )
  AND m.menu_id IN (11616, 11620, 11700, 11850)
GROUP BY r.role_key
ORDER BY r.role_key;
