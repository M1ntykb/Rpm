-- 调整左侧顶级菜单顺序：
-- 科研管理 → 审批管理 → 我的任务 → 工作流 → 系统管理 → 系统监控
-- 租户子模块并入系统管理见：rpm_sidebar_tenant_merge_and_order_patch.sql
-- 执行库：ry_vue_5.x

UPDATE sys_menu
SET order_num = 1,
    update_time = NOW()
WHERE parent_id = 0
  AND menu_name = '科研管理';

UPDATE sys_menu
SET order_num = 2,
    update_time = NOW()
WHERE parent_id = 0
  AND path = 'rpmApproval';

UPDATE sys_menu
SET order_num = 3,
    update_time = NOW()
WHERE parent_id = 0
  AND path = 'task';

UPDATE sys_menu
SET order_num = 4,
    update_time = NOW()
WHERE parent_id = 0
  AND path = 'workflow';

UPDATE sys_menu
SET order_num = 5,
    update_time = NOW()
WHERE menu_id = 1
  AND parent_id = 0;

UPDATE sys_menu
SET order_num = 6,
    update_time = NOW()
WHERE menu_id = 2
  AND parent_id = 0;

SELECT menu_id, parent_id, menu_name, order_num, path, status, visible
FROM sys_menu
WHERE parent_id = 0
ORDER BY order_num, menu_id;
