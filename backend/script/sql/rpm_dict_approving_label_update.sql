-- 将项目生命周期「APPROVING」字典展示名统一为「待审批」（与审批中心、各模块口径一致）
UPDATE sys_dict_data
SET dict_label = '待审批'
WHERE dict_type = 'rpm_project_status' AND dict_value = 'APPROVING';
