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
| 只读 | 过程记录（时间线） | `GET /rpm/project/{id}/processTrace/list`、`GET /rpm/project/processTrace/list` | `rpm:processRecord:query` | 17 类 `traceType` 聚合展示 |
| 只读 | 过程记录导出 | `POST /rpm/project/{id}/processTrace/export` | `rpm:processRecord:edit`（仅超管） | Excel「事件类型」中文标签 |

**超管（`admin`）特有**：`POST /workflow/task/completeTask` 与 `PUT /rpm/approval/manage/approve` 在「已关联流程实例」时，非超管通常走待办；超管可按系统提示兜底（见审批管理、办理页文案）。

**`CLOSED` / `ARCHIVED`**：多由状态变更审批/规则驱动，不在单次 `submitComplete` 内强制；验收时若需验证，请单独走状态变更流程并核对 `rpm_project_status_log`。

### 1.1 过程记录 traceType（17 种，截至 2026-06-10）

`STATUS_LOG` · `APPROVAL` · `WORKFLOW_TASK` · `STATUS_REQUEST` · `CHANGE_REQUEST` · `TERMINATE_REQUEST` · `ACCEPTANCE_REVIEW` · `BUDGET_REVISION` · `MILESTONE` · `PERIOD_RECORD` · `PROJECT_FILE` · `ACHIEVEMENT` · `BUDGET_EXEC` · `ARCHIVE` · `CLOSURE_APPLY` · `TERMINATE_RESTORE` · `TERMINATE_EFFECT`

菜单（主库）：`1920` 过程记录 / `1921` query / `1922` edit（仅超管）。新环境 SQL：`rpm_project_process_trace_menu_patch.sql`；旧环境升级：`rpm_process_record_menu_patch.sql`。

### 1.2 历史项目归档（补录 / 资料补全）

| 能力 | 关键 HTTP 接口 | 权限 | 预期 |
|------|----------------|------|------|
| 补录草稿列表 | `GET /rpm/projectArchive/list?archiveTab=draft` | `rpm:projectArchive:list` | `entry_source=HISTORICAL` 且 `project_status=HISTORICAL_DRAFT` |
| 新建/编辑草稿 | `POST/PUT /rpm/projectArchive/draft` | `rpm:projectArchive:add/edit` | 可保存成员、正文、结题字段 |
| 附件识别 | `POST /rpm/project/applyForm/parse/{id}` | `rpm:projectArchive:edit` 或 `rpm:project:edit` | 历史草稿/资料补全态可识别 |
| 申报预算 | `PUT /rpm/project/applyBudget/save` | 同上 + 预算写守卫放行 | D17 等明细可 round-trip |
| 确认归档 | `PUT /rpm/projectArchive/confirm/{id}` | `rpm:projectArchive:confirm` | `project_status=ARCHIVED`，写入 `archive_confirm_*` |
| 结题项目补全 | `POST /rpm/projectArchive/supplement/open/{id}` → `PUT .../supplement/save` → `PUT .../confirm/{id}` | `rpm:projectArchive:supplement` | 状态保持 `CLOSED/ARCHIVED` |

**SQL 补丁（首次部署）**：主库 `rpm_historical_archive_menu_patch.sql`；从库 `rpm_historical_archive_patch.sql`。

**前端**：`plus-ui-ts/src/views/rpm/project/historicalArchive/index.vue`；项目管理结题 Tab「补全资料」跳转 `?mode=supplement`。

**冒烟（可选）**：

```powershell
$env:RPM_MYSQL_PWD='123456'
.\script\shell\rpm_applyform_parse_smoke.ps1 -Strict -IncludeHistoricalArchive -SkipMysql
```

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

### 2.1.2 联调验收一键编排（推荐，Epic 合入后）

```powershell
$env:RPM_MYSQL_PWD = '123456'
.\script\shell\rpm_integration_acceptance.ps1
```

