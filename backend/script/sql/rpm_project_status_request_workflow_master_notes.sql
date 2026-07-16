-- 主库（ry_vue_5.x / base_hk_project_v2）：项目状态变更 — warm-flow 定义说明（非可执行数据补丁）
-- 工作流表：flow_definition / flow_node / flow_skip 等，通常通过「流程设计器」发布；手工 INSERT 易错，这里只列约定。
--
-- 【必填】流程编码（flow_code）必须与代码一致：
--   rpm_project_status_request
--
-- 【业务主键】启动流程时 StartProcessDTO.businessId = 申请主键 request_id 的字符串（见 RpmProjectStatusRequestServiceImpl#startStatusRequestFlow）。
--
-- 【推荐节点拓扑】（与 leave 类似，单级审批即可跑通骨架）：
--   start → submit（申请人提交，首环节可 autoSubmit 或办理人即提交人）→ admin_approve（中间节点，办理人策略：角色/用户含科研管理员 rpm_admin）→ end
--   驳回线：admin_approve --REJECT--> submit
--
-- 【监听器】ruoyi-rpm：RpmProjectStatusRequestWorkflowHandler
--   - ProcessEvent.status = finish  → IRpmProjectService.applyApprovedProjectStatusChange + request_status=APPROVED
--   - back / cancel / invalid / termination → request_status=REJECTED
--
-- 发布后若多租户启用 syncDef，请对新租户执行同步或复制定义到对应 tenant_id。
-- 权限：现有菜单 rpm:statusReq:* 管业务接口；待办任务依赖流程节点办理人配置（如 roleIds 选科研管理员角色 ID）。

SELECT 'rpm_project_status_request workflow: deploy via FlwDefinition UI; flow_code fixed as above' AS hint;
