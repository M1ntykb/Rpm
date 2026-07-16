-- 停用「测试菜单」及其子菜单（与 ry_vue_5.X.sql 中 menu_id 5、1500-1511 一致）
-- 执行后 getRouters 不再返回这些菜单（status=1 为停用，见 SystemConstants.DISABLE）
UPDATE sys_menu SET status = '1' WHERE menu_id IN (
  5,
  1500, 1501, 1502, 1503, 1504, 1505,
  1506, 1507, 1508, 1509, 1510, 1511
);
