-- =============================================================================
-- 科研流程：为「用户任务节点」批量补齐统一办理页 form_path（可选，执行前请备份主库）
-- 前端路径：/workflow/rpmFlow/handle/index
-- 仅更新：指定 flow_code、中间节点(node_type=1)、且当前 form_path 为空的节点
-- =============================================================================

UPDATE flow_node n
    INNER JOIN flow_definition d ON n.definition_id = d.id
SET n.form_path = '/workflow/rpmFlow/handle/index'
WHERE IFNULL(d.del_flag, '0') = '0'
  AND IFNULL(n.del_flag, '0') = '0'
  AND d.flow_code IN (
        'rpm_project_approval',
        'rpm_project_status_request',
        'rpm_project_change',
        'rpm_project_acceptance',
        'rpm_project_terminate',
        'rpm_collection_submit',
        'rpm_project_pre_apply',
        'rpm_project_closure',
        'rpm_project_upgrade'
      )
  AND n.node_type = 1
  AND (n.form_path IS NULL OR TRIM(n.form_path) = '');

-- 验证（可选）：
-- SELECT d.flow_code, n.node_code, n.node_name, n.form_path
-- FROM flow_node n
-- INNER JOIN flow_definition d ON n.definition_id = d.id
-- WHERE d.flow_code LIKE 'rpm_%'
--   AND IFNULL(n.del_flag, '0') = '0';
