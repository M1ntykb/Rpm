-- ============================================================================================
-- 修复：项目管理 / 里程碑 等入口跳转 /rpm/milestoneDetail、/rpm/periodRecord 出现 404
-- 原因：
--   1) 若将菜单 1875、1910 挂在「项目里程碑」1720 下，而 1720 为 menu_type=C，后端 buildMenus
--      不会把子路由注册进前端，任意 router.push 均 404。
--   2) 1875 未绑定 sys_role_menu 时，用户路由表中不存在该路径。
-- 执行库：主库 ry_vue_5.x（sys_menu、sys_role_menu）
-- 幂等：可重复执行
-- ============================================================================================

-- 恢复为科研管理直属，与前端 path 一致：/rpm/milestoneDetail、/rpm/periodRecord
UPDATE sys_menu
SET parent_id = 1700,
    order_num = CASE menu_id
        WHEN 1910 THEN 12
        WHEN 1875 THEN 13
        ELSE order_num
    END
WHERE menu_id IN (1875, 1910)
  AND parent_id = 1720;

-- 已挂在 1700 但顺序混乱时也可按需调整（仅在仍为子级错乱时执行）
-- UPDATE sys_menu SET order_num = 12 WHERE menu_id = 1910 AND parent_id = 1700;
-- UPDATE sys_menu SET order_num = 13 WHERE menu_id = 1875 AND parent_id = 1700;

INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
(2001, 1875), (2002, 1875), (2003, 1875);
