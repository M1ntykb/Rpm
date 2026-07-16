-- ============================================================================================
-- 在研模块（里程碑）菜单、字典与权限补丁
-- 执行库：ry_vue_5.x
-- 前置：已执行 rpm_project_menu_dict.sql
-- ============================================================================================

-- 字典类型与字典项：里程碑状态
INSERT IGNORE INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(203, '000000', '里程碑状态', 'rpm_milestone_status', 103, 1, sysdate(), NULL, NULL, '科研-里程碑状态');

INSERT IGNORE INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(20301, '000000', 1, '未开始', '0', 'rpm_milestone_status', '', 'info', 'Y', 103, 1, sysdate(), NULL, NULL, ''),
(20302, '000000', 2, '进行中', '1', 'rpm_milestone_status', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20303, '000000', 3, '已完成', '2', 'rpm_milestone_status', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20304, '000000', 4, '延期', '3', 'rpm_milestone_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '');

-- 菜单与按钮权限
INSERT IGNORE INTO sys_menu VALUES
(1720, '项目里程碑', 1700, 4, 'milestone', 'rpm/project/milestone/index', '', 1, 0, 'C', '0', '0', 'rpm:milestone:list', 'date', 103, 1, sysdate(), NULL, NULL, '在研项目里程碑管理');
INSERT IGNORE INTO sys_menu VALUES
(1721, '里程碑查询', 1720, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:milestone:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1722, '里程碑新增', 1720, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:milestone:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1723, '里程碑修改', 1720, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:milestone:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1724, '里程碑删除', 1720, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:milestone:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