含：P0 门禁、**MTWF 租户流程巡检**、API 串行（Quick + 全量）、阶段二 E2E 三件套、在研冒烟（TIME/MSG/BUDVER 全开关）、只读冒烟 490003/490002/490001（含 **TRACE-UI** `WORKFLOW_TASK` 类型分布）。可选 `-IncludeBuild`、`-SkipMtwfValidation`。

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
| 1 | 登录 admin | 成功 | **通过** | 2026-05-19 `rpm_api_serial_acceptance.ps1` 登录 OK |
| 2 | 新建→预申报→正式申报 | 状态与留痕正确 | **通过** | 演示项目 `400001~400003`、`490003`；阶段二 submit 异常脚本覆盖提交规则 |
| 3 | 立项审批 | 在研 | **通过** | `490003`/`400003` 为 `IN_PROGRESS`；§7.5 工作流驳回+撤销 exit 0 |
| 4 | 经费链路 | 可保存/查询 | **通过** | `rpm_inprogress_module_smoke.ps1 -IncludeBudgetItemCrud`：`applyTable` + 叶子 `POST` exit 0 |
| 5 | 里程碑+FINAL_CLOSURE | 完成态 | **通过（种子）** | 结题演示数据见从库；发版前 UI 抽查建议保留 |
| 6 | 成果 | 非空 | **通过** | `490003` achievement list total≥1（冒烟脚本） |
| 7 | 结题材料 | 齐全 | **通过（种子）** | 结题校验逻辑见 `submitComplete`；发版前 UI 上传抽查建议保留 |
| 8 | 结题申请 | COMPLETED | **通过（种子）** | 终态样例 `490002`/`490001`；新发版项目仍建议走一遍 §3 UI |
| 9 | 抽查：过程追溯 / 变更 / 归档只读 | 与留痕一致 | **通过** | `rpm_lifecycle_readonly_smoke.ps1`：`490003`/`490002`/`490001` 均 exit 0；490003 含 `WORKFLOW_TASK=70` |

### 4.1 自动化门禁与阶段二脚本（登记）

