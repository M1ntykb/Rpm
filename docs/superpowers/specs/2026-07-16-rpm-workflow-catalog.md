# RPM 科研 Warm-Flow 流程目录（9 条）

- 日期：2026-07-16
- 引擎：Warm-Flow 1.8.4（主库 `flow_*`）
- 办理页：`/workflow/rpmFlow/handle/index`
- 统一拓扑（v2 / 新流 v1）：

```
start → submit → skip_leader_gw
  ├─ skipDeptLeader=0 → dept_leader → admin_approve → end
  └─ skipDeptLeader=1 → admin_approve → end
REJECT: dept_leader / admin_approve → submit
```

| 属性 | 值 |
|------|-----|
| model | CLASSICS |
| ext | `{"autoPass":false}` |
| dept_leader | `#{@spelRuleComponent.selectDeptLeaderById(#undertakingDeptId)}` |
| admin_approve | `role:2003` |
| 起流变量 | `undertakingDeptId`, `skipDeptLeader`（`'0'|'1'`） |

---

## 1. rpm_project_pre_apply — 预申报审批

| 项 | 内容 |
|----|------|
| 业务表 | `rpm_project`（`businessId=projectId`） |
| 起流 | `RpmProjectServiceImpl.submitPreApply` |
| Handler | `RpmProjectPreApplyWorkflowHandler` |
| 通过 | `apply_status` 保持预申报；生成 `project_no`（若空）；写 `rpm_project_approval(PRE_APPLY,PASS)`；清空 `flow_instance_id` |
| 驳回 | `apply_status→草稿`；写 REJECT 审批记录；清空实例 |
| 种子 ID | `2042070000000000001` |

## 2. rpm_project_approval — 正式立项审批

| 项 | 内容 |
|----|------|
| 业务表 | `rpm_project` |
| 起流 | `submitFormalApply` → `startProjectApprovalFlow` |
| Handler | `RpmProjectServiceImpl.handleProjectApprovalEvent` |
| 通过 | `project_status→IN_PROGRESS` |
| 驳回 | 回预申报 + PREPARING |
| 种子 | v2 `2042010000000000001` |

## 3. rpm_project_status_request — 状态变更

| 项 | 内容 |
|----|------|
| 业务表 | `rpm_project_status_request` |
| 起流 | `RpmProjectStatusRequestServiceImpl` |
| Handler | `RpmProjectStatusRequestWorkflowHandler` |
| 种子 | v2 `2042020000000000001` |

## 4. rpm_project_change — 字段变更

| 项 | 内容 |
|----|------|
| 业务表 | `rpm_project_change` |
| Handler | `RpmProjectChangeWorkflowHandler` |
| 种子 | v2 `2042030000000000001` |

## 5. rpm_project_acceptance — 验收评审

| 项 | 内容 |
|----|------|
| 业务表 | `rpm_project_acceptance` |
| Handler | `RpmProjectAcceptanceWorkflowHandler` |
| 说明 | 结题门禁要求至少一条 APPROVED |
| 种子 | v2 `2042040000000000001` |

## 6. rpm_collection_submit — 归集报批

| 项 | 内容 |
|----|------|
| 业务表 | `rpm_project_change`（`change_kind=COLLECTION_SUBMIT`） |
| Handler | `RpmCollectionSubmitWorkflowHandler` |
| 种子 | v2 `2042050000000000001` |

## 7. rpm_project_terminate — 终止申请

| 项 | 内容 |
|----|------|
| 业务表 | `rpm_project_terminate` |
| Handler | `RpmProjectTerminateWorkflowHandler` |
| 种子 | v2 `2042060000000000001` |

## 8. rpm_project_closure — 结题完结审批

| 项 | 内容 |
|----|------|
| 业务表 | `rpm_project_closure_request`（`businessId=requestId`） |
| 起流 | `RpmProjectServiceImpl.submitComplete`（门禁后） |
| Handler | `RpmProjectClosureWorkflowHandler` → `IRpmProjectClosureRequestService.finishByWorkflow` |
| 提交后 | 项目 `CLOSING` |
| 通过 | 项目 `COMPLETED` |
| 驳回 | 项目回 `IN_PROGRESS` |
| 种子 ID | `2042080000000000001` |

## 9. rpm_project_upgrade — 升级申报审批

| 项 | 内容 |
|----|------|
| 业务表 | `rpm_project_upgrade`（`businessId=upgradeId`，禁止用 projectId） |
| 起流 | `RpmProjectUpgradeServiceImpl.submit`，失败整单回滚 |
| Handler | `RpmProjectUpgradeWorkflowHandler` |
| 通过 | 原地更新 `rpm_project.project_category`，不改 `project_no` / `apply_status`；写升级历史 |
| 驳回 | 仅回写 `upgrade_status=REJECTED`，不改类别 |
| 拓扑 | 与立项 v2 同构：申请人 → 组织负责人 → `role:2003` |
| 种子 ID | `2042090000000000001` |
| form_path | `/workflow/rpmFlow/handle/index` |

---

## SQL / 脚本

| 文件 | 用途 |
|------|------|
| `backend/script/sql/rpm_warm_flow_pre_apply_closure_seed.sql` | 预申报/结题流程定义 |
| `docs/superpowers/sql/generate_rpm_warm_flow_pre_apply_closure.py` | 生成+双库 apply |
| `backend/script/sql/rpm_project_closure_request_slave.sql` | 从库结题申请表 |
| `backend/script/sql/rpm_dict_closing_project_status.sql` | 主库字典 CLOSING |
| `backend/script/sql/rpm_warm_flow_upgrade_seed.sql` | 升级申报流程定义 |
| `backend/script/sql/rpm_warm_flow_v2_topology_seed.sql` | 既有六条 v2 |
| `backend/script/sql/rpm_workflow_definition_view_bind.sql` | 全员只读：流程定义图 + 进度图入口 |

## 本轮不做

分管/院领导第三级、出国分支、会签并签、预算/里程碑/进展独立审批流。  
队长 / 党委书记角色与节点：**暂不加**。

## 科技创新工作委员会（角色脚手架，未入拓扑）

| 项 | 内容 |
|----|------|
| 组织 | `科技创新工作委员会`（`dept_id=2077582398139064322`） |
| 角色 | `rpm_committee_member`（2004）、`rpm_committee_director`（2005） |
| 演示账号 | `rpm_committee_member` / `rpm_committee_director`（密码同三角色演示约定） |
| 流程绑定预留 | 节点 `permission_flag` 可用 `role:2004` / `role:2005` |
| 种子 | `backend/script/sql/rpm_committee_role_org_seed.sql` |
| 说明 | 本阶段**不改**已发布流程拓扑；后续可在管理员审批后增加可选「科技委」节点 |
