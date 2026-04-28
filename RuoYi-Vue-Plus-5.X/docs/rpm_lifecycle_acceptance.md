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

### 2.1.1 P0 一键门禁（推荐）

```powershell
cd RuoYi-Vue-Plus-5.X
$env:RPM_MYSQL_PWD = '<你的主库密码>'
.\script\shell\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project'
```

预期：脚本 `exit 0`。若 `exit 1`，按输出定位 `HTTP`、流程发布、主库权限补丁核验或从库健康项失败原因。

**可选：阶段一角色门禁（与 P0 同条命令）**：主库已跑 `rpm_phase1_smoke_test_users_seed.sql`、环境变量已设 `RPM_MYSQL_PWD`、且 **不要** 与 `-SkipMysql` 同用时，可在上述命令末尾加 **`-Phase1RoleGate`**，使自检叠加 `-RoleSmoke` 与 `-RoleHttpSmoke`（依赖与「2.3 阶段一角色冒烟」一致）。失败时先查：密码为空、种子未执行、或 dev 接口加密/验证码未关闭。

### 2.2 主库菜单与权限（只读 SQL）

在 MySQL 客户端执行（勿把密码写入仓库）：

- `script/sql/_verify_rpm_patches.sql`（结题按钮等补丁校验）
- `script/sql/rpm_inspection_main.sql`（整库巡检，含流程与菜单权限样本）

关注：`rpm:project:submitClosure`、`workflow:task:list/approve`、`rpm:approval:*` 等是否在 `sys_menu` 中且已绑定角色。

### 2.2.1 主库门禁增强（`gate_*` 机读结果）

`rpm_inspection_main.sql` 已内置 `gate_*` 行，统一输出三类 PASS/FAIL：

- `gate_flow_publish_count`：三条科研流程是否都存在已发布版本
- `gate_user_task_form_path`：非开始/结束节点是否都配置了 `form_path`
- `gate_workflow_perms_exist`：`workflow:task:list/approve/monitor/start` 是否齐全

可直接执行：

```powershell
cd RuoYi-Vue-Plus-5.X
$env:RPM_MYSQL_PWD = '<你的主库密码>'
.\script\shell\rpm_quick_selftest.ps1 -SkipHttp -MysqlDb 'ry_vue_5.x' -Strict -MainInspection
```

判定建议：

- 任一 `gate_* = FAIL`：按脚本明细先修主库流程定义/节点配置/菜单权限；
- 全部 `PASS` 才允许进入阶段二联调。

### 2.3 阶段一角色冒烟（B1~B4，主库门禁）

三类科研角色 `rpm_specialist` / `rpm_manager` / `rpm_admin` 的「我的任务」菜单与 `workflow:task:approve`、`rpm:approval:*` 绑定是否符合阶段一预期，可用：

```powershell
cd RuoYi-Vue-Plus-5.X
$env:RPM_MYSQL_PWD = '<你的主库密码>'
.\script\shell\rpm_quick_selftest.ps1 -SkipHttp -MysqlDb 'ry_vue_5.x' -Strict -RoleSmoke
```

或直接执行只读 SQL：`script/sql/rpm_inspection_phase1_role_smoke.sql`。若 B1 失败，可在主库执行一次幂等补丁 `script/sql/rpm_phase1_role_smoke_menu_patch.sql`（详见 `docs/rpm_session_handoff.md` 中 B 节说明）。

**HTTP 侧（三测试账号）**：主库执行 `script/sql/rpm_phase1_smoke_test_users_seed.sql` 后，在同一终端可跑 `.\script\shell\rpm_phase1_role_http_smoke.ps1`，或与自检合并：`.\script\shell\rpm_quick_selftest.ps1 -BaseUrl 'http://127.0.0.1:8080' -RoleHttpSmoke`（依赖 dev 关闭接口加解密与验证码，见 `application-dev.yml`）。

> 若环境中 `rpm_*_t` 账号重复或 `rpm_research_project` 缺 `sys_role_dept` 导致 HTTP 冒烟失败，先执行：`script/sql/rpm_phase1_http_smoke_env_fix_patch.sql`（按脚本注释分别在主库/从库执行），再通过环境变量切换到 `rpm_*_u1` 账号复测。

### 2.4 P0 执行前复制检查表（顺序）

