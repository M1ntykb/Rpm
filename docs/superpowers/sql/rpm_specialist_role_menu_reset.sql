-- ============================================================================================
-- 科研专员 (role_id=2001 / rpm_specialist) 菜单权限重置
-- 方案 C：一线干活 + 申报计划只读 + 历史归档只读 + 可撤销申请 + 可终止申请
-- 规格：docs/superpowers/specs/2026-07-15-rpm-specialist-permission-design.md
-- ============================================================================================

SET NAMES utf8mb4;
USE `ry_vue_5.x`;

-- 终止申请页对专员侧栏可见（原 visible=1 隐藏）
UPDATE sys_menu SET visible = '0', update_time = sysdate()
WHERE menu_id = 1940 AND visible <> '0';

-- 清空后按白名单重绑（不影响 2002/2003）
DELETE FROM sys_role_menu WHERE role_id = 2001;

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT 2001, menu_id
FROM sys_menu
WHERE menu_id IN (
  -- 父目录 / 任务壳
  1700, 1850, 1860, 1930, 11618,
  -- 我的任务
  11619, 11629, 11632, 11633, 11821,
  -- 项目申报 / 管理（删除由后端校验项目归属）
  1701, 1702, 1703, 1704, 1705, 1706, 1707, 1795, 1796, 1935,
  1770, 1771,
  -- 申报计划只读
  1708, 1709,
  -- 里程碑 / 过程 / 填报
  1720, 1721, 1722, 1723, 1724, 1875,
  1920, 1921, 1922,
  1910, 1911, 1912, 1913, 1914,
  -- 经费
  1830, 1831, 1750, 1751, 1752, 1753, 1754,
  1760, 1761, 1762, 1763, 1764,
  1730, 1731, 1732, 1733, 1734,
  -- 成果登记（不含门户/归集）
  1740, 1741, 1742, 1743, 1744,
  -- 材料
  1888, 1889, 1890, 1891, 1892,
  -- 验收申请
  1870, 1871, 1872,
  -- 历史归档只读
  1880, 1881,
  -- 变动 / 状态 / 终止申请
  1931, 1932, 1933,
  1952,
  1820, 1821, 1822,
  1940, 1941, 1942,
  -- OSS 上传
  1601
)
AND status = '0';

-- 兜底：按 perms 再补一次（防 menu_id 环境差异）；排除归集报批/规则/审批等管理页
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT 2001, m.menu_id
FROM sys_menu m
WHERE m.status = '0'
  AND m.menu_id NOT IN (
    1710, 1711, 1712, 1713, 1714, 1715, 1716, 1717,
    1780, 1781, 1782, 1783,
    1840, 1841, 1842, 1845, 1846,
    1873, 1882, 1883, 1884, 1885, 1886,
    1934, 1943, 1945, 1946, 1947, 1948,
    1823
  )
  AND (
    m.menu_id IN (1700, 1850, 1860, 1930, 11616, 11618, 11619, 11620, 11629, 11632, 11633, 11700, 11850, 1601)
    OR m.perms IN (
      'rpm:project:list','rpm:project:query','rpm:project:add','rpm:project:edit','rpm:project:remove',
      'rpm:project:export','rpm:project:submitPre','rpm:project:submitFormal',
      'rpm:project:submitClosure','rpm:project:submitTerminate',
      'rpm:plan:list','rpm:plan:query',
      'rpm:rule:list','rpm:rule:query',
      'rpm:milestone:list','rpm:milestone:query','rpm:milestone:add','rpm:milestone:edit','rpm:milestone:remove',
      'rpm:processRecord:list','rpm:processRecord:query','rpm:processRecord:edit',
      'rpm:periodRecord:list','rpm:periodRecord:query','rpm:periodRecord:add','rpm:periodRecord:edit','rpm:periodRecord:remove',
      'rpm:budgetManage:list','rpm:budgetManage:query',
      'rpm:budget:list','rpm:budget:query','rpm:budget:add','rpm:budget:edit','rpm:budget:remove',
      'rpm:budgetItem:list','rpm:budgetItem:query','rpm:budgetItem:add','rpm:budgetItem:edit','rpm:budgetItem:remove',
      'rpm:budgetExec:list','rpm:budgetExec:query','rpm:budgetExec:add','rpm:budgetExec:edit','rpm:budgetExec:remove',
      'rpm:achievement:list','rpm:achievement:query','rpm:achievement:add','rpm:achievement:edit','rpm:achievement:remove',
      'rpm:projectFile:list','rpm:projectFile:query','rpm:projectFile:add','rpm:projectFile:edit','rpm:projectFile:remove',
      'rpm:acceptance:list','rpm:acceptance:query','rpm:acceptance:add',
      'rpm:projectArchive:list','rpm:projectArchive:query',
      'rpm:changeReq:list','rpm:changeReq:query','rpm:changeReq:add',
      'rpm:statusReq:list','rpm:statusReq:query','rpm:statusReq:add',
      'rpm:terminate:list','rpm:terminate:query','rpm:terminate:add',
      'rpm:collectionSubmit:add',
      'workflow:task:list','workflow:task:start',
      'workflow:definition:list','workflow:definition:query',
      'system:oss:upload'
    )
  );

-- 核验：专员不得拥有审批/规则/计划写/归档写
SELECT 'forbid_approve_or_admin' AS chk,
       CASE WHEN COUNT(*) = 0 THEN 'PASS' ELSE CONCAT('FAIL:', COUNT(*)) END AS result
FROM sys_role_menu rm
JOIN sys_menu m ON m.menu_id = rm.menu_id
WHERE rm.role_id = 2001
  AND (
    m.perms IN (
      'workflow:task:approve','workflow:task:monitor',
      'rpm:approval:list','rpm:approval:query','rpm:approval:approve',
      'rpm:rule:add','rpm:rule:edit','rpm:rule:remove',
      'rpm:plan:add','rpm:plan:edit','rpm:plan:remove',
      'rpm:projectArchive:add','rpm:projectArchive:edit','rpm:projectArchive:confirm',
      'rpm:projectArchive:remove','rpm:projectArchive:supplement',
      'rpm:acceptance:approve','rpm:changeReq:approve','rpm:statusReq:approve','rpm:terminate:approve',
      'rpm:achievement:publish','rpm:achievementPublish:list','rpm:achievementCollection:list'
    )
    OR m.menu_id IN (1713, 1780, 1781, 1840, 1845)
  );

SELECT 'specialist_menu_count' AS chk, COUNT(*) AS cnt
FROM sys_role_menu WHERE role_id = 2001;
