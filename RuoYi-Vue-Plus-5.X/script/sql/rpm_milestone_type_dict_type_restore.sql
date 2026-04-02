-- 若仅有 sys_dict_data 而无 sys_dict_type（历史上 206 被规则阶段占用），补 dict_type 行，dict_id 用 207
-- 主库：ry_vue_5.x / base_hk_project_v2 均可执行
INSERT IGNORE INTO sys_dict_type
(dict_id, tenant_id, dict_name, dict_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES
(207, '000000', '里程碑节点类型', 'rpm_milestone_type', 103, 1, sysdate(), NULL, NULL, '科研-里程碑节点类型');
