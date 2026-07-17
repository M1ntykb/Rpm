-- =====================================================================
-- 科研专员/部门负责人/科研管理员 权限补齐脚本（本机 ry_vue_5.x）
-- 2026-07-16
-- 背景：移动端登录科研专员后访问「项目申报(经费入口说明)/申报计划」等页面
--   弹出"没有访问权限，请联系管理员授权"。
-- 根因：RPM 多个页面 onMounted 调用 deptTreeSelect() → /system/user/deptTree
--   该接口 @SaCheckPermission("system:user:list")，而 2001/2002 仅授了 rpm:* 菜单，
--   缺 system:user:list / system:dept:query → Sa-Token 抛 NotPermissionException → 403。
-- 次因：2001 缺导出/补全等按钮权限；远程库还缺 1709/1922/1713/1714 等（本地已有）。
-- 策略：纯 SQL 补 sys_role_menu（幂等 INSERT IGNORE），不动代码、不改菜单 perms。
--   不授审批/删除/管理员级权限给科研专员。
-- =====================================================================

USE `ry_vue_5.x`;

-- 1) 系统菜单（dept tree / 部门下拉 / 用户下拉 需要的查询级权限）
--    100=用户管理(system:user:list) 1001=用户查询(system:user:query) 1017=部门查询(system:dept:query)
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2001, 100), (2001, 1001), (2001, 1017),
  (2002, 100), (2002, 1001), (2002, 1017),
  (2003, 100), (2003, 1001), (2003, 1017);

-- 2) 科研专员(2001) 应补的 RPM 按钮/导出/补全权限（本机+远程都补）
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2001, 1745),  -- 成果归集导出 rpm:achievement:export
  (2001, 1755),  -- 经费归集导出 rpm:budget:export
  (2001, 1842),  -- 归集导出   rpm:achievementCollection:export
  (2001, 1886);  -- 结题资料补全 rpm:projectArchive:supplement

-- 3) 部门负责人(2002) 应补的导出/补全权限（本机+远程都补）
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2002, 1842),  -- 归集导出
  (2002, 1886);   -- 结题资料补全

-- 4) 科研管理员(2003) 应补项目删除权限（管理员级）
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2003, 1705);   -- 项目申报删除 rpm:project:remove

-- 验证
SELECT r.role_id, r.role_name,
       SUM(CASE WHEN m.perms='system:user:list' THEN 1 ELSE 0 END) AS has_user_list,
       SUM(CASE WHEN m.perms='system:dept:query' THEN 1 ELSE 0 END) AS has_dept_query,
       COUNT(m.menu_id) AS total_menus
FROM sys_role r LEFT JOIN sys_role_menu rm ON rm.role_id=r.role_id
  LEFT JOIN sys_menu m ON m.menu_id=rm.menu_id
WHERE r.role_id IN (2001,2002,2003) GROUP BY r.role_id, r.role_name;
