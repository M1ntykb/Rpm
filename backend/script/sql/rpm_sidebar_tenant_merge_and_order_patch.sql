-- 侧栏调整：租户子模块并入系统管理；重排顶级模块顺序
-- 目标顺序：科研管理 → 审批管理 → 我的任务 → 工作流 → 系统管理 → 系统监控
-- 执行库：ry_vue_5.x（主库）
-- 可重复执行

-- 1) 租户管理、租户套餐管理并入「系统管理」
UPDATE sys_menu
SET parent_id   = 1,
    order_num   = 12,
    update_time = NOW()
WHERE menu_id = 121;

UPDATE sys_menu
SET parent_id   = 1,
    order_num   = 13,
    update_time = NOW()
WHERE menu_id = 122;

-- 2) 停用空的「租户管理」顶级目录（不再出现在侧栏）
UPDATE sys_menu
SET status      = '1',
    visible     = '1',
    order_num   = 99,
    update_time = NOW()
WHERE menu_id = 6
  AND parent_id = 0
  AND path = 'tenant';

-- 3) 顶级模块顺序
UPDATE sys_menu
SET order_num = 1, update_time = NOW()
WHERE parent_id = 0 AND menu_name = '科研管理';

UPDATE sys_menu
SET order_num = 2, update_time = NOW()
WHERE parent_id = 0 AND path = 'rpmApproval';

UPDATE sys_menu
SET order_num = 3, update_time = NOW()
WHERE parent_id = 0 AND path = 'task';

UPDATE sys_menu
SET order_num = 4, update_time = NOW()
WHERE parent_id = 0 AND path = 'workflow';

UPDATE sys_menu
SET order_num = 5, update_time = NOW()
WHERE menu_id = 1 AND parent_id = 0;

UPDATE sys_menu
SET order_num = 6, update_time = NOW()
WHERE menu_id = 2 AND parent_id = 0;

-- 校验
SELECT menu_id, menu_name, order_num, path, status, visible
FROM sys_menu
WHERE parent_id = 0
ORDER BY order_num, menu_id;

SELECT menu_id, parent_id, menu_name, order_num, path
FROM sys_menu
WHERE menu_id IN (6, 121, 122)
   OR (parent_id = 1 AND menu_id IN (121, 122))
ORDER BY menu_id;
