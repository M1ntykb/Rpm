-- =============================================================================
-- 阶段 C 止血补丁回滚（谨慎）
-- 执行前请对照执行前备份；默认不自动把归集流再软删（除非你确认当时远程就是软删）
-- =============================================================================

-- 1) 清空本补丁写入的 form_path（验收/终止/归集 用户任务）
UPDATE flow_node n
    INNER JOIN flow_definition d ON n.definition_id = d.id
SET n.form_path = NULL,
    n.update_time = NOW()
WHERE d.flow_code IN (
        'rpm_project_acceptance',
        'rpm_project_terminate',
        'rpm_collection_submit'
      )
  AND n.node_type = 1
  AND n.form_path = '/workflow/rpmFlow/handle/index';

-- 2) 名称回滚到「改前快照」占位（请按备份改具体值后再执行）
-- UPDATE flow_definition SET flow_name = '????????????' WHERE id = 2041050000000000001;
-- UPDATE flow_definition SET flow_name = 'rpm_project_terminate' WHERE id = 2041060000000000001;

-- 3) 仅当需要恢复「远程归集软删」状态时取消注释：
-- UPDATE flow_definition SET del_flag='1', update_time=NOW() WHERE id=2041050000000000001;
-- UPDATE flow_node SET del_flag='1', update_time=NOW() WHERE definition_id=2041050000000000001;
-- UPDATE flow_skip SET del_flag='1', update_time=NOW() WHERE definition_id=2041050000000000001;
