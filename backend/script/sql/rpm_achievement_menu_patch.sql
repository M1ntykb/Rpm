-- ============================================================================================
-- 在研模块（成果登记）菜单、字典与权限补丁
-- 执行库：ry_vue_5.x
-- 前置：已执行 rpm_project_menu_dict.sql
-- ============================================================================================

-- 字典：成果类型（与表说明及后端校验一致）
INSERT IGNORE INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(204, '000000', '成果类型', 'rpm_achv_type', 103, 1, sysdate(), NULL, NULL, '科研-成果类型');

INSERT IGNORE INTO sys_dict_data
(dict_code, tenant_id, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(20401, '000000', 1, '论文', 'PAPER', 'rpm_achv_type', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20402, '000000', 2, '专利', 'PATENT', 'rpm_achv_type', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20403, '000000', 3, '软件著作权', 'SOFTWARE_COPYRIGHT', 'rpm_achv_type', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20404, '000000', 4, '著作/图书', 'BOOK', 'rpm_achv_type', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20405, '000000', 5, '获奖', 'AWARD', 'rpm_achv_type', '', 'danger', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20406, '000000', 6, '标准', 'STANDARD', 'rpm_achv_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, ''),
(20407, '000000', 7, '其他', 'OTHER', 'rpm_achv_type', '', '', 'Y', 103, 1, sysdate(), NULL, NULL, '');

-- 菜单与按钮权限（menu_id 1740~1744 预留，避免与既有菜单冲突）
INSERT IGNORE INTO sys_menu VALUES
(1740, '成果登记', 1700, 6, 'achievement', 'rpm/project/achievement/index', '', 1, 0, 'C', '0', '0', 'rpm:achievement:list', 'documentation', 103, 1, sysdate(), NULL, NULL, '在研项目成果登记');
INSERT IGNORE INTO sys_menu VALUES
(1741, '成果查询', 1740, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:achievement:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1742, '成果新增', 1740, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:achievement:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1743, '成果修改', 1740, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:achievement:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES
(1744, '成果删除', 1740, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:achievement:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
