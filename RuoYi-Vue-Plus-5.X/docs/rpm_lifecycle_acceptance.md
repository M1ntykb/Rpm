# RPM 项目全生命周期验收（超级管理员）

本文档与代码库 `ruoyi-rpm`、`plus-ui-ts` 对齐，用于**可重复**的联调验收。菜单名称以「系统管理 → 菜单管理」实际配置为准；下列「前端页面」为源码路径，便于检索。

**推荐经费操作顺序（减少迷路）**

1. 立项前/锁定前：申报经费预算 → `plus-ui-ts/src/views/rpm/project/budget/index.vue`（接口 `/rpm/project/applyBudget/*`）。
2. 在研：科研经费主表/明细 → `budget/index.vue`、`budget/item/index.vue`（`/rpm/project/budget/*`、`/rpm/project/budget/item/*`）。
3. 在研：预算执行流水 → `budgetExecution/index.vue`（`/rpm/project/budgetExecution/*`）。
4. 看板/按月归集/导出 → `budgetManage/index.vue`（`/rpm/project/budgetManage/*`）。

---

## 1. 阶段—能力—接口—权限—预期状态（总表）

| 阶段 | 能力 | 关键 HTTP 接口（节选） | 主要权限标识 | 预期业务状态（示例） |
|------|------|------------------------|--------------|------------------------|
| 立项准备 | 申报计划/规则维护 | `GET/POST/PUT /rpm/apply/plan/*`、`/rpm/apply/rule/*` | `rpm:plan:*`、`rpm:rule:*` | 计划已发布、规则有效 |
| 草稿 | 新建/编辑项目 | `POST/PUT /rpm/project` | `rpm:project:add/edit` | `apply_status=0`，`project_status` 多为 `PREPARING` |
| 预申报 | 提交预申报 | `PUT /rpm/project/submit/pre/{id}` | `rpm:project:submitPre` | `apply_status=1` |
| 正式申报 | 提交正式申报 | `PUT /rpm/project/submit/formal/{id}` | `rpm:project:submitFormal` | `apply_status=2`，`project_status=APPROVING`（起流失败时可无 `flow_instance_id`） |
| 立项审批 | 审批管理（手工） | `GET /rpm/approval/manage/list`、`PUT /rpm/approval/manage/approve` | `rpm:approval:*` | 通过后 `project_status` 进入在研等；VO 含 `formalApprovalChannel` |
| 立项审批 | 工作流待办 | `GET /workflow/task/pageByTaskWait`、`POST /workflow/task/completeTask` | `workflow:task:list/approve` | 流程办结与业务回写一致 |
| 在研 | 申报预算读/写 | `GET/PUT /rpm/project/applyBudget/*` | `rpm:project:query/edit` | 正式申报锁定后申报预算只读 |
| 在研 | 科研经费主表/明细 | `/rpm/project/budget/*`、`/rpm/project/budget/item/*` | `rpm:budget:*`、`rpm:budgetItem:*` | 与项目绑定 |
| 在研 | 预算执行 | `/rpm/project/budgetExecution/*` | `rpm:budgetExec:*` | 执行累计 ≤ 总预算（结题时强校验） |
| 在研 | 经费管理看板 | `/rpm/project/budgetManage/dashboard/*`、导出 | `rpm:budgetManage:query`、`rpm:budget:export` | 只读分析 |
| 在研 | 里程碑 | `/rpm/project/milestone/*` | `rpm:milestone:*` | 至少一条；结题需全部完成 + `FINAL_CLOSURE` 类型已完成 |
| 在研 | 过程填报（月度/阶段） | `/rpm/project/periodRecord/*` | `rpm:periodRecord:*` | **仅 `IN_PROGRESS`** 可查可写 |
| 在研 | 成果登记 | `/rpm/project/achievement/*` | `rpm:achievement:*` | 结题前至少一条成果 |
| 在研 | 项目材料 | `/rpm/project/file/*` | `rpm:projectFile:*` | 结题前材料类型 `ACCEPT_MATERIAL_LIST`、`TECH_NOVELTY_SEARCH` 各 ≥1 附件 |
| 在研 | 字段变更申请 | `/rpm/project/changeRequest/*` | `rpm:changeReq:*` | 与快照/流程一致 |
| 在研 | 状态变更申请 | `/rpm/project/statusRequest/*` | `rpm:statusReq:*` | 与 `RpmProjectStatusRequestTransitionRules` 一致 |
| 收尾 | 结题申请（完结） | `PUT /rpm/project/submit/complete/{id}` | `rpm:project:submitClosure` | `project_status=COMPLETED` |
| 只读 | 结题归档信息 | `GET /rpm/project/closure/{id}` | `rpm:project:query` | 详情页展示 |
| 只读 | 过程追溯 | `GET /rpm/project/{id}/processTrace/list` | `rpm:project:query` | 与留痕一致 |