| # | 检查项 | 说明 |
|---|--------|------|
| 1 | 工作目录 | `cd` 到仓库根目录 `RuoYi-Vue-Plus-5.X`（与 `script\shell` 相对路径一致） |
| 2 | 后端 | `ruoyi-admin` 已启动；`BaseUrl` 与端口一致 |
| 3 | `mysql` CLI | 已加入 PATH，可连主库与从库 |
| 4 | `$env:RPM_MYSQL_PWD` | 主库密码仅通过该环境变量注入（勿写入命令行历史或仓库） |
| 5 | `-MysqlDb` / `-SlaveDb` | 通常 `ry_vue_5.x` + `rpm_research_project`（按本机实际库名） |
| 6 | 阶段一 HTTP（可选） | 主库已 `SOURCE rpm_phase1_smoke_test_users_seed.sql`；dev 明文登录与验证码策略与脚本一致 |
| 7 | `-Phase1RoleGate` | 与 `-SkipMysql` **不可**同用；且必须已设 `RPM_MYSQL_PWD` |

**`rpm_p0_guard.ps1` 退出码 `exit 1` 常见原因速查**

| 现象摘要 | 优先排查 |
|----------|----------|
| `RPM_MYSQL_PWD is empty` | 当前终端未 `set`/`$env:` 密码 |
| `rpm_quick_selftest strict failed` | 后端未起、端口错、`flow_definition` 未发布、`/auth/code` 非 200 |
| `Main DB inspection` / `patch verify` 失败 | `MysqlDb` 指错库、补丁未执行、SQL 文件路径 |
| `Slave DB health` 失败 | `SlaveDb` 指错库、从库缺表或补丁顺序未跑 |
| `-Phase1RoleGate` 相关 | 种子未灌、B1~B4 SQL 失败、HTTP smoke 账号或 dev 加密配置 |

### 2.5 P0 DryRun（不连网、不连库）

仅打印将执行的子步骤与关键参数，用于核对命令行再真跑：

```powershell
cd RuoYi-Vue-Plus-5.X
.\script\shell\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project' -DryRun
```

预期：`exit 0`，控制台列出 quick selftest 与三条 `mysql source ...` 计划；**不会**调用后端或 MySQL。

---

## 3. 超级管理员手工验收步骤（建议顺序）

1. 使用 **`admin`** 登录；确认「科研管理」下菜单齐全（无菜单则先执行脚本补丁）。工作流与选人器等页面的**角色向手工回归**见 [`docs/rpm_fe_workflow_regression_checklist.md`](rpm_fe_workflow_regression_checklist.md)。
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
| P2 | 接口级回归脚本 | 已提供 `rpm_api_serial_acceptance.ps1` 生命周期查询链路断言；建议在 CI/值班中固定执行 |

---

## 7. 自动化回归记录（脚本验收）

### 7.1 生命周期查询链路脚本

```powershell
cd RuoYi-Vue-Plus-5.X
.\script\shell\rpm_api_serial_acceptance.ps1 -BaseUrl 'http://127.0.0.1:8080'
```

断言覆盖（只读链路）：

1. `GET /auth/code` 可用；
2. `POST /auth/login` 成功并拿到 token；
3. `GET /rpm/project/list` 可返回分页；
4. `GET /rpm/approval/manage/list` 可返回分页；正式申报行可读 `formalApprovalChannel`；
5. `GET /workflow/task/pageByTaskWait` 可返回分页（`pageByAllTaskWait` 无监控权限时给出警告但不中断）；
6. 选取项目后执行 `GET /rpm/project/{id}` 与 `GET /rpm/project/{id}/processTrace/list`。

判定标准：

- `exit 0`：脚本链路断言通过；
- `exit 1`：存在阻塞失败，按日志逐项处理后重跑。

### 7.2 第二轮增强：可选状态流转断言（默认关闭）

> 用于在指定项目上验证「草稿 -> 预申报 -> 驳回回滚到草稿」链路。默认只读；仅在显式开启 `-AllowMutation` 时写入。

读模式（不改业务数据）：

```powershell
.\script\shell\rpm_api_serial_acceptance.ps1 `
  -BaseUrl 'http://127.0.0.1:8080' `
  -EnableTransitionAssert `
  -TransitionProjectId '<项目ID>'
```

写模式（会做 submitPre + 审批驳回回滚）：

```powershell
.\script\shell\rpm_api_serial_acceptance.ps1 `
  -BaseUrl 'http://127.0.0.1:8080' `
  -EnableTransitionAssert `
  -TransitionProjectId '<草稿项目ID>' `
  -AllowMutation
