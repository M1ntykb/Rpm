-- ============================================================================================
-- 进度模块合并与左侧菜单重排
-- 目标：
-- 1）把「月度阶段填报」（menu_id=1910）合并到「项目里程碑」（menu_id=1720）目录下
-- 2）把「项目里程碑详情」（menu_id=1875）也作为子入口挂到「项目里程碑」下（便于历史项目查看）
-- 3）按科研项目完整生命周期的顺序重排 parent_id=1700 下主要菜单 order_num
-- 执行库：主库 ry_vue_5.x（sys_menu、sys_role_menu）
-- 幂等：UPDATE 可重复执行
-- ============================================================================================

-- 1）【已废止挂到 1720】「项目里程碑」1720 为 menu_type=C（菜单页），其下子菜单不会被
--    SysMenuServiceImpl#buildMenus 注册到 Vue Router，导致 /rpm/milestoneDetail、/rpm/periodRecord 跳转 404。
--    1875、1910 必须保持 parent_id=1700（与前端 router.push 路径一致）。若曾执行旧版合并，请执行
--    script/sql/rpm_fix_manage_navigation_routes.sql 恢复。
-- （以下为原合并逻辑，注释保留备查）
-- UPDATE sys_menu SET parent_id = 1720, order_num = 12 WHERE menu_id = 1910;
-- UPDATE sys_menu SET parent_id = 1720, order_num = 13 WHERE menu_id = 1875;

-- 2）重排顶级（parent_id=1700）：按流程先后顺序
UPDATE sys_menu SET order_num = 1 WHERE menu_id = 1701; -- 项目申报
UPDATE sys_menu SET order_num = 2 WHERE menu_id = 1708; -- 申报计划
UPDATE sys_menu SET order_num = 3 WHERE menu_id = 1713; -- 申报规则
UPDATE sys_menu SET order_num = 4 WHERE menu_id = 1770; -- 项目管理
UPDATE sys_menu SET order_num = 5 WHERE menu_id = 1720; -- 项目里程碑（包含月度填报入口）
UPDATE sys_menu SET order_num = 6 WHERE menu_id = 1820; -- 状态变更申请
UPDATE sys_menu SET order_num = 7 WHERE menu_id = 1850; -- 科研经费
UPDATE sys_menu SET order_num = 8 WHERE menu_id = 1860; -- 科研成果
UPDATE sys_menu SET order_num = 9 WHERE menu_id = 1920; -- 流程留痕

