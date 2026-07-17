-- 收紧科研角色：部门树改走 system:dept:query 后，可收回用户管理 list/query，避免侧栏暴露与横向枚举。
-- 同时补齐 OSS 下载/查询，配合服务端归属校验后 FileUpload 回显/下载可用。
-- 本机：ry_vue_5.x ；远程：base_hk_project_v2
-- 菜单：100=用户管理(system:user:list) 1001=用户查询 1600=OSS查询 1602=OSS下载 1017=部门查询

-- 1) 收回专员/负责人的用户管理入口（保留 1017 部门查询）
DELETE FROM sys_role_menu WHERE role_id IN (2001, 2002) AND menu_id IN (100, 1001);

-- 2) 补 OSS 查询/下载（1600/1602）；上传 1601 若缺失也补
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2001, 1600), (2001, 1601), (2001, 1602),
  (2002, 1600), (2002, 1601), (2002, 1602),
  (2003, 1600), (2003, 1601), (2003, 1602);

-- 验证
SELECT role_id,
       MAX(menu_id=100)  AS has_user_list,
       MAX(menu_id=1001) AS has_user_query,
       MAX(menu_id=1017) AS has_dept_query,
       MAX(menu_id=1600) AS has_oss_query,
       MAX(menu_id=1602) AS has_oss_download
FROM sys_role_menu
WHERE role_id IN (2001, 2002, 2003)
GROUP BY role_id;