| 项 | 预期 | 结果 | 备注 |
|------|------|------|------|
| 主库 `rpm_workflow_task_permission_patch.sql` → `rpm_role_permission_bind_patch.sql` → `rpm_permission_consistency_check.sql` | 一致性 OK、无 MISSING | 通过 | 2026-05-09 本机 `ry_vue_5.x` |
| `script/shell/rpm_p0_guard.ps1` 全量（含 HTTP） | exit 0 | **通过** | 2026-05-22 联调验收复跑；`$env:RPM_MYSQL_PWD` 注入 |
| `script/shell/rpm_p0_guard.ps1 -SkipHttp` | exit 0 | 通过 | 无后端时可用 |
| `rpm_phase2_e2e_submit_http.ps1`（§7.4，S2-E2E-05/06/07） | exit 0 | **通过** | 2026-05-22 联调验收：`490003`；520104/520105/520108 |
| `rpm_phase2_e2e_workflow_http.ps1`（§7.5） | exit 0 | **通过** | 2026-05-22 联调验收：驳回+撤销 exit 0 |
| `rpm_phase2_e2e_change_workflow_http.ps1`（§7.5.1） | exit 0 | **通过** | 2026-05-22 联调验收：字段变更驳回+撤销 exit 0 |
| `mvn -pl ruoyi-admin -am package -DskipTests` | 构建成功 | **通过** | 2026-05-11 代为实跑，与运行中 `ruoyi-admin` 联调脚本口径一致 |
| `rpm_inprogress_module_smoke.ps1` | exit 0 | **通过** | 四账号 × 三列表，`projectId=400003` |
| `rpm_inprogress_module_smoke.ps1 -IncludeBudgetItemCrud` | exit 0 | **通过** | 2026-05-19：`490003` 预算 `applyTable` + 叶子 `POST` |
| `rpm_api_serial_acceptance.ps1 -QuickMode` | exit 0 | **通过** | 2026-05-22 `checks_passed=4` |
| `rpm_api_serial_acceptance.ps1` 全量（无 QuickMode） | exit 0 | **通过** | 2026-05-22 `checks_passed=7` |
| `rpm_inprogress_module_smoke.ps1 -IncludeTimesheetValidation` | exit 0 | **通过** | 2026-05-22：`490003` 人员明细 + `GET timesheet/report` + **520509** |
| `rpm_inprogress_module_smoke.ps1 -IncludeMessageValidation` | exit 0 | **通过** | 2026-05-19：`490003` `GET /rpm/message/channel/status` + `POST periodRemind/test` |
| `rpm_inprogress_module_smoke.ps1` 全量开关（含 timesheet） | exit 0 | **通过** | 2026-05-22：`-IncludeBudgetItemCrud -IncludeBudgetExecutionValidation -IncludeInProgressValidation -IncludeTimesheetValidation`，`projectId=490003` |
| `rpm_lifecycle_readonly_smoke.ps1`（步骤 9 辅助） | exit 0 | **通过** | 2026-05-22：`490003`/`490002`/`490001`（须传 `-ProjectId`） |
| `rpm_inprogress_module_smoke.ps1 -IncludeBudgetVersionValidation` | exit 0 | **通过** | 2026-05-19：`490003` submit/lock/revise + **520240** |
| `rpm_integration_acceptance.ps1` 一键编排 | exit 0 | **通过** | 2026-05-22：**11/11**（含 MTWF + TRACE-UI；490003 `WORKFLOW_TASK=70`） |
| `rpm_mtwf_tenant_flow_smoke.ps1` | exit 0 | **通过** | 2026-05-19：SQL gate_mtwf_* + HTTP 租户 000000 三条 rpm 流程 |
| `mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false` | 通过 | **通过** | 2026-05-22 **127/127**（含 TRACE-UI M1） |
| `plus-ui-ts` `npm run build:prod` | 通过 | **通过** | 2026-05-22 发版前构建验证 exit 0 |
| `rpm_permission_consistency_check.sql` | 无 MISSING | **通过** | 2026-05-19 本机 `ry_vue_5.x` |
| `docs/rpm_p0_runbook.md` | 已入库 | **通过** | 2026-05-19 发版 runbook |
| `.github/workflows/rpm-p0-guard.yml` | PR DryRun + 单测 | **通过** | 2026-05-19 已入库 |
| `rpm_api_serial_acceptance.ps1 -EnableIdempotentAssert ... -AllowMutation`（§7.3） | 二提拒绝 | 未执行 | 仅联调库或专用项目 |
| `rpm_integration_acceptance.ps1` 一键编排 | exit 0 | **通过** | 2026-06-10 本机 **11/11**（含 P0、阶段二 E2E、在研全开关、只读 490003/002/001） |
| `rpm_process_record_smoke.ps1` + `rpm_process_record_role_smoke.ps1` | exit 0 | **通过** | 2026-06-10：490003 234 条；admin 可导出、专员 403 |
| `RpmProjectServiceImplTraceFilterTest` | 14/14 | **通过** | 2026-06-10 |
| `plus-ui-ts` `npm run build:prod` | exit 0 | **通过** | 2026-06-10（修复 `collectionSubmit` API 导入名） |

### 4.2 三角色主路径代码走查登记（C1~C3，2026-07-14）

> 本轮为**代码可达性 + 单测/配置核对**，非浏览器完整手测。浏览器 UI 抽查仍建议发版前补做。

| 代号 | 角色路径 | 结果 | 证据 |
|------|----------|------|------|
| C1 | 专员：草稿→附件识别→预/正式申报入口 | **代码通过** | `project/index.vue` + `useApplyFormParseTask`；dev `async-enabled=true` + 前端 `APPLY_FORM_ASYNC_ENABLED=true` |
| C2 | 负责人：预申报审批管理页 | **代码通过** | `approval/manage/index.vue` + `RpmApprovalManageServiceImpl` 角色矩阵 |
| C3 | 管理员：正式审批（待办/审批页双通道） | **代码通过** | `workflow/rpm/handle` + manage 页；材料页已补 `openFilePreview` |
| 预览 | sandbox / 50MB / token 即焚 / docx HTML fallback | **代码通过** | `FilePreview` sandbox；`OssPreviewTokenService`；`RpmOssContentPreviewProviderTest` 3/3 |
| OCR | 成员 major/学历 fixture | **单测通过** | `RpmApplyFormMemberExtractionTest` + PdfMember 降噪 cap≤10 |

