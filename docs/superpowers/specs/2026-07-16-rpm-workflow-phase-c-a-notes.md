# RPM 工作流阶段 C + A 执行说明

- 日期：2026-07-16
- 状态：已在本机 `ry_vue_5.x` 与远程 `base_hk_project_v2` 执行
- 约束：未 commit / 未 push；密码勿写入公开文档

## C 止血

脚本：`docs/superpowers/sql/rpm_workflow_phase_c_hotfix.sql`  
执行：`python docs/superpowers/sql/apply_rpm_workflow_phase_c.py --apply`  
备份：`docs/superpowers/sql/_phase_c_backups/`

## A 升版拓扑

脚本：`docs/superpowers/sql/rpm_warm_flow_v2_topology_seed.sql`（与 `script/sql/` 同内容）  
执行：`python docs/superpowers/sql/generate_rpm_warm_flow_v2.py --apply`

详见 `RuoYi-Vue-Plus-5.X/docs/rpm_session_handoff5.md` §9。