**超管（`admin`）特有**：`POST /workflow/task/completeTask` 与 `PUT /rpm/approval/manage/approve` 在「已关联流程实例」时，非超管通常走待办；超管可按系统提示兜底（见审批管理、办理页文案）。

**`CLOSED` / `ARCHIVED`**：多由状态变更审批/规则驱动，不在单次 `submitComplete` 内强制；验收时若需验证，请单独走状态变更流程并核对 `rpm_project_status_log`。

---

## 2. 环境与权限自检（可自动化）

### 2.1 HTTP + 流程发布（本机）

```powershell
cd RuoYi-Vue-Plus-5.X
$env:RPM_MYSQL_PWD = '<你的主库密码>'
.\script\shell\rpm_quick_selftest.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x'
```

预期：`/auth/code` 返回 200；`flow_definition` 中 `rpm_project_approval`、`rpm_project_status_request` 等 `is_publish=1`（以库为准）。

### 2.2 主库菜单与权限（只读 SQL）

在 MySQL 客户端执行（勿把密码写入仓库）：

- `script/sql/_verify_rpm_patches.sql`（结题按钮等补丁校验）
- `script/sql/rpm_inspection_main.sql`（整库巡检，含流程与菜单权限样本）

关注：`rpm:project:submitClosure`、`workflow:task:list/approve`、`rpm:approval:*` 等是否在 `sys_menu` 中且已绑定角色。

---

## 3. 超级管理员手工验收步骤（建议顺序）

1. 使用 **`admin`** 登录；确认「科研管理」下菜单齐全（无菜单则先执行脚本补丁）。
2. **新建项目** → 保存为草稿 → **预申报** → **正式申报**。
3. **立项通过**：二选一或组合验证  
   - **审批管理**：`formalApprovalChannel=APPROVAL_PAGE` 时直接审批；`FLOW_CENTER` 时到 **我的待办** 办理 `rpm_project_approval`。  
4. 确认项目 **`IN_PROGRESS`** 后依次：申报预算（若仍开放）→ **科研经费** → **预算执行** → **经费管理看板**（抽查导出）。
5. **里程碑**：新增多条并完成；**至少一条类型为结题类（`FINAL_CLOSURE`）且状态已完成**。
6. **成果登记**：至少一条。
7. **项目材料**：上传结题要求的文档类型（见后端 `CLOSURE_REQUIRED_DOC_TYPE_CODES`）。
8. **结题申请**：`PUT /rpm/project/submit/complete/{id}` 或页面按钮；成功后 **`project_status=COMPLETED`**，在研写操作应拒绝。
9. 抽查：**过程追溯**、**字段/状态变更**（可选）、**结题归档信息**只读。

---

## 4. 验收执行记录（可复制到 Excel）

| 步骤 | 操作 | 预期 | 结果 | 备注（HTTP/日志/SQL） |
|------|------|------|------|------------------------|
| 1 | 登录 admin | 成功 | | |
| 2 | 新建→预申报→正式申报 | 状态与留痕正确 | | |
| 3 | 立项审批 | 在研 | | |
| 4 | 经费链路 | 可保存/查询 | | |
| 5 | 里程碑+FINAL_CLOSURE | 完成态 | | |
| 6 | 成果 | 非空 | | |
| 7 | 结题材料 | 齐全 | | |
| 8 | 结题申请 | COMPLETED | | |

---

## 5. 已知风险（验收中重点看）

| 风险 | 处理建议 |
|------|----------|
| 双路径（待办 vs 审批管理） | 按 `formalApprovalChannel` 与角色分别测 |
| 菜单未导入 | 执行 `script/sql` 下相关 `*_menu_patch.sql` 与 `rpm_role_permission_bind_patch.sql` |
| 从库无数据 | 业务表在 `slave` 数据源，确认 `application-dev.yml` 与库一致 |

---

## 6. 缺陷 backlog（初稿 P0 / P1 / P2）

> 以下为基于架构与文档的**静态**清单；请在第 4 节「验收执行记录」中记录实际缺陷后，将 P0 改为真实阻塞项。

| 优先级 | 项 | 说明 |
|--------|------|------|
| P0 | 权限/菜单缺失 | 表现为 403 或菜单不可见；按第 2.2 节 SQL 补齐 |
| P0 | 流程未发布 | `flow_definition.is_publish=0` 导致待办/起流异常 |
| P1 | 经费入口多、易混淆 | 产品：在项目管理或工作台增加「推荐路径」文案/链接（仅前端） |
| P1 | 双路径与角色差异 | 文档与培训；必要时在 UI 上强化 `formalApprovalChannel` 提示 |
| P2 | 接口级回归脚本 | 使用登录后 `Authorization` 调用 `GET /rpm/project/list` 等；token 不入库 |

---

## 7. 修订记录

| 日期 | 说明 |
|------|------|
| 2026-04-17 | 首版：全生命周期验收表、环境自检、手工步骤、backlog 初稿 |