详见 [`docs/rpm_next_work_checklist.md`](rpm_next_work_checklist.md)。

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
| P2 | 接口级回归脚本 | **已落地**：`rpm_integration_acceptance.ps1` + CI `rpm-p0-guard.yml`；值班固定执行 |
| ~~P2~~ | ~~流程时间线聚合页~~ | **已完成**（过程记录模块，17 类 traceType + 导出 + 深链） |

### 6.1 概要设计预留项（须单独立项后再开发，不阻塞发版）

以下与 `docs/rpm_session_handoff.md` 对照，**明确延期**至后续迭代：

| 类别 | 项 | 说明 |
|------|-----|------|
| 外部集成 | 云之家 / 短信 / 移动端 | 概要设计预留 |
| OCR 增强 | 扫描 PDF 稳定识别 8 名成员 | 当前优先 docx；噪声夹具单测已通过 |
| 历史归档 MVP | 编辑页「成果」Tab | 可选后续 |
| 前端重构 | 完整 `ApplyFormCorePanel` 抽取 | 已部分完成 Members/Budget 组件 |
| 体验增强 | 经费入口「推荐路径」文案 | P1 产品项，仅前端 |
| 人事对接 | 负责人与人事主数据对接 | 待接口方案 |
| 多租户专项 | Warm-Flow 按租户发布专项验证 | MTWF 冒烟已覆盖 000000 |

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

### 7.4 阶段二：submit 异常三件套（HTTP，S2-E2E-05 / 06 / 07）

> 对应 `docs/rpm_session_handoff.md`「附录：阶段二最小端到端用例」与「阶段二联调执行顺序建议」第 1 步：不写入成功单据，仅断言**业务失败码与中文提示**与后端 `RpmApprovalErrorMessages` 一致。

**前置**：`ruoyi-admin` 已启动；dev 关闭接口加解密与验证码；库中存在至少一条 **`apply_status=2` 且 `project_status=IN_PROGRESS`** 的项目（或显式传入 `-ProjectId`）。

```powershell
cd RuoYi-Vue-Plus-5.X
.\script\shell\rpm_phase2_e2e_submit_http.ps1 -BaseUrl 'http://127.0.0.1:8080'
```

**无在研项目时（仅验证脚本与登录）**：加 `-AllowSkipIfNoInProgressProject` 可 `exit 0` 跳过三断言；CI 真跑应去掉该开关并保证种子数据。

**核对计划**：`-DryRun` **不发起任何 HTTP**（含登录），仅打印三条断言的预期文案与项目解析规则，用于核对命令行与 CI 脚本嵌入。

### 7.5 阶段二：状态变更工作流（HTTP 写库，S2-E2E-01 / 02 / 03）

> 覆盖 `rpm_project_status_request`：**驳回**（`backProcess`）、**撤销**（`cancelProcessApply`，发起人）、**通过**（`completeTask`）。会真实写从库申请单与主库/流程表，**仅在联调库或专用项目**执行。

**账号（可不固定）**

- `-Username` / `-Password`：发起状态变更（须满足提交人规则：负责人 / 创建人 / `rpm_manager` / `rpm_admin` / 超管）。
- `-TaskUsername` / `-TaskPassword`：**可选**。待办列表 `pageByTaskWait` 按当前登录人 `processed_by` 过滤；若首节点办理人不是提交人，必须指定办理账号及其密码（未传 `-TaskPassword` 时默认与主账号密码相同）。
- **撤销**始终用**提交人** token 调用 `PUT /workflow/instance/cancelProcessApply`（与前端「我发起的」一致）。

**前置**：`apply_status=2` 且 `project_status=IN_PROGRESS`（或 `-ProjectId`）；`rpm_project_status_request` 已发布；首节点办理人能登录并具备 `workflow:task:list` 等（以环境为准）。

**默认场景**：不传开关时执行 **驳回 + 撤销**（不改变项目在研结论）；显式加 **`-Approve`** 才跑通过路径（通过后项目变为 **`SUSPENDED`**，同项目不宜连续跑第二次 `-Approve`，除非先把项目恢复为在研）。

