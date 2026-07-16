-- =============================================================================
-- RPM 工作流阶段 C 止血补丁（主库）
-- 适用范围：本机 ry_vue_5.x / 远程 base_hk_project_v2
-- 不删任何流程定义；仅恢复软删 + 补 form_path + 修正展示名
--
-- 回滚要点（见同目录 rpm_workflow_phase_c_hotfix_rollback.sql）：
--   1) 归集流 del_flag 可按备份恢复为 1（仅当本补丁前远程为软删时）
--   2) form_path 清空回 NULL（仅本补丁写入的节点）
--   3) flow_name 恢复改前值（执行前请保留备份）
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 1) 远程归集流恢复：definition + node + skip（本机若已是 0 则影响 0 行）
--    目标 id：2041050000000000001
-- -----------------------------------------------------------------------------
UPDATE flow_definition
SET del_flag = '0',
    update_time = NOW()
WHERE id = 2041050000000000001
  AND flow_code = 'rpm_collection_submit'
  AND IFNULL(del_flag, '0') = '1';

UPDATE flow_node
SET del_flag = '0',
    update_time = NOW()
WHERE definition_id = 2041050000000000001
  AND IFNULL(del_flag, '0') = '1';

UPDATE flow_skip
SET del_flag = '0',
    update_time = NOW()
WHERE definition_id = 2041050000000000001
  AND IFNULL(del_flag, '0') = '1';

-- -----------------------------------------------------------------------------
-- 2) 用户任务补 form_path（仅 node_type=1 且为空）
-- -----------------------------------------------------------------------------
UPDATE flow_node n
    INNER JOIN flow_definition d ON n.definition_id = d.id
SET n.form_path = '/workflow/rpmFlow/handle/index',
    n.update_time = NOW()
WHERE IFNULL(d.del_flag, '0') = '0'
  AND IFNULL(n.del_flag, '0') = '0'
  AND d.flow_code IN (
        'rpm_project_acceptance',
        'rpm_project_terminate',
        'rpm_collection_submit'
      )
  AND n.node_type = 1
  AND (n.form_path IS NULL OR TRIM(n.form_path) = '');

-- -----------------------------------------------------------------------------
-- 3) 展示名修正（不改拓扑；乱码/英文 code 名 → 中文）
-- -----------------------------------------------------------------------------
UPDATE flow_definition
SET flow_name = '科研项目归集报批',
    update_time = NOW()
WHERE flow_code = 'rpm_collection_submit'
  AND IFNULL(del_flag, '0') = '0'
  AND (
        flow_name IS NULL
        OR flow_name = ''
        OR flow_name = 'rpm_collection_submit'
        OR flow_name LIKE '%?%'
        OR HEX(flow_name) = '3F3F3F3F3F3F3F3F3F3F3F3F'
      );

UPDATE flow_definition
SET flow_name = '科研项目终止申请',
    update_time = NOW()
WHERE flow_code = 'rpm_project_terminate'
  AND IFNULL(del_flag, '0') = '0'
  AND (
        flow_name IS NULL
        OR flow_name = ''
        OR flow_name = 'rpm_project_terminate'
      );

-- 节点英文名 → 中文（仅终止/归集种子里的 ASCII 名）
UPDATE flow_node n
    INNER JOIN flow_definition d ON n.definition_id = d.id
SET n.node_name = CASE n.node_code
                      WHEN 'start' THEN '开始'
                      WHEN 'submit' THEN '申请人提交'
                      WHEN 'admin_approve' THEN '科研管理员审批'
                      WHEN 'end' THEN '结束'
                      ELSE n.node_name
                  END,
    n.update_time = NOW()
WHERE IFNULL(d.del_flag, '0') = '0'
  AND IFNULL(n.del_flag, '0') = '0'
  AND d.flow_code IN ('rpm_collection_submit', 'rpm_project_terminate')
  AND n.node_code IN ('start', 'submit', 'admin_approve', 'end')
  AND n.node_name IN ('start', 'submit', 'admin_approve', 'end');

-- -----------------------------------------------------------------------------
-- 验证（手工执行）：
-- SELECT id, flow_code, flow_name, version, is_publish, del_flag
-- FROM flow_definition
-- WHERE flow_code IN ('rpm_project_acceptance','rpm_project_terminate','rpm_collection_submit');
--
-- SELECT d.flow_code, n.node_code, n.node_type, n.form_path, n.del_flag
-- FROM flow_node n
-- JOIN flow_definition d ON d.id = n.definition_id
-- WHERE d.flow_code IN ('rpm_project_acceptance','rpm_project_terminate','rpm_collection_submit')
--   AND n.node_type = 1;
-- =============================================================================
