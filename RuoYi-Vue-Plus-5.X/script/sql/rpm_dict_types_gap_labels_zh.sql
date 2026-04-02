-- Optional: Chinese labels for rpm_dict_types_gap_after_plan_rule.sql (run after gap insert)

UPDATE sys_dict_type SET dict_name = '里程碑状态', remark = '科研-里程碑状态' WHERE dict_type = 'rpm_milestone_status' AND dict_id = 208;
UPDATE sys_dict_type SET dict_name = '成果类型', remark = '科研-成果类型' WHERE dict_type = 'rpm_achv_type' AND dict_id = 209;
UPDATE sys_dict_type SET dict_name = '预算状态', remark = '科研-预算状态' WHERE dict_type = 'rpm_budget_status' AND dict_id = 210;

UPDATE sys_dict_data SET dict_label = '未开始' WHERE dict_code = 20801;
UPDATE sys_dict_data SET dict_label = '进行中' WHERE dict_code = 20802;
UPDATE sys_dict_data SET dict_label = '已完成' WHERE dict_code = 20803;
UPDATE sys_dict_data SET dict_label = '延期' WHERE dict_code = 20804;
UPDATE sys_dict_data SET dict_label = '论文' WHERE dict_code = 20901;
UPDATE sys_dict_data SET dict_label = '专利' WHERE dict_code = 20902;
UPDATE sys_dict_data SET dict_label = '软件著作权' WHERE dict_code = 20903;
UPDATE sys_dict_data SET dict_label = '著作/图书' WHERE dict_code = 20904;
UPDATE sys_dict_data SET dict_label = '获奖' WHERE dict_code = 20905;
UPDATE sys_dict_data SET dict_label = '标准' WHERE dict_code = 20906;
UPDATE sys_dict_data SET dict_label = '其他' WHERE dict_code = 20907;
UPDATE sys_dict_data SET dict_label = '草稿' WHERE dict_code = 21001;
UPDATE sys_dict_data SET dict_label = '已提交' WHERE dict_code = 21002;
UPDATE sys_dict_data SET dict_label = '已锁定' WHERE dict_code = 21003;
UPDATE sys_dict_data SET dict_label = '已作废' WHERE dict_code = 21004;
