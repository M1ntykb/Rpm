-- ============================================================================================
-- 从库 rpm_research_project：表结构已存在时的「列与附属表」幂等补丁 — 建议执行顺序
-- 说明：请在 mysql 客户端中 USE 本库后依次 SOURCE 下列文件（路径按实际部署调整）
--       均为 INFORMATION_SCHEMA 判断后可重复执行；勿将本段当作可执行 SQL
-- ============================================================================================
--
-- 1. rpm_project_form_fields_patch.sql          — rpm_project 申报扩展字段
-- 2. rpm_project_member_decl_fields_patch.sql   — rpm_project_member 申报成员字段
-- 3. rpm_project_approval_opinion_patch.sql     — rpm_project_approval 意见列
-- 4. rpm_project_status_request_flow_instance_patch.sql — rpm_project_status_request.flow_instance_id
-- 5. rpm_project_period_remind_log_module.sql   — 提醒幂等日志表（CREATE IF NOT EXISTS）
-- 6. rpm_milestone_progress_tracking_slave.sql  — rpm_project_milestone 扩展列（若列已存在会报错，可忽略或先查列）
-- 7. rpm_project_file_module.sql 仅第 9–60 行 — doc_type + project_file 表与默认类型种子（首次部署）
-- 8. rpm_project_doc_type_design_supplement_patch.sql — 仅当 7 未包含三类新类型时补 INSERT IGNORE
--
-- 「表完整性」核对：与当前 ruoyi-rpm 实体 + 预留表共 24 张（见 docs/rpm_session_handoff.md）
-- 主库菜单 / 工作流 / 角色绑定建议顺序见同目录 rpm_main_safe_bootstrap_order.sql
-- ============================================================================================

SELECT 'rpm_slave_safe_patches_order.sql is documentation only; use SOURCE on files listed above.' AS hint;
