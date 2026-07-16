-- ============================================================================================
-- 申报计划 / 申报规则：菜单权限 + 字典（在 rpm_project_menu_dict.sql 之后执行）
-- ============================================================================================

-- 计划状态：0草稿 1已发布 2已截止 3已停用
INSERT INTO sys_dict_type VALUES (203, '000000', '申报计划状态', 'rpm_plan_status', 103, 1, sysdate(), NULL, NULL, '科研-计划状态');
INSERT INTO sys_dict_data VALUES (20031, '000000', 1, '草稿', '0', 'rpm_plan_status', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20032, '000000', 2, '已发布', '1', 'rpm_plan_status', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20033, '000000', 3, '已截止', '2', 'rpm_plan_status', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20034, '000000', 4, '已停用', '3', 'rpm_plan_status', '', 'danger', 'N', 103, 1, sysdate(), NULL, NULL, '');

-- 规则校验类型（与 RpmApplyValidationServiceImpl 一致）
INSERT INTO sys_dict_type VALUES (204, '000000', '申报校验类型', 'rpm_rule_check_type', 103, 1, sysdate(), NULL, NULL, '科研-规则校验类型');
INSERT INTO sys_dict_data VALUES (20051, '000000', 1, '必填 REQUIRED', 'REQUIRED', 'rpm_rule_check_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20052, '000000', 2, '最小值 MIN', 'MIN', 'rpm_rule_check_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20053, '000000', 3, '最大值 MAX', 'MAX', 'rpm_rule_check_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20054, '000000', 4, '区间 RANGE', 'RANGE', 'rpm_rule_check_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20055, '000000', 5, '正则 REGEX', 'REGEX', 'rpm_rule_check_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20056, '000000', 6, '枚举 ENUM', 'ENUM', 'rpm_rule_check_type', '', '', 'N', 103, 1, sysdate(), NULL, NULL, '');

-- 规则启用：0启用 1停用
INSERT INTO sys_dict_type VALUES (205, '000000', '规则启用状态', 'rpm_rule_status', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20041, '000000', 1, '启用', '0', 'rpm_rule_status', '', 'success', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20042, '000000', 2, '停用', '1', 'rpm_rule_status', '', 'info', 'N', 103, 1, sysdate(), NULL, NULL, '');

-- 适用阶段（规则表 apply_stage）
INSERT INTO sys_dict_type VALUES (206, '000000', '规则适用阶段', 'rpm_rule_apply_stage', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20061, '000000', 1, '预申报', '1', 'rpm_rule_apply_stage', '', 'warning', 'N', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_dict_data VALUES (20062, '000000', 2, '正式申报', '2', 'rpm_rule_apply_stage', '', 'primary', 'N', 103, 1, sysdate(), NULL, NULL, '');

-- 菜单
INSERT INTO sys_menu VALUES (1708, '申报计划', 1700, 2, 'applyPlan', 'rpm/apply/plan/index', '', 1, 0, 'C', '0', '0', 'rpm:plan:list', 'documentation', 103, 1, sysdate(), NULL, NULL, '科研申报计划维护');
INSERT INTO sys_menu VALUES (1709, '申报计划查询', 1708, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:plan:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1710, '申报计划新增', 1708, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:plan:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1711, '申报计划修改', 1708, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:plan:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1712, '申报计划删除', 1708, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:plan:remove', '#', 103, 1, sysdate(), NULL, NULL, '');

INSERT INTO sys_menu VALUES (1713, '申报规则', 1700, 3, 'applyRule', 'rpm/apply/rule/index', '', 1, 0, 'C', '0', '0', 'rpm:rule:list', 'guide', 103, 1, sysdate(), NULL, NULL, '申报校验规则维护');
INSERT INTO sys_menu VALUES (1714, '申报规则查询', 1713, 1, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:rule:query', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1715, '申报规则新增', 1713, 2, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:rule:add', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1716, '申报规则修改', 1713, 3, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:rule:edit', '#', 103, 1, sysdate(), NULL, NULL, '');
INSERT INTO sys_menu VALUES (1717, '申报规则删除', 1713, 4, '#', '', '', 1, 0, 'F', '0', '0', 'rpm:rule:remove', '#', 103, 1, sysdate(), NULL, NULL, '');
