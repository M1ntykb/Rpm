SELECT MAX(dict_id) AS mx FROM sys_dict_type;
SELECT dict_id, dict_type FROM sys_dict_type WHERE dict_type IN ('rpm_milestone_type','rpm_rule_apply_stage');