```powershell
cd RuoYi-Vue-Plus-5.X
# 仅驳回 + 撤销（默认）
.\script\shell\rpm_phase2_e2e_workflow_http.ps1 -BaseUrl 'http://127.0.0.1:8080' -Username 'rpm_specialist' -Password '123456' `
  -TaskUsername 'rpm_manager' -TaskPassword '123456'

# 含通过（会将在研项目置为挂起）
.\script\shell\rpm_phase2_e2e_workflow_http.ps1 -BaseUrl 'http://127.0.0.1:8080' -Approve

# 核对参数（零 HTTP）
.\script\shell\rpm_phase2_e2e_workflow_http.ps1 -DryRun
```

可调 `-TaskPollSeconds`（默认 25）等待 `flowInstanceId` 与待办落库。

#### 7.5.1 字段变更 `rpm_project_change`（HTTP 写库）

> 与 §7.5 对称，覆盖 **字段变更** 流程的驳回 / 撤销 / 通过；业务主键为 `changeId`（`cancelProcessApply` 的 `businessId` 传该 id 字符串）。**前置**：主库已发布 `rpm_project_change`（未发布则脚本在「等 flowInstanceId」处失败）；从库项目满足 §7.5 同一在研条件。

- 默认：**驳回 + 撤销**（不写项目字段）。
- **`-Approve`**：将 **`progressPlan`** 更新为带时间戳的唯一标记（用于断言回写）。

```powershell
cd RuoYi-Vue-Plus-5.X
.\script\shell\rpm_phase2_e2e_change_workflow_http.ps1 -BaseUrl 'http://127.0.0.1:8080' `
  -Username 'rpm_specialist' -Password '123456' -TaskUsername 'rpm_manager' -TaskPassword '123456'

.\script\shell\rpm_phase2_e2e_change_workflow_http.ps1 -BaseUrl 'http://127.0.0.1:8080' -Approve
.\script\shell\rpm_phase2_e2e_change_workflow_http.ps1 -DryRun
```

### 7.6 值班标准命令模板（幂等断言）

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

**阶段二 S2-E2E-04（重复提交幂等）**：与 **BE-SVC-05** 一致，使用上述 **`-EnableIdempotentAssert`**（状态变更 + 字段变更各连提两次）；详见第 7.3 节。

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

## 9. 升类闭环 + 开放/合作申报对齐（2026-09-21）

本轮**不做降类**。标准新报仍只允许 C；升类仅 C→B、B→A；通过后 `project_id` / `project_no` 不变。开放/合作 `project_kind` 固定、类别锁定 `O`，**不走升类**。

### 9.1 升类窗口与页面

| 项 | 说明 |
|----|------|
| B→A 窗口 | 从库幂等种子 `PLAN-2026-A-UPG`（`plan_id=300015`），见 `script/sql/rpm_plan_purpose_project_kind_slave_patch.sql` |
| 草稿删除 | `DELETE /rpm/project/upgrade/{id}`，仅 `DRAFT`，权限 `rpm:upgrade:remove`（菜单 2215） |
| 前端 | `plus-ui-ts/src/views/rpm/project/upgrade/index.vue`：合格源为空提示、草稿删除、快照差异表 |

**验收路径（须用专用 C 类在研样本，勿占用演示 `400003`）**

已用专用样本 `490101`（`HKYGS2026-C-UPGE2E`，不走 `400003`）在本机真驳/真过：

| 步骤 | 业务断言 | 数据落点 |
|------|----------|----------|
| 伪造跨级 C→A | `520151` | — |
| 开放/合作走升类 | `520153` | — |
| C→B 提交 → 办理页真驳回 | 项目仍为 C，升类单 `REJECTED`，编号不变 | `2101935573298487297`；办理账号 `rpm_admin`（`admin_approve` 节点权限 `role:2003`） |
| 同项目再 C→B 真通过 | 类别 B，编号不变，`rpm_project_status_log` 有 `field_code=project_category` | `2101942805612371970` |
| 该项目 B→A 真通过（依赖 `PLAN-2026-A-UPG`） | 类别 A，编号仍不变 | `2101943955501785089` |
| 并行第二张升类草稿 | `520150` | — |
| 一键抽验 | `backend/script/shell/rpm_upgrade_special_e2e.py` | 15:40/15:53/15:57 三轮全绿；升类草稿删除 `DELETE /rpm/project/upgrade/{id}` 可用 |