```

写模式约束：

- 仅支持 `apply_status=0` 的草稿项目；
- 脚本会在预申报后调用审批驳回接口执行回滚；
- 若账号缺少审批权限，脚本会失败并退出非 0。

### 7.3 第三轮增强：可选重复提交幂等断言（默认关闭）

> 用于验证 **BE-SVC-05**：状态变更申请与字段变更申请在重复提交时被后端拒绝。该断言会写入申请单，需显式开启 `-AllowMutation`。

```powershell
.\script\shell\rpm_api_serial_acceptance.ps1 `
  -BaseUrl 'http://127.0.0.1:8080' `
  -EnableIdempotentAssert `
  -IdempotentProjectId '<非草稿且非终态项目ID>' `
  -IdempotentToStatus 'SUSPENDED' `
  -AllowMutation
```

断言逻辑：

1. 对 `/rpm/project/statusRequest` 连续提交同一 payload；
2. 对 `/rpm/project/changeRequest` 连续提交同一 payload；
3. 若首提成功，则二提必须被业务拒绝（`code != 200`）；若首提已因“已有待审批”被拒绝，也判定为通过。

约束：

- 项目必须 `apply_status != 0` 且 `project_status` 非 `COMPLETED/CLOSED/ARCHIVED`；
- 建议使用联调专用项目，以免干扰生产审批队列；
- 默认 `startWorkflow=false`，不依赖流程中心即可验证服务层幂等语义。

### 7.4 值班标准命令模板（幂等断言）

**只读模板（推荐日常值班）**：不写业务数据，仅验证生命周期查询链路

```powershell
cd RuoYi-Vue-Plus-5.X
.\script\shell\rpm_api_serial_acceptance.ps1 -BaseUrl 'http://127.0.0.1:8080'
```

**写入模板（联调用）**：执行幂等断言（会写申请单）

```powershell
cd RuoYi-Vue-Plus-5.X
.\script\shell\rpm_api_serial_acceptance.ps1 `
  -BaseUrl 'http://127.0.0.1:8080' `
  -EnableIdempotentAssert `
  -IdempotentProjectId '<非草稿且非终态项目ID>' `
  -IdempotentToStatus 'SUSPENDED' `
  -AllowMutation
```

**使用建议**：

- 先跑只读模板，确认账号、后端与流程中心联通；
- 再跑写入模板，且仅在联调库或专用项目执行；
- 如需完整覆盖，可叠加第 7.2 节状态流转断言（`-EnableTransitionAssert`）。
- 脚本末尾会打印 `duty digest`（`checks_passed` / `checks_failed` / `fail_type_*`），值班登记可直接引用该摘要块。

`fail_type_*` 建议口径：

- `HTTP_AUTH`：认证或基础连通异常（登录、网关、网络）
- `WORKFLOW`：流程中心接口或权限异常
- `RPM_API`：科研业务接口断言失败
- `TRANSITION`：状态流转/回滚断言失败
- `IDEMPOTENT`：重复提交幂等断言失败
- `OTHER`：未归类异常

---

## 8. 修订记录

| 日期 | 说明 |
|------|------|
| 2026-04-17 | 首版：全生命周期验收表、环境自检、手工步骤、backlog 初稿 |
| 2026-04-20 | 新增 P0 一键门禁与自动化回归脚本执行说明；更新 P2 backlog 状态 |
| 2026-04-20 | 第二轮：接口回归脚本新增可选状态流转断言（默认只读，写模式可回滚） |
| 2026-04-23 | 阶段一角色冒烟：`rpm_inspection_phase1_role_smoke.sql`、`rpm_quick_selftest -RoleSmoke`、菜单补丁与种子/bind 脚本补 11629 |
| 2026-04-23 | 阶段一三角色 HTTP：`rpm_phase1_smoke_test_users_seed.sql`、`rpm_phase1_role_http_smoke.ps1`、`rpm_quick_selftest -RoleHttpSmoke` |
| 2026-04-26 | P0：复制检查表、`exit 1` 速查、`-DryRun`；前端手工清单 `rpm_fe_workflow_regression_checklist.md`；CI `.github/workflows/rpm-p0-guard.yml`（PR DryRun + 可选 workflow_dispatch 完整门禁） |
| 2026-04-26 | API 脚本新增 `-EnableIdempotentAssert` / `-IdempotentProjectId`，覆盖 BE-SVC-05 重复提交断言（状态变更 + 字段变更） |
| 2026-04-28 | 阶段一主库门禁新增 `gate_*` 机读项；`rpm_quick_selftest.ps1` 支持 `-MainInspection` 并在 `-Strict` 下作为阻断条件 |
| 2026-04-28 | 新增 `rpm_phase1_http_smoke_env_fix_patch.sql`：修复 HTTP 冒烟账号重复与从库 `sys_role_dept` 缺失问题 |
