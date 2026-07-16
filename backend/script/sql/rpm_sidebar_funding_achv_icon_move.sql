-- ============================================================================================
-- 侧栏图标位置调整（幂等）：科研经费 / 科研成果 父级使用子页原图标，子菜单沿用原父级图标
-- 执行后需重新登录或刷新路由缓存，前端从 getRouters 读取 meta.icon
-- ============================================================================================

UPDATE sys_menu SET icon = 'money', update_time = NOW() WHERE menu_id = 1850 AND menu_name = '科研经费';
UPDATE sys_menu SET icon = 'wallet', update_time = NOW() WHERE menu_id = 1730 AND menu_name = '预算执行';
UPDATE sys_menu SET icon = 'documentation', update_time = NOW() WHERE menu_id = 1860 AND menu_name = '科研成果';
UPDATE sys_menu SET icon = 'medal', update_time = NOW() WHERE menu_id = 1740 AND menu_name = '成果登记';
