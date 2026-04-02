-- ============================================================================================
-- 科研项目-项目申报：菜单权限 + 字典（在 ry_vue_5.X.sql 与 rpm_research_project.sql 之后执行）
-- ============================================================================================

-- 字典类型
INSERT INTO sys_dict_type VALUES (200, '000000', '申报阶段', 'rpm_apply_status', 103, 1, sysdate(), NULL, NULL, '科研-申报阶段');
INSERT INTO sys_dict_type VALUES (201, '000000', '项目类别', 'rpm_project_category', 103, 1, sysdate(), NULL, NULL, '科研-A/B/C 类别');
INSERT INTO sys_dict_type VALUES (202, '000000', '项目生命周期', 'rpm_project_status', 103, 1, sysdate(), NULL, NULL, '科研-项目状态');

-- 申报阶段 rpm_apply_status：0草稿 1预申报 2正式申报
INSERT INTO sys_dict_data VALUES (20001, '000000', 1, '草稿', '0', 'rpm_apply_status', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20002, '000000', 2, '预申报', '1', 'rpm_apply_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20003, '000000', 3, '正式申报', '2', 'rpm_apply_status', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, '');

-- 项目类别
INSERT INTO sys_dict_data VALUES (20011, '000000', 1, 'A类', 'A', 'rpm_project_category', '', 'primary', 'Y', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20012, '000000', 2, 'B类', 'B', 'rpm_project_category', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20013, '000000', 3, 'C类', 'C', 'rpm_project_category', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '');

-- 生命周期（与后端 project_status 字符串一致）
INSERT INTO sys_dict_data VALUES (20021, '000000', 1, '筹备', 'PREPARING', 'rpm_project_status', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20022, '000000', 2, '待审批', 'APPROVING', 'rpm_project_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20023, '000000', 3, '在研', 'IN_PROGRESS', 'rpm_project_status', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20024, '000000', 4, '暂停', 'SUSPENDED', 'rpm_project_status', '', 'danger', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20028, '000000', 5, '变更审批中', 'CHANGING', 'rpm_project_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20025, '000000', 6, '待验收', 'PENDING_ACCEPTANCE', 'rpm_project_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20026, '000000', 7, '已结题', 'CLOSED', 'rpm_project_status', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20027, '000000', 8, '已归档', 'ARCHIVED', 'rpm_project_status', 'rpm-project-status-archived', 'success', 'N', 103, 1, sysdate(), NULL, NULL, '');

-- 一级菜单：科研管理
INSERT INTO sys_menu VALUES (1700, '科研管理', 0, 6, 'rpm', NULL, '', 1, 0, 'M', '0', '0', '', 'education', 103, 1, sysdate(), NULL, NULL, '科研管理目录');
-- 项目申报
INSERT INTO sys_menu VALUES (1701, '项目申报', 1700, 1, 'project', 'rpm/project/index', '', 1, 0, 'C', '0', '0', 'rpm:project:list', 'form', 103, 1, sysdate(), NULL, NULL, '科研项目申报');
INSERT INTO sys_menu VALUES (1702, '项目申报查询', 1701, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1703, '项目申报新增', 1701, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1704, '项目申报修改', 1701, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1705, '项目申报删除', 1701, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1706, '提交预申报', 1701, 5, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:submitPre', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1707, '提交正式申报', 1701, 6, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:submitFormal', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT IGNORE INTO sys_menu VALUES (1795, '结题申请', 1701, 7, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:submitClosure', '#', 103, 1, sysdate(), NULL, NULL, '在研项目完结（结题）');
INSERT IGNORE INTO sys_menu VALUES (1796, '项目申报导出', 1701, 8, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:project:export', '#', 103, 1, sysdate(), NULL, NULL, '导出筛选条件下的项目申报 Excel');
