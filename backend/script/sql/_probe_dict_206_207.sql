SELECT dict_id, dict_type, dict_name FROM sys_dict_type WHERE dict_id IN (206,207) OR dict_type='rpm_milestone_type';
SELECT COUNT(*) AS cnt FROM sys_dict_data WHERE dict_type='rpm_milestone_type';
