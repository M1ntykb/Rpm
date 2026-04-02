-- 调整左侧顶级菜单顺序：首页 → 科研管理 → 审批管理 → 我的任务
-- 执行库：ry_vue_5.x

UPDATE sys_menu
SET order_num = 2,
    update_time = NOW()
WHERE parent_id = 0
  AND menu_name = '科研管理';

UPDATE sys_menu
SET order_num = 3,
    update_time = NOW()
WHERE parent_id = 0
  AND path = 'rpmApproval';

UPDATE sys_menu
SET order_num = 4,
    update_time = NOW()
WHERE parent_id = 0
  AND path = 'task';

SELECT menu_id, parent_id, menu_name, order_num, path
FROM sys_menu
WHERE parent_id = 0
  AND (menu_name IN ('首页', '科研管理', '我的任务') OR path IN ('rpmApproval', 'task'))
ORDER BY order_num, menu_id;
