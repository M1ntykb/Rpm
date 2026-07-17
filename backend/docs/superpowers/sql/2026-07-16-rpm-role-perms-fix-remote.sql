-- =====================================================================
-- 科研专员/部门负责人/科研管理员 权限补齐脚本（远程 base_hk_project_v2 @172.16.17.102）
-- 2026-07-16
-- 与本机脚本同源；远程库额外补 1709/1713/1714/1922 等（远程落后于本机）。
-- 幂等 INSERT IGNORE，不动代码。
-- =====================================================================

USE base_hk_project_v2;

-- 1) 系统菜单（dept tree / 部门下拉 / 用户下拉 需要的查询级权限）
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2001, 100), (2001, 1001), (2001, 1017),
  (2002, 100), (2002, 1001), (2002, 1017),
  (2003, 100), (2003, 1001), (2003, 1017);

-- 2) 科研专员(2001) 应补的 RPM 按钮/导出/补全权限
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2001, 1745),  -- 成果归集导出
  (2001, 1755),  -- 经费归集导出
  (2001, 1842),  -- 归集导出
  (2001, 1886),  -- 结题资料补全
  -- 远程额外（本地已有，远程落后）
  (2001, 1709),  -- 申报计划查询 rpm:plan:query
  (2001, 1713),  -- 申报规则 rpm:rule:list
  (2001, 1714),  -- 申报规则查询 rpm:rule:query
  (2001, 1922);  -- 过程记录编辑 rpm:processRecord:edit

-- 3) 部门负责人(2002) 应补权限
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2002, 1842),  -- 归集导出
  (2002, 1886),  -- 结题资料补全
  -- 远程额外（本地已有：审批本部门）
  (2002, 1709),  -- 申报计划查询
  (2002, 1713),  -- 申报规则
  (2002, 1714),  -- 申报规则查询
  (2002, 1823),  -- 状态变更审批 rpm:statusReq:approve
  (2002, 1922),  -- 过程记录编辑
  (2002, 1934),  -- 字段变更审批 rpm:changeReq:approve
  (2002, 1943),  -- 终止申请审批 rpm:terminate:approve
  (2002, 1948);  -- 归集报批审批 rpm:changeReq:approve

-- 4) 科研管理员(2003) 应补权限
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2003, 1705),  -- 项目申报删除
  (2003, 1922);  -- 过程记录编辑

-- 验证
SELECT r.role_id, r.role_name,
       SUM(CASE WHEN m.perms='system:user:list' THEN 1 ELSE 0 END) AS has_user_list,
       SUM(CASE WHEN m.perms='system:dept:query' THEN 1 ELSE 0 END) AS has_dept_query,
       COUNT(m.menu_id) AS total_menus
FROM sys_role r LEFT JOIN sys_role_menu rm ON rm.role_id=r.role_id
  LEFT JOIN sys_menu m ON m.menu_id=rm.menu_id
WHERE r.role_id IN (2001,2002,2003) GROUP BY r.role_id, r.role_name;
