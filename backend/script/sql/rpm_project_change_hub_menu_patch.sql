-- 主库：项目变动申请（统一目录）+ 菜单中文修复 + 终止并入状态变更
-- 使用：mysql --default-character-set=utf8mb4 ry_vue_5.x < rpm_project_change_hub_menu_patch.sql

SET NAMES utf8mb4;

-- 1) 原「字段变更申请」目录升级为「项目变动申请」
UPDATE sys_menu
SET menu_name = '项目变动申请',
    path = 'projectChange',
    icon = 'nested',
    order_num = 9,
    remark = '项目情况变动统一入口：字段/人员/状态终止/归集报批',
    component = ''
WHERE menu_id = 1930;

UPDATE sys_menu SET menu_name = '字段变更', order_num = 1, parent_id = 1930 WHERE menu_id = 1931;
UPDATE sys_menu SET menu_name = '字段变更查询' WHERE menu_id = 1932;
UPDATE sys_menu SET menu_name = '字段变更新增' WHERE menu_id = 1933;
UPDATE sys_menu SET menu_name = '字段变更审批' WHERE menu_id = 1934;

-- 2) 人员变更（复用字段变更审批流，独立入口）
INSERT INTO sys_menu(menu_id, menu_name, parent_id, order_num, path, component, query_param, is_frame, is_cache, menu_type, visible, status, perms, icon, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (1952, '人员变更', 1930, 2, 'memberChange', 'rpm/project/memberChange/index', '', 1, 0, 'C', '0', '0', 'rpm:changeReq:list', 'peoples', 103, 1, NOW(), NULL, NULL, '申报成员变更（字段变更子集）')
ON DUPLICATE KEY UPDATE menu_name = VALUES(menu_name), parent_id = VALUES(parent_id), path = VALUES(path), component = VALUES(component), perms = VALUES(perms), order_num = VALUES(order_num), status = '0', visible = '0';

-- 3) 状态变更 + 终止（终止独立菜单隐藏，合入状态变更页 Tab）
UPDATE sys_menu
SET parent_id = 1930,
    menu_name = '状态与终止',
    path = 'statusRequest',
    component = 'rpm/project/statusRequest/index',
    order_num = 3,
    icon = 'switch',
    remark = '生命周期状态变更与项目终止申请'
WHERE menu_id = 1820;

UPDATE sys_menu SET menu_name = '状态变更查询' WHERE menu_id = 1821;
UPDATE sys_menu SET menu_name = '状态变更提交' WHERE menu_id = 1822;
UPDATE sys_menu SET menu_name = '状态变更审批' WHERE menu_id = 1823;

-- 隐藏原「项目终止申请」顶级菜单（能力保留在状态与终止 Tab）
UPDATE sys_menu SET visible = '1', parent_id = 1930, order_num = 99, remark = '已并入状态与终止 Tab' WHERE menu_id = 1940;

-- 4) 归集报批归入项目变动申请
UPDATE sys_menu
SET parent_id = 1930,
    menu_name = '归集报批',
    path = 'collectionSubmit',
    order_num = 4,
    icon = 'upload',
    remark = '经费与成果归集报批'
WHERE menu_id = 1945;

UPDATE sys_menu SET menu_name = '归集报批查询' WHERE menu_id = 1946;
UPDATE sys_menu SET menu_name = '归集报批提交' WHERE menu_id = 1947;
UPDATE sys_menu SET menu_name = '归集报批审批' WHERE menu_id = 1948;

-- 5) 修复常见乱码（英文 INSERT 后未 UTF-8 UPDATE）
UPDATE sys_menu SET menu_name = '项目终止申请' WHERE menu_id = 1940 AND (menu_name LIKE '%?%' OR menu_name IN ('Project Terminate', 'Project Termination'));
UPDATE sys_menu SET menu_name = '归集报批' WHERE menu_id = 1945 AND (menu_name LIKE '%?%' OR menu_name = 'Collection Submit');
UPDATE sys_menu SET menu_name = '验收评审申请' WHERE menu_id = 1870 AND (menu_name LIKE '%?%' OR menu_name LIKE '%Acceptance%');
UPDATE sys_menu SET menu_name = '成果发布门户' WHERE menu_id = 1845 AND (menu_name LIKE '%?%' OR menu_name LIKE '%Publish%');

-- 6) 角色菜单（人员变更入口）
INSERT IGNORE INTO sys_role_menu(role_id, menu_id) VALUES
  (2001, 1952), (2002, 1952), (2003, 1952);