### 9.2 开放/合作申报（复用，不复制）

- 共用工作区：`plus-ui-ts/src/views/rpm/project/components/RpmProjectApplyWorkspace.vue`（列表检索、8 段正文、成员、预算表、OCR）
- 标准申报页 `project/index.vue`、专项申报页 `special/SpecialApplyPage.vue` 均为薄封装
- 专项差异：类别锁定 O、计划 `listPublishedApplyPlans(OPEN_TOPIC|COOP_RD)`、专项 Tab（指南/协议附件 `guideOssIds` / `agreementOssIds`）
- 插入时按申报计划用途锁定 `project_kind`；提交校验开放必填年度+指南名（`520839`）、合作必填单位+方式（`520840`）
- 正式立项编号：`HKYGS{年}-K*` / `HKYGS{年}-H*`

### 9.3 专项管理与共用生命周期

- `SpecialManagePage.vue`：检索 + 在研/结题分态，跳转经费/里程碑/过程记录（按 `projectId`，不复制菜单）
- `ProjectDetailContent.vue`：展示 `openExt` / `coopExt`；`kind !== STANDARD` 继续隐藏升类入口与升类历史
- 查询始终带 `projectKind`；标准列表强制 `STANDARD`，专项项目不得出现在标准申报/项目管理列表

### 9.4 专项 E2E（每条赛道各一条真实项目）

OCR 使用 docx 夹具，不要用草稿 `400001` 的 txt。

已在 490201 / 490202 两条真实在研样本上抽验（`backend/script/shell/rpm_upgrade_special_e2e.py`）：

1. 草稿保存扩展字段 + 33 行预算明细模板 + 成员部门 → `applyBudget` 200
2. 附件识别：接口已挂 `/rpm/project/applyForm/parseTask`；本机 MinIO 500 导致 OCR 上传跳过（详见 9.5）
3. 预申报 → 正式申报 → 审批通过 → 编号 `HKYGS2026-K-E2E` / `HKYGS2026-H-E2E`（历史样本，09-21 前已立项）
4. 不出现在标准申报/项目管理列表 → 标准列表 `projectKind=STANDARD` 按编号查 `total=0`
5. 管理页扩展信息可读（`openExt.guideName` / `coopExt.partnerOrgName`）；经费/里程碑/成果/结题接口按 `projectId` 均可访问；两条样本各新增 1 条里程碑 + 1 条成果并可列表回读
6. 专员看不到他人专项草稿 → `rpm_specialist` 列表无 admin 草稿 `2101945137603452930` / `2101945150152810498`
7. 开放缺 `openYear`/`guideName` → `520839`；合作缺 `partnerOrgName`/`cooperationMode` → `520840`

**SQL（本机）**

```powershell
& F:\Code\mysql\bin\mysql.exe -uroot -p123456 --default-character-set=utf8mb4 rpm_research_project < backend/script/sql/rpm_plan_purpose_project_kind_slave_patch.sql
& F:\Code\mysql\bin\mysql.exe -uroot -p123456 --default-character-set=utf8mb4 ry_vue_5.x < backend/script/sql/rpm_upgrade_special_dict_menu_master_patch.sql
```

**单测**

```powershell
$env:JAVA_HOME='D:\Jdk\graalvm-jdk-21.0.10+8.1'
cd backend
mvn -pl ruoyi-modules/ruoyi-rpm -Pdev test -DskipTests=false "-Dsurefire.failIfNoSpecifiedTests=false" "-Dtest=RpmProjectCategoryPolicyTest,RpmProjectSpecialExtSupportTest,RpmProjectUpgradeServiceImplTest,RpmProjectServiceImplLifecycleValidationTest,RpmWorkflowOutboxWriteBackTest"
```

**2026-09-21 实测**：25 用例全绿。

