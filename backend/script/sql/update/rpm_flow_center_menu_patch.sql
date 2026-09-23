-- 流程中心信息架构：我的任务改名为流程中心；业务角色隐藏定义/分类/SpEL/请假
-- 执行库：主库 ry_vue_5.x（菜单）

UPDATE sys_menu SET menu_name = '流程中心', icon = 'my-task', remark = '科研流程实例工作台'
WHERE menu_id = 11618 AND menu_name IN ('我的任务', '流程中心');

UPDATE sys_menu SET menu_name = '我发起的流程', order_num = 1 WHERE menu_id = 11629;
UPDATE sys_menu SET menu_name = '待审批', order_num = 2 WHERE menu_id = 11619;
UPDATE sys_menu SET menu_name = '已审批', order_num = 3 WHERE menu_id = 11632;
UPDATE sys_menu SET menu_name = '我的传阅', order_num = 4 WHERE menu_id = 11633;

-- 立项审批台账挂到流程中心下，隐藏空的顶级「审批管理」目录
UPDATE sys_menu
SET parent_id  = 11618,
    menu_name  = '立项审批台账',
    order_num  = 5,
    remark     = '仅预申报/正式立项项目台账，不含变更/升类/结题等实例'
WHERE component = 'rpm/approval/manage/index';

UPDATE sys_menu
SET visible = '1',
    remark  = '已并入流程中心，顶级目录对普通用户隐藏'
WHERE parent_id = 0 AND path = 'rpmApproval';

-- 流程查询（实例监控）仍在工作流下，名称对齐
UPDATE sys_menu SET menu_name = '流程查询' WHERE menu_id = 11621;

-- 专员/负责人不再看到定义设计器、分类、表达式、请假、全部待办
DELETE rm
FROM sys_role_menu rm
         JOIN sys_role r ON r.role_id = rm.role_id
WHERE r.role_key IN ('rpm_specialist', 'rpm_manager')
  AND rm.menu_id IN (
                     11616, 11620, 11622, 11700, 11701, 11801, 11802, 11803, 11804, 11805, 11806,
                     11623, 11624, 11625, 11626, 11627, 11630, 11631, 11638, 11639, 11640, 11641,
                     11642, 11643, 11850, 11851
    );

-- 流程中心子页对专员/负责人/科技处保底可见
INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
         JOIN sys_menu m ON m.menu_id IN (11618, 11619, 11629, 11632, 11633)
WHERE r.role_key IN ('rpm_specialist', 'rpm_manager', 'rpm_admin')
  AND r.del_flag = '0';

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
         JOIN sys_menu m ON m.component = 'rpm/approval/manage/index'
WHERE r.role_key IN ('rpm_manager', 'rpm_admin')
  AND r.del_flag = '0';
