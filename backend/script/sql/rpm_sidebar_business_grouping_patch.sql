-- ============================================================================================
-- 科研管理侧栏业务归类：16 个平铺菜单收纳为 6 个二级目录
-- 目标结构（按科研项目全生命周期排序）：
--   申报立项(2100) → 项目执行(2101) → 科研经费(1850,不动) → 变动与验收(1930,改名) → 成果管理(1860,改名) → 归档与消息(2102)
-- 注意：
--   1) 收纳目录必须为 menu_type='M'（C 类型下挂子菜单不会被 SysMenuServiceImpl#buildMenus 注册路由，见 rpm_fix_manage_navigation_routes.sql 历史教训）
--   2) 目录 path 参与前端 URL 拼接（与 funding 目录一致），页面 URL 随之语义化变化，前端跳转引用已同步更新
--   3) 新目录角色绑定 = 其子项绑定并集，避免子项可见而目录不可见
--   4) 隐藏详情页（如 1875 项目里程碑详情）保持直属 1700，不进目录
-- 执行库：ry_vue_5.x（主库）
-- 幂等：INSERT ... ON DUPLICATE KEY UPDATE / UPDATE 可重复执行
-- ============================================================================================

-- 1) 新建二级目录（M 类型）
INSERT INTO sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, remark)
VALUES
    (2100, '申报立项', 1700, 1, 'apply', NULL, '', 1, 0, 'M', '0', '0', '', 'form', 100, 1, NOW(), '侧栏业务归类：申报立项目录'),
    (2101, '项目执行', 1700, 2, 'execution', NULL, '', 1, 0, 'M', '0', '0', '', 'management', 100, 1, NOW(), '侧栏业务归类：项目执行目录'),
    (2102, '归档与消息', 1700, 6, 'archive', NULL, '', 1, 0, 'M', '0', '0', '', 'email', 100, 1, NOW(), '侧栏业务归类：归档与消息目录')
ON DUPLICATE KEY UPDATE
    menu_name = VALUES(menu_name),
    parent_id = VALUES(parent_id),
    order_num = VALUES(order_num),
    path = VALUES(path),
    menu_type = VALUES(menu_type),
    visible = VALUES(visible),
    status = VALUES(status),
    icon = VALUES(icon),
    update_time = NOW();

-- 2) 现有目录改名与顶级顺序（目录间按生命周期排序）
UPDATE sys_menu SET menu_name = '变动与验收', order_num = 4, update_time = NOW() WHERE menu_id = 1930; -- 原「项目变动申请」
UPDATE sys_menu SET menu_name = '成果管理',   order_num = 5, update_time = NOW() WHERE menu_id = 1860; -- 原「科研成果」
UPDATE sys_menu SET order_num = 3, update_time = NOW() WHERE menu_id = 1850; -- 科研经费保持第 3 位

-- 3) 收纳 → 申报立项（2100）
UPDATE sys_menu SET parent_id = 2100, order_num = 1, update_time = NOW() WHERE menu_id = 1701; -- 项目申报
UPDATE sys_menu SET parent_id = 2100, order_num = 2, update_time = NOW() WHERE menu_id = 1708; -- 申报计划
UPDATE sys_menu SET parent_id = 2100, order_num = 3, update_time = NOW() WHERE menu_id = 1713; -- 申报规则

-- 4) 收纳 → 项目执行（2101）
UPDATE sys_menu SET parent_id = 2101, order_num = 1, update_time = NOW() WHERE menu_id = 1770; -- 项目管理
UPDATE sys_menu SET parent_id = 2101, order_num = 2, update_time = NOW() WHERE menu_id = 1720; -- 项目里程碑
UPDATE sys_menu SET parent_id = 2101, order_num = 3, update_time = NOW() WHERE menu_id = 1910; -- 月度阶段填报
UPDATE sys_menu SET parent_id = 2101, order_num = 4, update_time = NOW() WHERE menu_id = 1920; -- 过程记录
UPDATE sys_menu SET parent_id = 2101, order_num = 5, update_time = NOW() WHERE menu_id = 1888; -- 项目材料

-- 5) 验收评审申请 → 变动与验收（1930，插在原「归集报批」之后、「项目终止申请(99)」之前）
UPDATE sys_menu SET parent_id = 1930, order_num = 96, update_time = NOW() WHERE menu_id = 1870;

-- 6) 成果发布门户 → 成果管理（1860，排在成果归集/成果登记之后）
UPDATE sys_menu SET parent_id = 1860, order_num = 3, update_time = NOW() WHERE menu_id = 1845;

-- 7) 收纳 → 归档与消息（2102）
UPDATE sys_menu SET parent_id = 2102, order_num = 1, update_time = NOW() WHERE menu_id = 1880; -- 历史项目归档
UPDATE sys_menu SET parent_id = 2102, order_num = 2, update_time = NOW() WHERE menu_id = 1893; -- 公告管理
UPDATE sys_menu SET parent_id = 2102, order_num = 3, update_time = NOW() WHERE menu_id = 1899; -- 我的消息

-- 8) 新目录角色绑定（= 子项绑定并集；1860 补绑 2003，因果发布门户 1845 原绑定含 2003）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
    (2001, 2100), (2002, 2100), (2003, 2100), (2004, 2100),
    (2001, 2101), (2002, 2101), (2003, 2101), (2004, 2101),
    (1, 2102), (2001, 2102), (2002, 2102), (2003, 2102),
    (2003, 1860);

-- ============================================================================================
-- 校验
-- ============================================================================================
SELECT m.menu_id, m.menu_name, m.path, m.menu_type, m.order_num
FROM sys_menu m
WHERE m.parent_id = 1700 AND m.visible = '0' AND m.status = '0'
ORDER BY m.order_num;

SELECT p.menu_name AS dir_name, m.menu_id, m.menu_name, m.path, m.order_num
FROM sys_menu m
JOIN sys_menu p ON m.parent_id = p.menu_id
WHERE m.parent_id IN (2100, 2101, 2102, 1850, 1860, 1930)
  AND m.visible = '0' AND m.status = '0'
ORDER BY p.order_num, m.order_num;