### 9.5 遗留 / 已知风险

- `GET /rpm/project/upgrade/list` 500 已修复：`RpmProjectUpgradeVo` 补 `@AutoMapper(target = RpmProjectUpgrade.class)` 且 `queryPageList` 先查实体再手动 `toVo`；重启后 E2E `upgrade list code 200 rows 3`。
- **flow_instance.business_id 截断（已修）**：雪花 19 位 + `:rpm_project_pre_apply:1` 超官方 `varchar(40)`，Outbox 起流 4 单 DEAD/FAILED。补丁 `script/sql/rpm_flow_instance_business_id_len_patch.sql`（放宽到 128），本机+远程主库已执行；`POST /rpm/workflow/outbox/{id}/replay` 重放后 4 单全部 SUCCEEDED，死信清零。
- **flow_instance/flow_task/flow_user tenant_id 恒 NULL**：warm-flow 自管 INSERT 不经租户插件补列，而 SELECT 会按租户过滤，导致 Outbox 起的待办在列表查不到；E2E 用 SQL 兜底打租户。根治需给 warm-flow 插入补租户上下文，暂列已知风险。
- ~~本机 MinIO 上传 500~~ 已定位：本机 MinIO（127.0.0.1:9000）未启动，`Connection refused`。**已落地 OSS 故障转移**：`OssClient` 支持 `sys_oss_config.ext1` 的 `failover` 备端 JSON，主端连接失败自动切远端并熔断回探，读操作 404 回源备端。当前主端本机、备端 `172.16.17.102:9994`；本机 MinIO 起停均不影响上传/预览/OCR。OCR docx 真解析已跑通（parseTask SUCCESS；存量 PDF 23 字段）。
- 热更已 `install` 并重启 `DromaraApplication`（16:09）。SnailJob 服务端未起，gRPC `TRANSIENT_FAILURE` 不影响 after-commit Outbox 回写。
- Vite 前端未启动，浏览器目视验收未做；接口级断言已全部通过。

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
| 2026-05-06 | 阶段二：`rpm_phase2_e2e_submit_http.ps1`（S2-E2E-05/06/07）；文档新增 §7.4（submit 异常）；原「值班模板」顺延编号 |
| 2026-05-06 | 阶段二：状态变更 `rpm_phase2_e2e_workflow_http.ps1`（§7.5）；字段变更 `rpm_phase2_e2e_change_workflow_http.ps1`（§7.5.1）；§7.6 补充 S2-E2E-04 → §7.3 |
| 2026-05-09 | §4 增补步骤 9 与 §4.1 自动化登记；§6.1 概要设计预留 backlog；与「RPM 后续开发路线」执行记录对齐 |
| 2026-05-09 | §4.1 更新：全量 P0、submit 三件套、在研冒烟、`-QuickMode` 实跑结果；§7.5/7.5.1 起流事务回滚记为待排查 |
| 2026-05-11 | §4.1 更新：§7.5/7.5.1 工作流 HTTP（`startWorkflow=true`）closure **通过**；登记 `package` 构建通过；与 `rpm_session_handoff` 中「去 MapstructUtils + 工作台快捷入口」摘要对齐 |
| 2026-05-11 | §4.1 备注补充：`ruoyi-admin` 按文档 **GraalVM 21** 路径重启 jar 后，§7.5 / §7.5.1 脚本 **再次** exit 0 |
| 2026-05-19 | §4 手工验收 1～9 登记；§4.1 增补全量 API 验收、预算明细冒烟、只读链路脚本、runbook、CI workflow、权限一致性复跑 |
| 2026-06-10 | 收尾验收：§1 过程记录权限与 traceType；§4.1 登记 integration/processRecord 冒烟与 build；§6 延期项归档 |
| 2026-07-14 | §4.2 登记三角色 C1~C3 代码走查 + 附件预览 HTML fallback + OCR 异步 dev 灰度；工作清单见 `rpm_next_work_checklist.md` |
| 2026-09-21 | §9 升类闭环（C→B / B→A，不做降类）+ 开放/合作申报对齐标准工作区与共用生命周期 |

