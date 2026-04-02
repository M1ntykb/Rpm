-- ============================================================================================
-- 左侧栏下拉菜单置顶补丁
-- 目标：
--   1）把「项目管理」(menu_id=1770) 移至「科研管理」(parent_id=1700) 下拉栏第 1 位
--   2）把「经费管理」(menu_id=1830) 移至「科研经费」(parent_id=1850) 下拉栏第 1 位
--   3）把「成果归集」(menu_id=1840) 移至「科研成果」(parent_id=1860) 下拉栏第 1 位
-- 执行库：主库 ry_vue_5.x（sys_menu）
-- 幂等：UPDATE 可重复执行
-- ============================================================================================

-- 1）科研管理直属菜单顺序（parent_id=1700）
UPDATE sys_menu SET order_num = 1, update_time = NOW() WHERE menu_id = 1770 AND parent_id = 1700; -- 项目管理
UPDATE sys_menu SET order_num = 2, update_time = NOW() WHERE menu_id = 1701 AND parent_id = 1700;
UPDATE sys_menu SET order_num = 3, update_time = NOW() WHERE menu_id = 1708 AND parent_id = 1700;
UPDATE sys_menu SET order_num = 4, update_time = NOW() WHERE menu_id = 1713 AND parent_id = 1700;
UPDATE sys_menu SET order_num = 5, update_time = NOW() WHERE menu_id = 1720 AND parent_id = 1700; -- 项目里程碑
UPDATE sys_menu SET order_num = 6, update_time = NOW() WHERE menu_id = 1820 AND parent_id = 1700; -- 状态变更申请
UPDATE sys_menu SET order_num = 7, update_time = NOW() WHERE menu_id = 1850 AND parent_id = 1700; -- 科研经费
UPDATE sys_menu SET order_num = 8, update_time = NOW() WHERE menu_id = 1860 AND parent_id = 1700; -- 科研成果
-- 项目里程碑详情（path=milestoneDetail）给到末尾（避免与置顶项冲突）
UPDATE sys_menu SET order_num = 9, update_time = NOW() WHERE parent_id = 1700 AND path = 'milestoneDetail';

-- 2）科研经费子菜单顺序（parent_id=1850）
UPDATE sys_menu SET order_num = 1, update_time = NOW() WHERE menu_id = 1830 AND parent_id = 1850; -- 经费管理
UPDATE sys_menu SET order_num = 2, update_time = NOW() WHERE menu_id = 1750 AND parent_id = 1850;
UPDATE sys_menu SET order_num = 3, update_time = NOW() WHERE menu_id = 1760 AND parent_id = 1850;
UPDATE sys_menu SET order_num = 4, update_time = NOW() WHERE menu_id = 1730 AND parent_id = 1850;

-- 3）科研成果子菜单顺序（parent_id=1860）
UPDATE sys_menu SET order_num = 1, update_time = NOW() WHERE menu_id = 1840 AND parent_id = 1860; -- 成果归集
UPDATE sys_menu SET order_num = 2, update_time = NOW() WHERE menu_id = 1740 AND parent_id = 1860;

