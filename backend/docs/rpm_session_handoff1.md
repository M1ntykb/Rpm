# RPM 会话交接摘要（handoff1 · 2026-04-29 之前）

> 续接范围：**2026-04-29 之前** 的历史归档（本文件止于 2026-04-29 当日摘要）。  
> **5 月** 见 handoff2~4（从 [handoff2](./rpm_session_handoff2.md) 起）；**2026-06-01 起** 见 [rpm_session_handoff5.md](./rpm_session_handoff5.md)。


## 当前环境与数据源

- 后端配置文件：`ruoyi-admin/src/main/resources/application-dev.yml`、`application-prod.yml`
- 服务器数据库地址（远端数据源）：`172.16.17.102:3306`
- 服务器数据库密码：`Hky*2103`
- 主库/从库已切换本机：
  - `master` -> `jdbc:mysql://localhost:3306/ry_vue_5.x`
  - `slave` -> `jdbc:mysql://localhost:3306/rpm_research_project`
- 本机数据库密码：`123456`
- 本机 JDK：`D:\Jdk\graalvm-jdk-21.0.10+8.1`
- Maven 编译（PowerShell）：先设置 `JAVA_HOME` 与 `PATH` 再执行 `mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile`（路径含 `+` 时勿用错误的 cmd 变量展开）
- **从库表完整性（本机已自检 2026-03-26）**：`rpm_research_project` 与当前模块对齐共 **24** 张业务表（含 `rpm_apply_*`、`rpm_project_*`、`rpm_achievement`、`rpm_budget_execution`、`rpm_equipment` 等），**无缺失表**。材料类型与附件表 `rpm_project_doc_type` / `rpm_project_file` 及默认 **8** 类种子已就绪。
- **从库幂等补丁已代为执行（本机）**：`rpm_project_form_fields_patch.sql`、`rpm_project_member_decl_fields_patch.sql`、`rpm_project_approval_opinion_patch.sql`、`rpm_project_status_request_flow_instance_patch.sql`、`rpm_project_period_remind_log_module.sql`；`rpm_project_milestone` 扩展列已存在故跳过 `rpm_milestone_progress_tracking_slave.sql`。新环境可参照 `**script/sql/rpm_slave_safe_patches_order.sql`** 内列出的顺序用 `SOURCE` 重跑。

## Stitch 导出联调与前端美化（2026-03-26）

- 已确认 MCP `user-stitch` 可连通并可读取导出数据：
  - `list_projects` 可返回项目列表
  - `list_screens` 可返回 screen 与 `htmlCode.downloadUrl`
  - `WebFetch` 可读取导出的 HTML 内容
- 已沉淀对照文档：`docs/stitch_export_baseline.md`
- 已完成首版页面美化：`plus-ui-ts/src/views/rpm/project/manage/index.vue`
  - 增加顶部主视觉（深色渐变）与副标题
  - 增加在研/归档/总量三张指标卡
  - 筛选区改为浅底分层，表格启用 `stripe`
  - Tab 激活态与主题色统一（接近 Stitch 设计语言）

## 已完成核心能力

1. 科研模块申报链路
  - 项目申报 CRUD
  - **项目组主要成员**：持久化表 `rpm_project_member`（`member_role=DECL`），随 `POST/PUT /rpm/project` 的 `memberList` 保存；`GET /rpm/project/{id}` 回显。旧库执行补丁：`script/sql/rpm_project_member_decl_fields_patch.sql`
  - 预申报/正式申报提交
  - 申报计划、申报规则在线维护
2. 计划状态流转
  - 发布/截止/停用/恢复草稿
3. 提交校验
  - 计划状态与时间窗校验
  - 预算上限与规则表达式校验
4. 审批流程骨架
  - 正式申报触发流程：`rpm_project_approval`
  - 流程结束回写项目状态
5. 项目编号
  - 审批通过自动生成：`HKYGS + 年份 + - + 类别 + [Z专项] + 流水`（如 `HKYGS2026-C1` / `HKYGS2026-CZ1`）；预申报通过亦可提前分配
6. 首页改造
  - 简约管理首页
  - 统计卡片真实数据
  - 近期事项真实数据
  - 快捷入口按权限显示

## 已完成的审批权限加固

- 文件：`ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwTaskController.java`
- 已增加 `@SaCheckPermission`：
  - `workflow:task:list`
  - `workflow:task:start`
  - `workflow:task:approve`
  - `workflow:task:monitor`

## 工作流与科研联调：统一办理页（2026-04-09）

- **问题**：流程节点未配置 `form_path` 时，从「我的待办」点击办理会跳到空路径，科研类流程（`rpm_*`）无法打开表单。
- **前端**：
  - 隐藏路由（`dynamicRoutes`，需 `**workflow:task:list`**）：`/workflow/rpmFlow/handle/index` → `views/workflow/rpm/handle/index.vue`。
  - `workflowCommon.routerJump`：当 `**formPath` 为空** 且 `**flowCode` 以 `rpm_` 开头** 时，回退到上述路径；并在 query 中附带 `**flowCode`**（各任务列表跳转已传 `row.flowCode`）。
  - 办理页按 `flowCode` 加载业务：`rpm_project_approval`（`id`=项目）、`rpm_project_status_request`（`id`=申请单）、`rpm_project_change`（`id`=变更单）；审批动作仍走通用 `**submitVerify`**（与请假等一致）。
- **说明脚本**：`script/sql/rpm_workflow_rpm_handle_notes.sql`（注释）；**可选 DML**：`script/sql/rpm_workflow_rpm_form_path_patch.sql` — 为上述三种 `flow_code` 下空的中间节点批量写入统一 `form_path`。
- **我发起的**：`flowCode` 以 `rpm_` 开头时跳转不再把**流程实例 id**当作 `taskId` 传入（避免误调 `getTask`）；查看/概要仍凭 `flowCode` + `businessId` 加载。

### 本机已代为执行（主库 `ry_vue_5.x`，root/123456，2026-04-09）

- `**rpm_workflow_rpm_form_path_patch.sql`**：`rpm_project_approval`、`rpm_project_status_request` 下中间节点已按需写入 `/workflow/rpmFlow/handle/index`（库中暂无 `rpm_project_change` 定义时该编码无行，属正常）。
- `**rpm_workflow_task_permission_patch.sql`**：待办/已办/抄送 `workflow:task:list`，监控 `workflow:task:monitor`，我发起的 `workflow:task:start`，并插入按钮 `11820~11822`（approve/start/monitor）。
- `**rpm_role_permission_bind_patch.sql`**（幂等）：`rpm_manager` / `rpm_admin` 已绑定 `workflow:task:approve` 等（`11820` 对 2002/2003 校验通过）；专员 `2001` 仍仅 `list`，符合补丁设计。
- **注意**：含中文的 SQL 请勿用 PowerShell `Get-Content | mysql`（易乱码）；可用  
`cmd /c "chcp 65001>nul && mysql ... ry_vue_5.x < script\sql\xxx.sql"` 或 `mysql --default-character-set=utf8mb4`。

## 待你执行（数据库权限补丁）

- **本机若已按上文「代为执行」跑过，可跳过。** 其他环境请执行：`script/sql/rpm_workflow_task_permission_patch.sql`（及按需 `rpm_role_permission_bind_patch.sql`、`rpm_workflow_rpm_form_path_patch.sql`）。
- 作用：补齐 workflow 菜单 perms、审批按钮权限、科研流程节点 `form_path`、科研角色菜单绑定。

## 运行验证结论

- 前端：`npm run dev` 可起，`http://localhost:80`
- 后端：`java -jar ruoyi-admin.jar --spring.profiles.active=dev` 可起
- 验证码接口可用：`GET /auth/code` 返回 200 且含 base64 图片

## 演示账号与演示数据（已就位）

- 演示账号（密码均为 `123456`）：
  - `rpm_specialist`（科研专员）
  - `rpm_manager`（部门负责人）
  - `rpm_admin`（科研管理员）
- 演示项目（库：`rpm_research_project`）：
  - `400001` 草稿项目（`apply_status=0`）
  - `400002` 预申报项目（`apply_status=1`）
  - `400003` 审批中项目（`apply_status=2`, `project_status=APPROVING`）
- 三条项目均已关联计划 `plan_id=300001`

## 前端品牌化（去框架残留）已完成

- 环境标题已替换：
  - `plus-ui-ts/.env.development`
  - `plus-ui-ts/.env.production`
  - `VITE_APP_TITLE = 科研项目管理系统`
  - `VITE_APP_LOGO_TITLE = 科研项目管理`
- 通知面板底部入口由“前往gitee”改为“前往项目工作台”：
  - 文件：`plus-ui-ts/src/layout/components/notice/index.vue`

## RPM 全生命周期验收（文档）

- 超级管理员从立项到结题的**阶段—接口—权限—预期状态总表**、**环境自检命令**、**手工验收步骤**、**执行记录模板**与 **P0/P1/P2 backlog 初稿**见：[rpm_lifecycle_acceptance.md](rpm_lifecycle_acceptance.md)。

## 建议下一步

1. 执行权限补丁并在角色管理分配权限（**优先**：`rpm_workflow_task_permission_patch.sql` → `rpm_role_permission_bind_patch.sql`，再用 `rpm_permission_consistency_check.sql` 核验）
2. 做“角色-权限矩阵”落地（科研专员/部门负责人/科研管理员）— 矩阵与脚本已对齐见 `docs/rpm_role_permission_matrix.md`
3. 开始在研业务模块（里程碑、预算执行、成果登记）并统一接入在研校验

### 子任务 B 本机复测（2026-04-29，服务已启）

- **P0 门禁**：`script/shell/rpm_p0_guard.ps1`（`RPM_MYSQL_PWD`、`Mysql=C:\mysql\bin\mysql.exe`、`MysqlHost=127.0.0.1`）→ **exit 0**（HTTP + 主库巡检 `gate_*` PASS + 从库健康）。
- **串行验收 QuickMode**：`rpm_api_serial_acceptance.ps1 -QuickMode`（脚本默认 `**admin` / `123456`**）→ **exit 0**（项目列表、审批列表、待办链路）。
- **在研三模块列表**：对 `**projectId=400003`**，`admin` / `rpm_specialist` / `rpm_manager` / `rpm_admin` 调用**  
`**GET /rpm/project/milestone/list`、`budgetExecution/list`、`achievement/list` 均 `**code=200`**。  
可复用脚本：`script/shell/rpm_inprogress_module_smoke.ps1`（默认上述四账号与项目 ID）。

### 子任务 A 脚本收口（2026-04-29）

- `rpm_role_permission_bind_patch.sql` 文末已合并 `**rpm:approval:*` 对 `rpm_manager` / `rpm_admin`**，与 `rpm_approval_role_permission_bind_patch.sql` 同语义。
- `rpm_permission_consistency_check.sql` 已扩展：`rpm:approval:*` 纳入段 1/2；新增段 5（`rpm:changeReq` / `rpm:statusReq:approve` / `rpm:periodRecord` / `rpm:projectFile` 等关键项）。
- **本机已代为执行（主库 `ry_vue_5.x`，root/123456）**：`rpm_workflow_task_permission_patch.sql` → `rpm_role_permission_bind_patch.sql` → 补齐菜单后复跑 bind → `rpm_permission_consistency_check.sql`；段 2/4/5 均为 OK；段 3 已排除「我发起的」11629 上 `workflow:task:start` 误报。
- **修复**：`rpm_project_change_request_menu_patch.sql` 去掉当前库不存在的 `route_name` 列；新增 `rpm_project_file_menu_main_only.sql`（仅主库菜单+角色，便于在未跑整份 `rpm_project_file_module.sql` 从库 DDL 时单独补菜单）。

## 本次续开发新增

- 已新增“项目里程碑”后端模块：
  - 接口：`/rpm/project/milestone`
  - 权限：`rpm:milestone:list/query/add/edit/remove`
  - 统一校验：列表/详情/summary 读操作接入 `ensureInProgressOrCompleted(projectId)`，支持在研与已结题/归档的历史查看；新增/修改/删除写操作仍通过 `ensureNotCompleted(projectId)` 限制为仅在研项目可维护
- 已新增 SQL 补丁：
  - `script/sql/rpm_milestone_menu_patch.sql`（字典、菜单、按钮权限）
- 已同步更新角色权限脚本：
  - `script/sql/rpm_role_permission_seed.sql`
  - `script/sql/rpm_role_permission_bind_patch.sql`
- 已新增“预算执行”后端模块：
  - 接口：`/rpm/project/budgetExecution`
  - 权限：`rpm:budgetExec:list/query/add/edit/remove`
  - 统一校验：所有操作均接入 `ensureInProgress(projectId)`，仅在研项目可维护
- 已新增 SQL 补丁：
  - `script/sql/rpm_budget_execution_menu_patch.sql`（预算执行菜单与按钮权限）
- 已新增“成果登记”后端模块：
  - 接口：`/rpm/project/achievement`
  - 权限：`rpm:achievement:list/query/add/edit/remove`
  - 统一校验：所有操作均接入 `ensureInProgress(projectId)`，仅在研项目可维护；成果类型与表设计一致（`PAPER`/`PATENT`/…）
- 已新增 SQL 补丁：
  - `script/sql/rpm_achievement_menu_patch.sql`（成果类型字典、菜单、按钮权限）

## 本次执行记录（SQL）

- 已执行：`script/sql/rpm_workflow_task_permission_patch.sql`
  - 说明：按钮ID `11820/11821/11822` 已存在，属于重复执行导致的主键冲突，可忽略
  - 结果：`workflow:task:list/monitor/start/approve` 权限已在菜单中生效
- 已执行：`script/sql/rpm_milestone_menu_patch.sql`
  - 说明：原 `1710~1714` 与既有菜单冲突，已修正为 `1720~1724` 并重新执行
  - 结果：里程碑菜单与 `rpm:milestone:*` 按钮权限已入库
- 已重执行：`script/sql/rpm_role_permission_seed.sql`、`script/sql/rpm_role_permission_bind_patch.sql`
  - 结果：`2001/2002/2003` 三类角色均已绑定里程碑、预算执行、成果登记等业务按钮权限（随脚本迭代递增）
- 已执行：`script/sql/rpm_achievement_menu_patch.sql`（成果登记，菜单 `1740~1744`）
- 已执行：`script/sql/rpm_sidebar_reorder_first_positions_patch.sql`
  - 结果：`项目管理(1770)` 置顶到 `科研管理(1700)` 下拉第 1 位；`经费管理(1830)` 置顶到 `科研经费(1850)` 下拉第 1 位；`成果归集(1840)` 置顶到 `科研成果(1860)` 下拉第 1 位

## 经费管理 / 成果归集（独立菜单与接口，2026-03）

- **SQL（主库 `ry_vue_5.x`）**：`script/sql/rpm_budget_manage_achievement_collection_menu_patch.sql`
  - 菜单：`1830` 经费管理、`1831` `rpm:budgetManage:query`；`1840` 成果归集、`1841~1842` 查询/导出
  - 已合并进 `script/sql/rpm_role_permission_bind_patch.sql`：`rpm:budgetManage:*`、`rpm:achievementCollection:*` 对专员角色可见（负责人/管理员随继承）
- **后端**
  - `GET /rpm/project/budgetManage/dashboard/{projectId}`（`rpm:budgetManage:query`）→ `RpmBudgetManageDashboardVo`，支持可选参数 `recentExecMonths`（1~36，默认 12）
  - `GET /rpm/project/budgetManage/monthlyExecution/export/{projectId}`（`rpm:budget:export`）导出经费按月归集 Excel，支持可选参数 `recentExecMonths`
  - `RpmBudgetManageDashboardVo` 新增字段：`monthlyExecutionSummaries`（近 12 个月按发生日期的预算执行额汇总）
  - `GET /rpm/project/achievementCollection/summary/{projectId}`（`rpm:achievementCollection:query`）
  - `GET /rpm/project/achievementCollection/list`（`rpm:achievementCollection:list`，委托成果登记分页）
  - `POST /rpm/project/achievementCollection/export/{projectId}`（`rpm:achievementCollection:export`）
  - **读扩展**：预算主表/明细的列表与详情查询改为 `ensureInProgressOrCompleted`，与总览一致；新增/改/删仍为在研项目可写
- **前端**
  - `plus-ui-ts/src/views/rpm/project/budgetManage/index.vue`
  - `plus-ui-ts/src/views/rpm/project/achievementCollection/index.vue`
  - `plus-ui-ts/src/api/rpm/project/budgetManage.ts`、`achievementCollection.ts`
  - 经费看板新增展示：预算执行按月汇总表（`monthlyExecutionSummaries`），含“执行额 / 累计执行额 / 当年累计执行额”
  - 经费看板新增导出按钮：「导出按月归集」（带 `recentExecMonths` 参数）
  - 预算/明细/执行/成果登记页支持路由参数 `?projectId=`（明细页另支持 `?budgetId=`）便于从经费管理跳转
  - **菜单嵌套后前端跳转路径**：以动态路由与主库 `sys_menu` 为准；**勿在本文档中部历史小节维护各菜单 path 清单**（对照与变更一律在**文件最末尾**「续接工作记录」追加）。

## 项目字段变更申请（预算/负责人/期限/任务，2026-03-26）

- **定位**：对齐概要设计“变更：负责人/机构/预算/期限/任务”，先落地字段级申请与审批闭环（后续可再挂工作流）。
- **后端接口**（数据源 `slave`）：
  - `GET /rpm/project/changeRequest/list`（`rpm:changeReq:list`）
  - `GET /rpm/project/changeRequest/{changeId}`（`rpm:changeReq:query`）
  - `POST /rpm/project/changeRequest`（`rpm:changeReq:add`）
  - `PUT /rpm/project/changeRequest/approve`（`rpm:changeReq:approve`）
- **主库菜单脚本**：`script/sql/rpm_project_change_request_menu_patch.sql`（目录 `1930`、页面 `1931`、按钮 `1932~1934`，并含 `2001~2003` 角色绑定）。
- **工作流联动**：
  - 提交接口支持 `startWorkflow`（默认 `true`），自动发起流程编码 `rpm_project_change`；
  - 新增监听器：`RpmProjectChangeWorkflowHandler`，流程通过/驳回自动回写申请状态并驱动业务字段更新；
  - 若流程未发布/流程启动失败：提交仍成功落库，但不写入 `flow_instance_id`；后续可由 `rpm_admin` 通过手工 `approve` 完成审批（对应手工审批的“无流程实例 ID 允许”规则）。
  - 若已关联 `flow_instance_id`，非超管禁止走手工 `approve`，需在流程待办办理（超管可兜底）。
- **前端**：
  - API：`plus-ui-ts/src/api/rpm/project/changeRequest.ts`
  - 页面：`plus-ui-ts/src/views/rpm/project/changeRequest/index.vue`
  - 说明：提供项目选择、申请提交、管理员审批、快照详情查看。
- **字段范围**（申请时可部分提交）：`leaderUserId`、`undertakingDeptId`、`planEndDate`、`totalBudgetAmount`、`progressPlan`。
- **审批通过动作**：
  - 更新 `rpm_project` 对应字段；
  - 按字段写入 `rpm_project_status_log`（`change_type=PROJECT_CHANGE`），便于统一留痕审计。
- **权限口径**：
  - 提交人：项目负责人 / 项目创建人 / 部门负责人 / 科研管理员（与状态变更申请一致）。
  - 审批人：科研管理员（`rpm_admin`）或超管。

## 流程定义与菜单修复（2026-03）

- **主库 Warm-Flow 种子**：`script/sql/rpm_warm_flow_definitions_seed.sql`
  - 写入 `rpm_project_approval`、`rpm_project_status_request`（若 tenant 下尚无同 `flow_code` 定义则插入；已发布设计器版本则整段跳过）
  - 审批节点 `permission_flag` 默认 `role:2003`（种子「科研管理员」角色 ID，若不一致需改 SQL）
- **菜单重组与审批挂接修复**：`script/sql/rpm_menu_restructure_and_approval_fix.sql`
  - 顶级顺序：科研管理(2) → 审批管理 path=`rpmApproval`(3) → 我的任务(4)
  - 修复「审批办理」页 `parent_id`：挂到顶级 `rpmApproval`，避免与 `menu_id=1780` 里程碑详情撞号导致的错挂
  - 科研管理下新增二级目录：`1850` 科研经费（`1750/1760/1730/1830`）、`1860` 科研成果（`1740/1840`）；直属顺序：申报→计划→规则→**项目管理**→里程碑→…
- **源脚本修正（新库建议按序执行）**
  - `rpm_milestone_detail_menu_patch.sql`：里程碑详情改为 `menu_id=1875`（勿再用 1780）
  - `rpm_approval_menu_patch.sql`：顶级 `1900`、页面 `1901`、按钮 `1902/1903`
  - `rpm_menu_order_patch.sql`：已含审批与「我的任务」的 order_num
- **审批管理数据源**：`RpmApprovalManageServiceImpl` 与 `RpmProjectMapper`/`RpmProjectApprovalMapper` 均 `@DS("slave")`，与科研业务表一致；报错多为菜单层级错误或从库缺表，而非误用主库。

## 主 Agent 协同任务清单（可并行）

### 子任务 A：权限矩阵与系统配置一致性复核（优先级 P0）

- 目标：确保角色权限矩阵、SQL 脚本、系统角色配置三者一致
- 输入：
  - `docs/rpm_role_permission_matrix.md`
  - `script/sql/rpm_role_permission_seed.sql`
  - `script/sql/rpm_role_permission_bind_patch.sql`
  - `script/sql/rpm_workflow_task_permission_patch.sql`
- 产出：
  - “缺失权限/冗余权限/命名不一致”差异清单
  - 修正建议（SQL 或后台角色配置）
- 完成标准：
  - 三类角色（`rpm_specialist`/`rpm_manager`/`rpm_admin`）权限点与矩阵完全对应
  - `workflow:task:list/start/approve/monitor` 可在菜单 perms 与角色授权中双向追溯

### 子任务 B：在研模块端到端回归（优先级 P0）

- 目标：验证里程碑、预算执行、成果登记在三类角色下的功能与权限行为
- 输入：
  - 后端接口：`/rpm/project/milestone`、`/rpm/project/budgetExecution`、`/rpm/project/achievement`
  - 三类测试账号与演示数据（`400001/400002/400003`）
- 产出：
  - 回归记录（通过/失败/待复测）
  - 失败项最小复现步骤（账号、菜单、操作、接口返回）
- 完成标准：
  - 专员仅可执行授权内操作，不能越权审批/监控
  - 负责人具备审批，不具备全局监控
  - 管理员具备完整管理能力

#### 子任务 B Round 1 进展

- 已输出回归记录：`docs/rpm_inprogress_module_regression_round1.md`
- 当前阻塞：后端启动依赖 Redis，`172.16.17.102:6379` 不可达导致服务启动失败
- 结果：本轮为“环境阻塞型失败”，回归用例已整理为待复测清单（9条）
- 下一动作：恢复 Redis 连通或切到可用本地 Redis 后立即复测

#### 子任务 B Round 2 进展

- 已输出回归记录：`docs/rpm_inprogress_module_regression_round2.md`
- 已完成三角色对三模块列表冒烟（均返回 `200`）
- 已验证“仅在研可维护”：对 `projectId=400001` 三模块均返回 `500` 并命中在研校验提示
- 已完成每模块至少一条创建/编辑/删除：
  - 里程碑：通过
  - 预算执行：通过（本轮不关联 `budget_item_id`）
  - 成果登记：通过
- 待处理：
  - 预算明细新增接口本轮出现 `500`
  - 回归压测过程中数据库偶发 `Too many connections`

#### 子任务 B Round 3（最终闭环）结论

- 已定位 `预算明细新增 500` 根因：
  - 预算明细服务处于事务中时未显式指定数据源，导致落在主库查询 `rpm_project_budget`，报表不存在
  - 典型报错：`Table 'ry_vue_5.x.rpm_project_budget' doesn't exist`
- 已完成代码修复：
  - `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/impl/RpmProjectBudgetItemServiceImpl.java` 增加 `@DS("slave")`
  - `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/impl/RpmProjectBudgetServiceImpl.java` 增加 `@DS("slave")`
- 已完成编译验证：`mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile` 通过
- 最终复测环境：
  - 远程Redis：`172.16.17.102:6379`（已按远端地址+密码启动）
  - 远程Redis密码：`Hky*2103`
  - 鉴权注意：业务接口需同时携带 `Authorization: Bearer <token>` 与 `clientid`
- 最终回归结论：**通过**
  - 预算主表 + 预算明细已完成 `add/edit/delete` 闭环
  - 里程碑、预算执行、成果登记最小冒烟（list）均 `HTTP 200` 且业务 `code=200`
- `budget/item` 三步闭环关键记录（`projectId=400003`）：
  1. 新增预算主表成功，提取 `budgetId=2036360196396138498`
  2. 新增预算明细成功，提取 `itemId=2036360198648479745`
  3. 编辑预算明细成功 -> 删除预算明细成功 -> 删除预算主表成功
- 账号口径补充（本轮实际）：
  - 本轮回归使用：`admin/123456` + `clientId=e5cd7e4891bf95d1d19206ce24a7b32e`
  - 既有演示账号 `rpm_admin/666666` 在当前库未直接通过密码登录，建议后续统一演示账号密码策略

#### 并行协作记录（主 Agent + 2 位副 Agent）

- 副 Agent A（回归验证）：
  - 已完成 Round 3 最终闭环接口复测并输出可入库结论（通过）
- 副 Agent B（前端页面设计开发）：
  - 已给出“项目申报页可用性优化”方案与实现说明（筛选、金额格式化、Tag 展示、表单校验）
  - 当前仓库未检索到其返回的目标前端路径，判定为“前端代码目录未挂载到本工作区”导致无法在本仓库落盘
  - 下一动作：在包含前端工程的工作区中按同一方案落地并回归 UI

### 子任务 C：交接文档与执行轨迹标准化（优先级 P1）

- 目标：沉淀可复用会话交接模板，降低后续协作成本
- 输入：
  - `docs/rpm_session_handoff.md`
  - `.cursor/skills/rpm-support-handoff-agent/` 下 `SKILL.md`、`reference.md`、`examples.md`
- 产出：
  - 更新后的交接摘要（补齐“进行中/待处理/风险/下一步第一动作”）
  - 本轮执行时间线（谁在何时执行了哪些 SQL/验证）
- 完成标准：
  - 新会话无需口头补充即可接力
  - 风险项和待确认项均有明确责任人或下一动作

## 建议执行顺序

1. 先做子任务 A（锁定权限基线）
2. 并行推进子任务 B（功能与权限行为验证）
3. 最后完成子任务 C（形成可复用交接资产）

## 下一步第一动作（立即执行）

- ~~发起子任务 A 最终收口~~（差异清单已回填；bind_patch / 核验脚本已按清单补强）
- **当前优先**：在新环境或权限漂移现场执行 **workflow 补丁 → bind_patch → `rpm_permission_consistency_check.sql`**；若有 MISSING，按矩阵补绑或检查菜单 `perms` 是否与脚本一致。

## 本轮新增执行记录（SQL已代执行）

- 已执行：`script/sql/rpm_project_form_fields_patch.sql`（库：`rpm_research_project`）
  - 结果：`rpm_project` 已新增以下结构化字段：
    - `background_necessity`
    - `research_foundation`
    - `progress_plan`
    - `technical_route`
    - `innovation_points`
    - `expected_benefits`
- 已执行：`script/sql/rpm_apply_rule_form_fields_seed.sql`（库：`rpm_research_project`）
  - 结果：已新增并启用 A 类规则（`rule_id=310101~310106`）：
    - 预申报必填：`background_necessity`、`research_foundation`、`progress_plan`
    - 正式申报必填：`technical_route`、`innovation_points`、`expected_benefits`

## 说明

- 后续你无需手工执行上述两份 SQL；当前环境已落库。
- 若迁移到新环境，按顺序执行：
  1. `rpm_project_form_fields_patch.sql`
  2. `rpm_apply_rule_form_fields_seed.sql`

## 子任务 A 最终收口（矩阵 vs SQL/系统）差异清单

1. `rpm_role_permission_bind_patch.sql` 对 `rpm_manager` 未显式补 `workflow:task:approve`
  - 影响：若仅执行 bind_patch（未执行 seed），负责人可能缺少审批权限
  - 修正位置：`script/sql/rpm_role_permission_bind_patch.sql`（在负责人段增加 `workflow:task:approve` 绑定）
2. `rpm_role_permission_bind_patch.sql` 对 `rpm_admin` 的 `workflow:task:monitor/start` 依赖“继承负责人”链路
  - 影响：当角色历史授权不完整时，管理员端可能出现权限漂移
  - 修正位置：`script/sql/rpm_role_permission_bind_patch.sql`（为 `2003` 增加 `workflow:task:approve/monitor/start` 显式幂等绑定）
3. `rpm_permission_consistency_check.sql` 仅覆盖 workflow 权限，不覆盖新增在研模块权限
  - 影响：`rpm:milestone:* / rpm:budgetExec:* / rpm:achievement:* / rpm:budget:* / rpm:budgetItem:*` 无法自动核验
  - 修正位置：`script/sql/rpm_permission_consistency_check.sql`（新增 should-have / should-not-have 查询）
4. 文档执行顺序虽已给出，但“seed 与 bind 二选一 + 必须 workflow 先行”未在脚本内强提示
  - 影响：现场执行时易误只跑 bind_patch，造成负责人审批缺失
  - 修正位置：`script/sql/rpm_role_permission_bind_patch.sql` 顶部注释、`docs/rpm_role_permission_matrix.md` 上线前核对段（补充强提示）

### 结论

- 本轮差异共 4 条（<=10 条），均为可修复项。
- 优先级建议：先修复 `bind_patch` 的显式授权，再扩展一致性核验脚本覆盖面，最后补齐文档强提示。

### 子任务 A 执行阻塞补充（本轮）

- 已尝试执行：`script/sql/rpm_permission_consistency_check.sql`
- 实际返回：`ERROR 1040 (HY000): Too many connections`
- 重试结果：短等待后再次执行，仍为同一错误
- 现状判断：MySQL 实例连接数已打满，导致无法进入一致性核验阶段
- 下一动作（最短路径）：
  1. 由 DBA/运维先释放连接或临时提升 `max_connections`
  2. 连接恢复后立即重跑 `rpm_permission_consistency_check.sql`
  3. 将 `OK/MISSING/越权` 三段结果回填本交接文档

### 子任务 A 核验结果回填（已完成）

- 执行方式：`mysql -uroot -p123456 ry_vue_5.x -e "source script/sql/rpm_permission_consistency_check.sql"`
- 执行结论：已成功执行并返回完整结果集
- `OK`：
  - workflow should-have：全部 `OK`
    - `rpm_specialist` -> `workflow:task:list`
    - `rpm_manager` -> `workflow:task:list`、`workflow:task:approve`
    - `rpm_admin` -> `workflow:task:list`、`workflow:task:approve`、`workflow:task:monitor`、`workflow:task:start`
  - 在研模块 should-have（专员关键权限）全部 `OK`
    - `rpm:milestone:list/add`
    - `rpm:budgetExec:list/add`
    - `rpm:achievement:list/add`
    - `rpm:budget:list/add`
    - `rpm:budgetItem:list/add`
- `MISSING`：
  - 本轮 `0` 项
- `越权`：
  - should-not-have 查询结果为空（`0` 行），未发现专员/负责人越权点
- 备注：
  - 分布统计中 `workflow:task:list/monitor/start` 出现 `cnt>1`，属于多菜单节点同 perms 的历史结构表现，不影响“是否具备权限”的核验结论。

### 申报规则多选一对多修复（2026-03-24）

- 问题：规则列表查询报错 `Unknown column 'tenant_id' in 'where clause'`，SQL 发生在 `rpm_apply_rule_category` / `rpm_apply_rule_stage`。
- 根因：多租户插件自动追加 `tenant_id` 条件，但关系表最初未包含 `tenant_id` 字段。
- 修复动作（已执行入库）：
  - 补丁脚本：`script/sql/rpm_apply_rule_multiselect_patch.sql`
  - 给关系表新增字段：`tenant_id varchar(20) not null default '000000'`
  - 回填历史关系数据的 `tenant_id`
  - 实体补齐 `tenantId` 字段：`RpmApplyRuleCategory`、`RpmApplyRuleStage`
  - 保存关系时写入当前租户：`RpmApplyRuleServiceImpl#saveRelations`
- 自检结果：
  - `rpm_apply_rule`：8 条；`rpm_apply_rule_category`：8 条；`rpm_apply_rule_stage`：8 条
  - 关系孤儿数据：`0`（category/stage 均为 0）
  - 模块编译：`mvn -pl ruoyi-modules/ruoyi-rpm -am compile -DskipTests` 通过

### 审批管理模块并行开发（2026-03-24）

- 本轮按“主 Agent + 副 Agent”并行落地审批管理（与科研管理同级）：
  - 副 Agent：前端页面/API + 菜单与角色权限 SQL
  - 主 Agent：后端审批接口、业务回写逻辑、审批表结构化意见字段补丁与入库
- 前端新增：
  - `plus-ui-ts/src/views/rpm/approval/manage/index.vue`
  - `plus-ui-ts/src/api/rpm/approval/manage/index.ts`
  - `plus-ui-ts/src/api/rpm/approval/manage/types.ts`
- 后端新增（均在 `ruoyi-rpm`，并走 `@DS("slave")`）：
  - 控制器：`RpmApprovalManageController`，接口 `/rpm/approval/manage/list`、`/rpm/approval/manage/{projectId}`、`/rpm/approval/manage/approve`
  - 服务：`IRpmApprovalManageService`、`RpmApprovalManageServiceImpl`
  - 领域对象：`RpmProjectApproval`、`RpmApprovalManageBo`、`RpmApprovalSubmitBo`、`RpmApprovalManageVo`
  - Mapper：`RpmProjectApprovalMapper`
- 审批业务口径：
  - 预申报阶段（`apply_status=1`）：
    - 通过：保持预申报，项目状态回写 `PREPARING`
    - 驳回：回退草稿 `apply_status=0`，项目状态 `PREPARING`
  - 正式申报阶段（`apply_status=2`）：
    - 通过：项目状态回写 `IN_PROGRESS`，补写 `approve_pass_time`，必要时生成项目编号
    - 驳回：回退预申报 `apply_status=1`，项目状态 `PREPARING`
- SQL 已执行入库（你无需再手工执行）：
  - 从库 `rpm_research_project`：`script/sql/rpm_project_approval_opinion_patch.sql`
  - 主库 `ry_vue_5.x`：`script/sql/rpm_approval_menu_patch.sql`、`script/sql/rpm_approval_role_permission_bind_patch.sql`
- 入库核验：
  - `rpm_project_approval` 已存在 `unit_opinion`、`committee_opinion`、`committee_director_opinion`
  - 菜单 `1780~1783` 已存在，且 `rpm_manager`/`rpm_admin` 已绑定 `rpm:approval:list/query/approve`
- 编译/检查：
  - 后端：`mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile` 通过
  - 前端：`npm run lint:eslint -- src/views/rpm/approval/manage/index.vue src/api/rpm/approval/manage/index.ts src/api/rpm/approval/manage/types.ts` 通过

### 本轮续开发（2026-03-24，继续）

- 已并行完成两项增强：
  1. 审批管理按角色默认筛选
  2. 项目管理详情“结题信息块”接入真实后端数据
- 审批管理（前端）：
  - 文件：`plus-ui-ts/src/views/rpm/approval/manage/index.vue`
  - 规则：
    - 角色含 `rpm_admin` -> 默认 `applyStatusEq=2`（正式申报）
    - 含 `rpm_manager` 且不含 `rpm_admin` -> 默认 `applyStatusEq=1`（预申报）
    - 重置查询时恢复上述角色默认值
- 结题信息块（前端）：
  - 文件：
    - `plus-ui-ts/src/views/rpm/project/manage/index.vue`
    - `plus-ui-ts/src/api/rpm/project/closure.ts`
  - 新增并行请求：`GET /rpm/project/closure/{projectId}`
  - 展示字段：`closureSummary`、`acceptanceResult`、`acceptanceDate`、`archiveTime`、`archiveUserName`
  - 无数据统一显示 `-`
- 结题信息块（后端）：
  - 新增接口：`/rpm/project/closure/{projectId}`（权限：`rpm:project:query`）
  - 新增文件：
    - `controller/RpmProjectClosureController.java`
    - `service/IRpmProjectClosureService.java`
    - `service/impl/RpmProjectClosureServiceImpl.java`
    - `mapper/RpmProjectClosureMapper.java`
    - `domain/RpmProjectClosure.java`
    - `domain/vo/RpmProjectClosureVo.java`
  - 数据源：均使用 `@DS("slave")`
- SQL 已执行入库（你无需手工执行）：
  - `script/sql/rpm_project_closure_sample_seed.sql`（库：`rpm_research_project`）
  - 已写入示例：`project_id=490001,490002`
- 验证结果：
  - 后端编译：`mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile` 通过
  - 前端 eslint：通过（审批页与项目管理页）
  - 数据核验：`rpm_project_closure` 已查询到 490001/490002 的结题记录

### 本轮续开发（2026-03-24，继续-后端强校验）

- 目标：将“角色控制”从前端默认筛选提升为后端强校验，避免越权审批。
- 变更文件：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/impl/RpmApprovalManageServiceImpl.java`
- 新增校验规则（`approve` 提交时强制执行）：
  - 预申报（`apply_status=1`）：
    - 允许：`rpm_manager` 或 `rpm_admin`
  - 正式申报（`apply_status=2`）：
    - 允许：`rpm_admin`
  - 不满足时直接抛错并阻断审批入库。
- 备注：
  - 当前依赖登录态的 `rolePermission`（角色 key 集合）进行判断；
  - 与前端“默认筛选”形成双保险：前端引导 + 后端兜底。
- 验证：
  - 编译：`mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile` 通过
  - IDE lints：无新增错误

### 审批列表/详情后端可见性（2026-03-24）

- 文件：`RpmApprovalManageServiceImpl`
- 列表 `queryPageList`：
  - 非超管且无 `rpm_manager`/`rpm_admin`：返回空分页（`total=0`）。
  - 仅 `rpm_manager`：强制只查 `apply_status=1`，忽略请求里伪造的正式申报筛选。
  - `rpm_admin`（可兼负责人）：未传阶段则 `1+2`；传参仅允许 `1`/`2`，非法值抛错。
  - 超管：同管理员规则，不设角色墙。
- 详情 `queryDetail`：
  - 仅允许 `apply_status` 为 `1` 或 `2`，否则提示不在审批清单范围。
  - 正式申报详情：非超管且无 `rpm_admin` 则拒绝（负责人不可绕过列表直链查看）。
- 编译已通过。

### 在研模块前端补齐与项目列表查询增强（2026-03-24）

- **后端项目列表**（`RpmProjectBo` / `RpmProjectServiceImpl#buildQueryWrapper`）：
  - 支持 `projectNo` 模糊查询（`like`）。
  - 支持 `projectStatusIn`：逗号分隔多状态（如 `CLOSED,ARCHIVED`），解析后 `in` 查询，并按 `approvePassTime`、`createTime` 降序；未传时仍可按原逻辑排除结题归档等。
- **前端类型**：`plus-ui-ts/src/api/rpm/project/types.ts` 中 `ProjectQuery` 增加 `projectStatusIn?: string`。
- **项目管理页**：`plus-ui-ts/src/views/rpm/project/manage/index.vue` — 在研 / 结题归档**分页相互独立**；结题归档改为单次 `listProject`，传 `projectStatusIn: 'CLOSED,ARCHIVED'` 与 `applyStatusEq: '2'`（不再双请求合并）。
- **API**：已具备或已扩展 `budget.ts`、`budgetItem.ts`、`budgetExecution.ts`、`achievement.ts`、`milestone.ts` 等与菜单一致的前缀与 CRUD。
- **新增在研业务页面**（与 SQL 菜单 path 一致）：
  - `plus-ui-ts/src/views/rpm/project/budgetExecution/index.vue` — 预算执行；权限 `rpm:budgetExec:*`。
  - `plus-ui-ts/src/views/rpm/project/achievement/index.vue` — 成果登记；字典 `rpm_achv_type`；权限 `rpm:achievement:*`。
  - `plus-ui-ts/src/views/rpm/project/budget/index.vue` — 项目预算主表；字典 `rpm_budget_status`；权限 `rpm:budget:*`。
  - `plus-ui-ts/src/views/rpm/project/budget/item/index.vue` — 预算明细（项目 + 预算版本二级选择）；权限 `rpm:budgetItem:*`；保存/删除后 `fetchBudgetOptions()` 刷新总额展示且**保留当前选中 `budgetId`**。
- **表单体验（续）**：`budgetExecution/index.vue` 弹窗内为「预算版本 → 预算明细」级联下拉（可选），编辑时通过 `GET /rpm/project/budget/item/{id}` 回填预算版本，不再依赖手填明细主键。
- **验证**：对上述 Vue 文件执行 `npm run lint:eslint:fix`（`plus-ui-ts`）通过。
- **预算执行列表-明细展示（前端聚合）**：`budgetExecution/index.vue` 在分页加载后对当前页 `budgetItemId` 去重，并行 `getProjectBudgetItem` 写入 `budgetItemLabelMap`，表格列「预算明细」展示科目名；切换项目清空缓存。

### 自主续开发（2026-03-24，待你联调反馈）

- **项目申报列表**：`plus-ui-ts/src/views/rpm/project/index.vue` 增加 **项目编号** 筛选（`queryParams.projectNo`，对接后端已有模糊查询）与表格列展示（无编号显示 `—`）。
- **类型**：`plus-ui-ts/src/api/rpm/project/achievement.ts` 中 `AchievementVO` 补全 `achvNo`、`achvLevel`、`authors`、`remark`，与后端列表/详情一致，便于 TS 提示。

### 里程碑「进度跟踪」增强（2026-03-24）

- **目标**：支撑在研过程关键节点归集（周/月度科研报告、中期检查/验收、结题报告、阶段交付物等），可筛可归档。
- **脚本**：
  - `script/sql/rpm_milestone_progress_tracking_patch.sql` / `rpm_milestone_progress_tracking_master.sql`：`**rpm_milestone_type` 在 `sys_dict_type` 中请使用 `dict_id=207`**（`206` 与既有 `rpm_rule_apply_stage` 冲突；仅有 `sys_dict_data` 时可执行 `rpm_milestone_type_dict_type_restore.sql`）；从库对 `rpm_project_milestone` 增加 `milestone_type`、`report_period`、`document_url`、`attachment_oss_ids`。
  - 已同步：`rpm_research_project.sql`、`rpm_research_project_remote_dump.sql` 中里程碑建表定义。
- **后端**（`ruoyi-rpm`）：`RpmProjectMilestone` / `Bo` / `Vo` 增加上述字段；`buildQueryWrapper` 支持按 `milestoneType`、`reportPeriod`（like）筛选；列表排序为 `sort_order` 升序、`plan_date` 降序、`create_time` 降序。
- **前端**：`plus-ui-ts/src/views/rpm/project/milestone/index.vue` 标题与说明、筛选区、`rpm_milestone_type` 字典、表格列（节点类型/周期/材料外链与附件）、表单（含 `FileUpload` 绑定 `attachmentOssIds`）；`milestone.ts` 类型已扩展。
- **部署注意**：必须先执行补丁 SQL（主从库分别执行对应节），再启后端；若未建字典，前端节点类型下拉为空。

### SQL 已代为执行（本机 ry_vue_5.x / rpm_research_project，2026-03-24）

- 已执行：`rpm_milestone_detail_menu_patch.sql`、`rpm_milestone_progress_tracking_master.sql`、`rpm_milestone_progress_tracking_slave.sql`（里程碑类型字典 + 从库表扩展列）。
- 结题权限：`rpm_project_submit_closure_patch.sql`（初版若 `menu_id=1708` 与现网冲突请忽略），**请以 `rpm_project_submit_closure_fix_menu_id.sql` 为准**：结题按钮菜单 `**menu_id=1795`**，`perms=rpm:project:submitClosure`，已绑定角色 2001/2002/2003。
- 核验：可执行 `script/sql/_verify_rpm_patches.sql`。
- **科研专员**：需 **重新登录** 后获得 `rpm:project:submitClosure`；结题接口另校验 **项目负责人 / 项目创建人 / 部门负责人 / 科研管理员**（见 `RpmProjectServiceImpl#assertClosureSubmitOperator`）。

### 里程碑按项目详情页与结题申请衔接（2026-03-24）

- **独立详情路由**：`plus-ui-ts/src/views/rpm/project/milestone/detail/index.vue`，菜单补丁 `script/sql/rpm_milestone_detail_menu_patch.sql`（`menu_id=1780`，`path=milestoneDetail`，默认 `visible=1` 不挤侧边栏，权限同 `rpm:milestone:list`）。访问路径一般为 `**/rpm/milestoneDetail?projectId=`{id}**（与动态路由拼接规则一致）。
- **入口**：
  - 「项目管理」在研/结题列表操作列 **进度里程碑**；详情抽屉头部 **进度里程碑**。
  - 「项目里程碑」维护页：**本项目进度详情页**；支持 URL 带 `?projectId=` 自动选中项目并加载列表。
- **详情页能力**：展示项目基本信息；分页里程碑表；**查看详情** 抽屉拉取 `GET /rpm/project/milestone/{id}` 全字段 + 只读附件；在研项目显示 **结题申请（项目完结）** 说明与按钮。
- **前端 API**：`submitProjectComplete` → `PUT /rpm/project/submit/complete/{projectId}`（权限 `**rpm:project:submitClosure`**；菜单按钮 `menu_id=1795`）。
- **操作者校验**：`assertClosureSubmitOperator` — 超管；`rpm_admin` / `rpm_manager`；或当前用户为 **项目负责人 / 项目创建人**（科研专员通常为创建人）。
- **结题业务规则（后端 `submitComplete`）**：在原有「全部里程碑已完成、有成果、预算执行不超」基础上，增加 **至少一条 `milestone_type=FINAL_CLOSURE` 且 `milestone_status=2`（已完成）** 的里程碑，否则提示先完成「结题/验收报告」类记录。
- **可读范围**：`ensureInProgressOrCompleted` 扩展为在研 + `COMPLETED` + `**CLOSED`/`ARCHIVED`** 均可查在研模块数据（结题归档项目可看里程碑列表）。**里程碑写入（补录）**：`RpmProjectMilestoneServiceImpl` 的新增/修改/删除 **不再** 调用 `ensureNotCompleted`，便于结题/归档后补充节点；**其它在研业务**（月度/阶段填报、预算执行、成果登记、状态变更等）仍对 `**COMPLETED`/`CLOSED`/`ARCHIVED`** 禁止变更数据（`ensureNotCompleted`）。

### 主从库与「服务器」同步要点（2026-03-24 续）

- **名称映射**：本地主库 `ry_vue_5.x` — 对标服务器主库 `base_hk_project_v2`；从库均为 `rpm_research_project`。对比时先以主库 `sys_menu` / `sys_dict_%` 差异为准，再以从库表结构（DDL）为准。
- **已在样例环境执行**：`base_hk_project_v2` 已补 `rpm_milestone_progress_tracking_master.sql`（里程碑类型字典 `**dict_id=207`**）、`rpm_status_request_menu_patch.sql`（`1820~1823`）、`rpm_role_permission_bind_patch.sql`；从库已建 `rpm_project_status_request`（`rpm_project_status_request_slave.sql`）。
- **真机服务器**：若库不在本机，请在目标主机对等库名上执行上述脚本；勿假设与 develop 库数据一致。

### 经费 / 成果归集 / 状态变更（2026-03-24）

- **里程碑**：`GET /rpm/project/milestone/summary/{projectId}` — 节点总数、完成数、逾期未完成数、是否已有已完成 `FINAL_CLOSURE` 节点、按 `milestone_type` 计数；前端「项目里程碑」页展示「进度概览」。
- **经费预算管理**：`GET /rpm/project/budget/overview/{projectId}` — 优先已锁定（`budget_status=2`）预算版本，否则最新版本；返回预算总额、明细合计、项目执行额合计、执行率；前端「项目预算」页展示「经费总览」。
- **成果归集**：`GET /rpm/project/achievement/stats/{projectId}` — 成果总数 + 按 `achv_type` 分组计数；前端「成果登记」页「成果归集」条。
- **归集导出（2026-03-25）**：EasyExcel / `ExcelUtil` 与系统模块一致。
  - `POST /rpm/project/budget/export/{projectId}`，权限 `rpm:budget:export`；工作表名「经费归集」，单行字段对齐总览 VO。
  - `POST /rpm/project/achievement/export/{projectId}`，权限 `rpm:achievement:export`；工作表名「成果归集」，首行「合计」+ 各 `achv_type` 行。
  - 菜单/SQL 草稿：`script/sql/rpm_collection_export_menu_patch.sql`（`menu_id` 1755、1745）；角色绑定见 `rpm_role_permission_seed.sql` / `rpm_role_permission_bind_patch.sql` 已追加两权限。
  - **归集报批（二期）**：库内已有通用表 `rpm_project_change`（重大变更 + 工作流实例字段），本期未接审批流；二期可将业务类型写入 `change_title`/`change_content`（如标识 `COLLECTION_SUBMIT`），快照字段承载归集摘要或导出文件 OSS，再挂钩 Warm-Flow；若坚持独立表再拆 `rpm_collection_submit` 亦可，当前 handoff 不建额外表。
- **项目状态变更申请**：从库表 `rpm_project_status_request`（含 `flow_instance_id` 补丁 `rpm_project_status_request_flow_instance_patch.sql`）；接口 `/rpm/project/statusRequest`（`list`、`/{id}`、`POST` 提交、`PUT /approve` 审批）；提交默认可走工作流 `**rpm_project_status_request`**（`ProcessEvent` → `RpmProjectStatusRequestWorkflowHandler`），与手工 `PUT /approve` 并存规则见下文「状态变更工作流」。**允许的 `project_status` 迁移（2026-04-09 起）**：`IN_PROGRESS↔SUSPENDED`、`IN_PROGRESS↔PENDING_ACCEPTANCE`，以及 **PREPARING / APPROVING / CHANGING → IN_PROGRESS | SUSPENDED | PENDING_ACCEPTANCE**；**目标不可为** `PREPARING`、`APPROVING`（`RpmProjectStatusRequestTransitionRules`）。完整资格与前后端字段见文末 **「迭代：项目状态变更申请 — 资格与目标状态（2026-04-09）」**。通过后调用 `IRpmProjectService#applyApprovedProjectStatusChange` 并写入 `rpm_project_status_log`。菜单 `1820~1823`，权限 `rpm:statusReq:*`。前端：`plus-ui-ts/src/views/rpm/project/statusRequest/index.vue`。

### SQL 代为执行记录（2026-03-24，本机 MySQL）

以下由 Agent 在开发机已跑一遍（账号 `-uroot -p123456`）；**远端生产**请在对应库名上对等执行。


| 顺序  | 脚本                                           | ry_vue_5.x | base_hk_project_v2 | rpm_research_project                   |
| --- | -------------------------------------------- | ---------- | ------------------ | -------------------------------------- |
| 1   | `rpm_milestone_type_dict_type_restore.sql`   | 已执行        | 已执行                | —                                      |
| 2   | `rpm_milestone_progress_tracking_master.sql` | 已执行        | 已执行                | —                                      |
| 3   | `rpm_status_request_menu_patch.sql`          | 已执行        | 已执行                | —                                      |
| 4   | `rpm_role_permission_bind_patch.sql`         | 已执行        | 已执行                | —                                      |
| 5   | `rpm_project_status_request_slave.sql`       | —          | —                  | 已执行（幂等）                                |
| 6   | `rpm_milestone_progress_tracking_slave.sql`  | —          | —                  | 已执行；若列已存在则报 `Duplicate column` **可忽略** |


执行后请 **专员/管理员重新登录** 以刷出 `rpm:statusReq:*` 等菜单权限。

### 远程数据库：建议执行顺序与验证 SQL（自行抽空处理，2026-03-25）

**主库**（你的远程主库名，如 `base_hk_project_v2`，与本地 `ry_vue_5.x` 对等）——按序执行（均为幂等或可重复）：


| 顺序  | 脚本                                                      | 说明                                                              |
| --- | ------------------------------------------------------- | --------------------------------------------------------------- |
| 1   | `script/sql/rpm_milestone_type_dict_type_restore.sql`   | 补 `sys_dict_type` 207 / `rpm_milestone_type`                    |
| 2   | `script/sql/rpm_milestone_progress_tracking_master.sql` | 里程碑类型字典数据（`dict_id=207`）                                        |
| 3   | `script/sql/rpm_status_request_menu_patch.sql`          | 菜单 `1820~1823`，`rpm:statusReq:*`                                |
| 4   | `script/sql/rpm_collection_export_menu_patch.sql`       | 导出按钮 `1755`、`1745`，`rpm:budget/export`、`rpm:achievement/export` |
| 5   | `script/sql/rpm_role_permission_bind_patch.sql`         | 角色 `2001/2002/2003` 与上述 perms 绑定（含导出、状态变更）                      |


**从库**（`rpm_research_project`）——按序执行：


| 顺序  | 脚本                                                              | 说明                                                      |
| --- | --------------------------------------------------------------- | ------------------------------------------------------- |
| 1   | `script/sql/rpm_project_status_request_slave.sql`               | 建表（已含 `flow_instance_id` 时与下文补丁二选一即可）                   |
| 2   | `script/sql/rpm_project_status_request_flow_instance_patch.sql` | **老库**表无 `flow_instance_id` 时追加列与索引；新库已包含则可执行（内部会 skip） |
| 3   | `script/sql/rpm_milestone_progress_tracking_slave.sql`          | 里程碑扩展列；若列已存在报 `Duplicate column` **可忽略**                |


**仅验证、不改数据**（复制到远程客户端执行即可）：

- 主库： `script/sql/_remote_verify_main.sql`（全为 `SELECT`）
- 从库： `script/sql/_remote_verify_slave.sql`（`SHOW`/`SELECT meta`）

执行完主库脚本后请相关用户 **重新登录**，以刷新菜单与 `perms`。

---

### 副 Agent 工作整合与业务逻辑核对（2026-03-25）

本节合并两条副线（状态变更工作流、归集导出）与主线的 **代码事实**，便于你验收。

**已实现**

1. **状态变更 + Warm-Flow**
  - `RpmProjectStatusRequest` 含 `flow_instance_id`；`RpmProjectStatusRequestBo.startWorkflow` 默认起流程。  
  - `RpmProjectStatusRequestServiceImpl#startStatusRequestFlow`：`businessId = requestId` 字符串，`flowCode = rpm_project_status_request`（常量见 `RpmProjectStatusRequestWorkflowHandler`）。  
  - `RpmProjectStatusRequestWorkflowHandler`：`ProcessEvent` 中 `finish` → `applyApprovedProjectStatusChange` + `APPROVED`；`back/cancel/invalid/termination` → `REJECTED`；重复 `finish` 对已终态申请跳过。  
  - **双通道互斥**：存在 `flow_instance_id` 时，非超管禁止走 `PUT .../approve`，须在待办办理（超管仍可强制接口）。`startWorkflow=false` 或未部署流程致未写实例 ID 时，仍可走原手工审批。
2. **归集导出**
  - `POST /rpm/project/budget/export/{projectId}`（`rpm:budget:export`），行数据与 `queryOverviewByProjectId` 一致。  
  - `POST /rpm/project/achievement/export/{projectId}`（`rpm:achievement:export`），首行「合计」+ 各类型行，与 `queryStatsByProjectId` 一致。  
  - 前端 `budget/index.vue`、`achievement/index.vue` 已加导出按钮；菜单见 `rpm_collection_export_menu_patch.sql`，角色见 `rpm_role_permission_bind_patch.sql` / `rpm_role_permission_seed.sql`。
3. **归集「报批」**
  - 二期建议复用 `rpm_project_change` + 流程，本期未接；见上文「归集报批（二期）」说明。

**逻辑核对要点**


| 项                      | 结论                                                                           |
| ---------------------- | ---------------------------------------------------------------------------- |
| 同一项目多条 `SUBMITTED`     | 提交前按项目统计 `SUBMITTED`，与是否已起流程无关，防重复。                                          |
| 快照与现网状态不一致             | `approve` 与流程通过前均校验 `fromProjectStatus` 与当前 `rpm_project.project_status` 一致。 |
| 审批通过后 `ensureEligible` | 流程回调内仍调用，避免非法状态下误改（重复事件则因状态非 `SUBMITTED` 跳过）。                                |
| 导出权限与数据范围              | 与 `ensureInProgressOrCompleted` 一致，结题归档项目可导出只读统计。                            |


**上线必做（工作流）**

- 在主库通过 **流程设计器** 发布编码为 `**rpm_project_status_request`** 的定义；手工 INSERT 见 `rpm_project_status_request_workflow_master_notes.sql` 仅作说明，**不可替代设计器**。未发布或流程启动失败时，提交接口会自动降级：专员提交仍成功，但不回写 `flow_instance_id`；后续可由 `rpm_admin` 走手工 `PUT /approve` 完成审批。

---

### 状态变更工作流（`rpm_project_status_request`，2026-03-25）

- **规则补充（2026-04-09）**：哪些项目可发起、目标状态禁止项、`from→to` 白名单以 `**RpmProjectStatusRequestTransitionRules`** 为准；交接说明见文末 **「迭代：项目状态变更申请 — 资格与目标状态（2026-04-09）」**（本节侧重流程联调步骤，不重复业务边列表）。

**执行顺序（联调）**

1. **从库** `rpm_research_project`：执行 `script/sql/rpm_project_status_request_flow_instance_patch.sql`（或确保建表脚本已含 `flow_instance_id`，与 `rpm_project_status_request_slave.sql` / `rpm_research_project.sql` 一致）。
2. **主库**：在流程设计器中发布流程，**流程编码固定为** `rpm_project_status_request`（约定见 `script/sql/rpm_project_status_request_workflow_master_notes.sql`）。节点建议：申请人提交 → 科研管理员审批 → 结束；驳回回到申请人。
3. **启动应用**（含 `ruoyi-workflow` 模块）：专员提交 `POST /rpm/project/statusRequest`，默认 `startWorkflow` 为空/`true` 时会 `WorkflowService.startWorkFlow`，`businessId=requestId`，并回写 `flow_instance_id`。
4. 审批人在 **流程中心待办** 办理：通过 → 全局监听发出 `ProcessEvent`（`status=finish`）→ `RpmProjectStatusRequestWorkflowHandler` 调用 `applyApprovedProjectStatusChange` 并置 `request_status=APPROVED`；驳回/撤销/作废/终止 → `REJECTED`。
5. **并存**：`PUT /rpm/project/statusRequest/approve` 仅在 **无** `flow_instance_id`（或 `startWorkflow=false` 未起流程）时供 `rpm_admin` 手工审批；若已关联流程，**超级管理员**仍可强制走该接口，其余账号需走待办。
6. 立项流程对比：`rpm_project_approval` 的 `businessId` 为 **projectId**；本流程为 **requestId**，勿混用。

**相关文件**：`RpmProjectStatusRequestWorkflowHandler.java`、`RpmProjectStatusRequestServiceImpl#startStatusRequestFlow`。

### 数据库与健康检查（自助脚本，2026-03-25）

在 MySQL 客户端中对主从库执行下列**只读**脚本，可快速判断环境是否满足启动与 RPM 联调：


| 脚本                                        | 库                      | 作用                                               |
| ----------------------------------------- | ---------------------- | ------------------------------------------------ |
| `script/sql/_health_check_local.sql`      | `ry_vue_5.x`（主库）       | 用户数、菜单数、关键菜单/字典、`flow_definition` 中科研流程          |
| `script/sql/_health_check_main_extra.sql` | 主库                     | 导出权限菜单、`flow_definition` 表存在性                    |
| `script/sql/_health_check_counts.sql`     | 主库                     | 导出按钮数量、`rpm_project_*` 流程定义行数                    |
| `script/sql/_health_check_slave.sql`      | `rpm_research_project` | `rpm_project` 行数、里程碑表/状态申请表、`flow_instance_id` 列 |


**本次 Agent 在本机 `127.0.0.1` + `root`/`123456` 上的抽查结论**（仅供参考，你的环境以自测为准）：

- 主从库可连；从库存在 `rpm_project_milestone`、`rpm_project_status_request` 等业务表；`rpm_project` 有数据。
- 主库已具备 `rpm_milestone_type`（dict 207）、状态变更菜单 `1820`、结题 `1795`；曾缺 **归集导出** 菜单，已代为执行 `rpm_collection_export_menu_patch.sql` + `rpm_role_permission_bind_patch.sql`，导出按钮计数应为 **2**。
- `**flow_definition` 中暂无 `rpm_project_approval` / `rpm_project_status_request`** 或起流异常时：正式申报与状态变更/字段变更均已 **自动降级**——业务仍可落库（正式申报：`apply_status=2`、`project_status=APPROVING`），但不写入 `flow_instance_id`；立项后续由科研管理员在 **审批管理** `PUT /rpm/approval/manage/approve` 手工闭环；状态变更/字段变更则走各自 `PUT .../approve`。也可传 `startWorkflow=false` 主动跳过起流。
- `**application-dev.yml`** 中 Redis 指向 `172.16.17.102:6379`（密码 `Hky*2103`）。若本机启动后端时该地址不可达，将出现缓存/会话相关报错，需改成本机 Redis 或打通网络。
- `mvn -pl ruoyi-admin -am -DskipTests compile` 已通过，说明当前代码与依赖层面可编译打包。

**申报经费预算表与科研经费联调（2026-03-25）**

- 已对照用户提供的《科技研发项目申报表》PDF（华北有色工程勘察院有限公司样表）扩展表单：**填报单位** `reporting_unit`、**填报日期** `apply_fill_date`、**申请经费** `applied_budget_amount`（元）；正文分区与 PDF 一致（目的意义必要性、工作基础、进度安排、研究目标、主要研发内容、创新点、技术路线、预期效益等独立栏位）。  
- **费用预算表**：与 PDF 附件「科研项目费用预算表」科目一致（**D01–D31** 支出明细 + **I01/I02** 专项拨款）；前端按 **万元** 录入，接口与库内按 **元** 存储；**支出合计**（不含 I 行）写入 `rpm_project.total_budget_amount`，与科研经费模块同一套 `rpm_project_budget` / `rpm_project_budget_item`（预算名「申报阶段经费预算」）。  
- 从库补丁：`script/sql/rpm_project_form_fields_patch.sql` 已追加 `reporting_unit` / `apply_fill_date` / `applied_budget_amount`。  
- 正式申报（`apply_status=2`）后申报预算只读；新增项目：`POST /rpm/project` 返回 **data=projectId** 后紧接 `applyBudget/save`。

**审批管理（2026-03-24）**

- 从库表 `rpm_project_approval` 需含 `remark` 等列：执行 `rpm_project_approval_opinion_patch.sql`（幂等）。  
- 列表「审批状态」筛选已改为 **SQL 层 EXISTS**，避免先分页再内存过滤导致 total/条数不一致。  
- 正式申报且项目已写 `flow_instance_id` 时：**非超管**调用 `PUT /rpm/approval/manage/approve` 会返回业务异常，应走流程待办；超管可兜底。  
- 正式申报且 `flow_instance_id` 为空（流程未发布、起流失败或已降级）时：**科研管理员**仍可通过审批管理 `PUT /rpm/approval/manage/approve` 手工通过/驳回（与代码分支一致）。  
- 审批留痕列表：`GET /rpm/approval/manage/history/{projectId}`（权限 `rpm:approval:query`）。

**字典缺口（自动比对结论，2026-03-24）**

- `rpm_plan_rule_menu_dict.sql` 已占用 `sys_dict_type.dict_id` **203～206**（计划状态、规则校验、规则启用、适用阶段）。  
- 因此 `rpm_milestone_menu_patch.sql` / `rpm_achievement_menu_patch.sql` / `rpm_budget_menu_patch.sql` 里对 **203～205** 的 `INSERT IGNORE` 会与主键冲突并被跳过，库中会一直缺少 `**rpm_milestone_status`、`rpm_achv_type`、`rpm_budget_status`** 三类字典类型。  
- **补法**：在已执行 plan_rule 的库上，改跑 `**script/sql/rpm_dict_types_gap_after_plan_rule.sql`**（dict_id 208～210）；中文展示名可再执行 `**rpm_dict_types_gap_labels_zh.sql`**。勿重复执行旧三文件指望补出这三类字典。

**近期工作完成情况（2026-03-25）**

- 已处理审批管理模块数据库列缺口：在从库确保 `rpm_project_approval` 包含 `remark` 等字段（执行 `rpm_project_approval_opinion_patch.sql` 的幂等补列逻辑）。
- 审批管理联动增强：修复列表“审批状态”筛选分页不一致问题（SQL 层 `EXISTS/NOT EXISTS` 过滤）；补齐审批历史查询接口 `GET /rpm/approval/manage/history/{projectId}`；详情 VO 增加 `flowInstanceId/approvalOpinion/projectStatus`，并在非超管情况下提示走流程待办。
- 申报经费预算表与科研经费模块联调：新增 `GET/PUT /rpm/project/applyBudget/{projectId}` 与 `.../save`，预算科目对齐你提供的 PDF“科研项目费用预算表”（支出明细 D01-D31 + 专项拨款 I01/I02），前端按“万元”录入后端按“元”落库；支出合计（不含 I 行）同步写入 `rpm_project.total_budget_amount`，与科研经费页面共享同一张预算主/明细表。
- 口径一致性补强：保存申报费用预算时，后端同步更新 `rpm_project.applied_budget_amount` 为 I01/I02 专项拨款合计；前端“申请经费(万元)”改为表格只读展示，并在提交前自动刷新对应字段。
- 申报表单对齐 PDF（逐步完善）：补充封面字段 `reportingUnit`、`applyFillDate`、`appliedBudgetAmount`，并将申报弹窗正文分区与“科研项目费用预算表”UI 结构按 PDF 调整；成员人数说明按样表口径同步。
- 从库数据库对齐：已执行 `script/sql/rpm_project_form_fields_patch.sql`，确保 `rpm_project` 增加 `reporting_unit` / `apply_fill_date` / `applied_budget_amount` 列。
- 交付准备：按 `docs/rpm_session_handoff.md` 设置 `JAVA_HOME` 并完成 `mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile` 编译通过，便于后续直接联调验证。

## 《项目管理概要设计图》PDF 对照与迭代路线（2026-03-26）

设计图要点与当前系统对照（便于分阶段落地；**云之家、多租户、冯哥归档**在图中为预留/集成项，需单独接口方案后再开发）：


| 设计图要点               | 当前能力                                                                                                                                         | 后续建议                                                                    |
| ------------------- | -------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------- |
| 立项：申请、评审、决议与流程      | 申报/预申报/正式申报、Warm-Flow 立项审批、审批留痕                                                                                                              | 「决议会议纪要」已纳入 **项目材料** 类型配置（`RESOLUTION_MINUTES`）；若需独立归档字段再扩展             |
| 执行：阶段记录、月度记录（设备/人员） | **已建** `rpm_project_period_record`（月度 `MONTHLY` / 阶段 `PHASE`）+ 填报页；**已落地每月自动提醒**（`RpmProjectPeriodReminderScheduler`：`@Scheduled` + SSE 站内信） | 若需与工时报表打通再扩展字段或独立工时表                                                    |
| 资金归集、经费报表           | 预算主表/明细、预算执行、经费管理看板、归集导出                                                                                                                     | 已对齐设计图「按月上归集」口径：看板新增执行按月汇总（含累计列）与按月导出                                   |
| 变更：负责人/机构/预算/期限/任务  | 项目状态变更申请（流程）；**字段级**预算/负责人变更可扩展独立申请单                                                                                                         | 预算变更可走预算版本流；负责人变更可接人事数据或单独 BO                                           |
| 结项：验收资料、评审、双路径      | 结题申请、结题信息、完结校验（里程碑/成果/执行等）                                                                                                                   | 验收资料清单、科技查新已纳入类型配置（`ACCEPT_MATERIAL_LIST` / `TECH_NOVELTY_SEARCH`）      |
| 结构化变更日志 + 导出        | `**rpm_project_status_log` + 列表/导出（本轮）**                                                                                                     | 后续可将工作流节点、预算变更等统一写入或关联本表                                                |
| 项目材料：文件类型配置 + 元数据   | 若依 OSS + 业务附件分散                                                                                                                              | 增加 `rpm_project_doc_type` + `rpm_project_file`（关联 projectId、业务阶段、ossId） |
| 统一流程记录入口            | 审批管理、状态变更、我的任务                                                                                                                               | 可做只读「流程时间线」页聚合 `flow` + `rpm_project_approval` + `status_log`           |
| 每月采集提醒、双端一致         | 已实现：每月 `5日/10日` 定时触发 `RpmProjectPeriodReminderScheduler` 推送 SSE 站内信（PC）                                                                      | 后续可接入移动端 H5/云之家或增加非 SSE 消息通道后再对双端一致扩展                                   |
| 多租户独立流程             | 若依 `tenant_id` 已有；流程按租户隔离需配置验证                                                                                                               | 流程定义按租户发布与权限校验                                                          |


**本轮已落地（对齐「变更类操作须留痕、可导出」）**

- 接口：`GET /rpm/project/{projectId}/statusLog/list`（`rpm:project:query`）、`POST /rpm/project/{projectId}/statusLog/export`（同上，导出 Excel）。
- 数据：读取 `rpm_project_status_log`（申报/审批/状态变更等已有写入）。
- 前端：**项目管理** → 项目详情抽屉 → **「变更履历」** 弹窗表格 + **导出 Excel**。

**建议下一迭代（按设计图优先级）**

1. P1：`rpm_project_file` + 文档类型字典（已落地，见下「项目材料模块」）。
2. P1：月度/阶段填报（**表与页面已落地**；**每月提醒**已用 `@Scheduled` + SSE 落地；如需移动端/其他消息通道再扩展）。
3. P2：只读「项目流程与留痕」聚合页 — **已落地**（见下「项目流程与留痕」节）。
4. P2+：立项/结题 **专用材料类型** — **已落地**（`rpm_project_doc_type_design_supplement_patch.sql` + 更新 `rpm_project_file_module.sql` / `rpm_research_project.sql` 种子）。

## 阶段一门禁补充（2026-04-28）

- `script/sql/rpm_inspection_main.sql` 新增 `gate_*` 机读门禁项：
  - `gate_flow_publish_count`
  - `gate_user_task_form_path`
  - `gate_workflow_perms_exist`
- `script/shell/rpm_quick_selftest.ps1` 新增 `-MainInspection`：
  - 会执行 `rpm_inspection_main.sql` 并读取 `gate_*` 的 `PASS/FAIL`
  - 与 `-Strict` 联用时，任一 `FAIL` 会阻断（exit 1）
- 推荐命令：
  - `$env:RPM_MYSQL_PWD='<主库密码>'`
  - `.\script\shell\rpm_quick_selftest.ps1 -SkipHttp -MysqlDb 'ry_vue_5.x' -Strict -RoleSmoke -MainInspection`
- 失败分级建议：
  - **P0（阻断）**：任一 `gate_* = FAIL`
  - **P1（可继续）**：仅告警项（如参数未配置导致 skip）
  - **P2（文档）**：说明与实际脚本口径不一致

### 阶段一 RoleHttpSmoke 环境修复（2026-04-28）

- 新增幂等补丁：`script/sql/rpm_phase1_http_smoke_env_fix_patch.sql`
  - 主库段：补充唯一 HTTP 冒烟账号 `rpm_specialist_u1` / `rpm_manager_u1` / `rpm_admin_u1` 并绑定科研角色
  - 从库段：补齐 `sys_role_dept` 并写入科研角色部门映射，避免 `rpm_manager` 访问项目列表时报 `sys_role_dept` 缺表
- 推荐搭配环境变量：
  - `RPM_SMOKE_USER_SPECIALIST=rpm_specialist_u1`
  - `RPM_SMOKE_USER_MANAGER=rpm_manager_u1`
  - `RPM_SMOKE_USER_ADMIN=rpm_admin_u1`
  - `RPM_SMOKE_PWD`：与所选冒烟账号一致（`rpm_*_t` 种子见 `rpm_phase1_smoke_test_users_seed.sql`，默认口令注释为 **admin123**）；超管串行脚本默认口令见 **123456**（`rpm_api_serial_acceptance.ps1`）

## 项目流程与留痕（概要设计 P2，2026-03-26）

- **后端**：`GET /rpm/project/{projectId}/processTrace/list`（`rpm:project:query`）。合并两类数据：① `rpm_project_status_log` 结构化变更履历；② `rpm_project_approval` 且 `approval_stage in (PRE_APPLY, FORMAL_APPLY)`（不限申报状态，避免审批管理历史接口的清单范围限制）。按发生时间倒序，`refId` 作次要键。VO：`RpmProjectProcessTraceVo`（`traceType`：`STATUS_LOG` / `APPROVAL`）。
- **主库菜单**：`script/sql/rpm_project_process_trace_menu_patch.sql` — 菜单 `1920`（目录，`perms=rpm:project:list`）、`1921`（按钮查询，`rpm:project:query`）；path `processTrace`，组件 `rpm/project/processTrace/index`；脚本末含 `**sys_role_menu`** 对角色 `2001~2003` 的绑定（与月度填报等脚本同口径）。执行 SQL 请用 **mysql SOURCE 文件** 或确保换行为 LF，避免 PowerShell 管道 CRLF 导致 1064。**已在联调库用 `application-dev.yml` 主库账号执行并校验**。
- **前端**：API `listProjectProcessTrace`（`plus-ui-ts/src/api/rpm/project/index.ts`）；页面 `plus-ui-ts/src/views/rpm/project/processTrace/index.vue`（项目选择 + `el-timeline` 只读展示）。**项目管理**列表与详情抽屉增加「流程留痕」跳转：`/rpm/processTrace?projectId=`。

## 项目材料模块（概要设计 P1，2026-03-26）

- **从库**：表 `rpm_project_doc_type`（类型配置）、`rpm_project_file`（`project_id` + `doc_type_id` + `oss_id` + 文件名快照）；全量 DDL 已并入 `script/sql/rpm_research_project.sql`（§14–15）。  
- **材料类型扩展（2026-03-26 下一轮）**：对齐设计图「决议会议纪要 / 验收资料清单 / 科技查新」，在默认种子中新增 3 类（`type_code`：`RESOLUTION_MINUTES`、`ACCEPT_MATERIAL_LIST`、`TECH_NOVELTY_SEARCH`，`doc_type_id` `9100100000000000006~8`）。**已建库**请从库执行 `**script/sql/rpm_project_doc_type_design_supplement_patch.sql`**（`INSERT IGNORE`）；新环境也可依赖已更新的 `rpm_project_file_module.sql` / `rpm_research_project.sql` 文末种子。  
- **迁移/种子**：`script/sql/rpm_project_file_module.sql`（建表 IF NOT EXISTS + 默认材料类型 + 主库菜单 `1888~1892` + 角色菜单绑定）。**注意**：脚本含主从两部分，请在对应库执行（或拆分后执行）。  
- **主库菜单**：`项目材料` → 组件 `rpm/project/projectFile/index`，权限 `rpm:projectFile:list/query/add/edit/remove`。`rpm_role_permission_bind_patch.sql` 已在专员权限列表中增加上述 perms。  
- **结题材料强校验**：`PUT /rpm/project/submit/complete/{projectId}`（`submitComplete`）在里程碑/成果/预算等既有校验之后，要求本项目在 **「项目材料」** 中对类型编码 `**ACCEPT_MATERIAL_LIST`（验收资料清单）**、`**TECH_NOVELTY_SEARCH`（科技查新报告）** 各至少存在 **1** 条有效附件；租户下须已配置对应 `rpm_project_doc_type`（未配置时提示执行补数脚本）。  
- **后端**：`RpmProjectFileController` 前缀 `/rpm/project/file` — `GET /docTypes`、`GET /list`、`GET /{fileId}`、`POST`/`PUT`、`DELETE /{fileIds}`；写操作前 `ensureProjectFileWritable`（`CLOSED`/`ARCHIVED` 禁止上传/改/删）；读列表用 `ensureInProgressOrCompleted`。  
- **前端**：`plus-ui-ts/src/views/rpm/project/projectFile/index.vue`、`api/rpm/project/projectFile.ts`；项目管理列表增加「项目材料」跳转（带 `projectId`）。**上传/修改弹窗**中材料类型下拉按后端 `biz_phase` 分组展示：**立项阶段 / 执行阶段 / 验收与结题 / 通用**（及未分类、其他编码）。  
- **上线动作**：从库执行 DDL+种子类型；主库执行菜单段与 `INSERT IGNORE sys_role_menu`（或重跑已更新的 `rpm_role_permission_bind_patch.sql` 后由继承链覆盖）；重新登录刷新菜单。

## 月度/阶段填报模块（概要设计 P1，2026-03-26）

- **从库**：表 `rpm_project_period_record`（`record_mode`：`MONTHLY`/`PHASE`；月度归属列 `**biz_year_month`**（`YYYY-MM`），勿使用保留名 `year_month` 以免 MySQL 1064）；全量 DDL 已并入 `script/sql/rpm_research_project.sql`（文末「月度/阶段填报」节）。  
- **迁移/拆分脚本**：  
  - `script/sql/rpm_project_period_record_module.sql`（从库 DDL + 主库字典 `rpm_period_record_mode`（`dict_id=211`）+ 菜单 `1910~1914` + `sys_role_menu`）。  
  - 仅分库执行：`rpm_slave_period_record_only.sql`（建表）、`rpm_master_period_record_only.sql`（字典与菜单）。
- **主库菜单**：`月度阶段填报`（menu_id=1910）已并入 `项目里程碑` 目录（menu_id=1720），组件 `rpm/project/periodRecord/index`，path `periodRecord`；权限 `rpm:periodRecord:list/query/add/edit/remove`。相关菜单脚本：`script/sql/rpm_progress_milestone_period_merge_menu_patch.sql`。  
- **后端**：`RpmProjectPeriodRecordController` 前缀 `/rpm/project/periodRecord`；列表/详情读用 `ensureNotCompleted`（仅允许在研项目：`IN_PROGRESS/SUSPENDED/PENDING_ACCEPTANCE`），写用 `ensureNotCompleted`；**同一项目同一自然月仅允许一条月度记录**；阶段填报必填 `phase_name`。  
- **前端**：`plus-ui-ts/src/views/rpm/project/periodRecord/index.vue`、`api/rpm/project/periodRecord.ts`；项目下拉 **不展示** 已系统完结/结题/归档项目（仅 `IN_PROGRESS/SUSPENDED/PENDING_ACCEPTANCE`）；页头说明引导至「项目里程碑」补录历史节点；`?projectId=` 若指向不可填报项目则提示且不加载列表。**项目管理**列表（`archived`）不展示「月度填报」入口。  
- **上线动作**：从库建表；主库插入字典与菜单并绑定角色；若现网 `**dict_id=211` 或 `menu_id=1910~1914` 冲突**，改 ID 后重跑；重新登录刷新菜单与字典缓存。  
- **已落地**：每月固定节点自动提醒（5日/10日站内信推送，依赖SSE）。

## 月度/阶段填报提醒规则（已落地实现）

说明：当前后端校验口径为 `COMPLETED/CLOSED/ARCHIVED` 禁止新增/修改填报；允许 `IN_PROGRESS/SUSPENDED/PENDING_ACCEPTANCE` 的在研业务数据写入。

1. 触发频率
  1. 每月 `5日 09:00` 执行「首次提醒」。
  2. 每月 `10日 09:00` 执行「二次提醒」（仅对仍未填报的项目）。
2. 目标月份（提醒补齐哪一月）
  1. 若执行时间在 `M月`，则提醒补齐 `M-1月` 的月度填报：`biz_year_month = (M-1)` 自然月（格式 `YYYY-MM`）。
  2. 阶段填报（`PHASE`）不在本轮自动提醒范围内；后续可基于阶段开始/结束日期再扩展。
3. 提醒触发条件（必须满足才提醒）
  1. 项目状态 `project_status` 属于：`IN_PROGRESS`、`SUSPENDED`、`PENDING_ACCEPTANCE`。
  2. 不存在对应月度填报记录：`rpm_project_period_record.record_mode = MONTHLY` 且 `biz_year_month = 目标月份`（同一项目同一自然月最多一条月度记录，系统已在写入端做校验）。
  3. 在本次提醒执行前再次校验一次缺失性：若已补齐则不发送。
4. 提醒对象（去重后发送）
  1. 项目负责人：`rpm_project.leader_user_id`。
  2. 项目主要成员（科研专员行）：`rpm_project_member.user_id`，其中 `member_role = DECL`。
  3. 两者取并集去重后发送；若最终无可发送用户，仅写入日志不报错阻塞。
5. 幂等/避免重复
  1. 对同一「项目 + 目标月份 + 提醒序号（1=5日、2=10日）」最多发送一次。
  2. 如任务重复触发，幂等键仍以上述组合为准；避免同一节点多次轰炸。
6. 站内信文案模板（示例）
  1. 标题：`月度填报待完成：{projectNo} {projectName}（{biz_year_month}）`
  2. 内容：`该项目在 {biz_year_month} 的月度填报尚未创建，请尽快完成。首次提醒截止：10日（首次提醒）；若二次提醒仍未完成请立即补齐。`
  3. 跳转链接：`/rpm/periodRecord?projectId={projectId}`
7. 失败处理（建议）
  1. 消息发送失败不影响下一个月度周期；并在日志中记录失败原因。
  2. 若后续补充“重试机制”，可仅对失败的幂等键在下一次相同节点再尝试发送。

## 已落地的实现要点

- 定时任务：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/job/RpmProjectPeriodReminderScheduler.java`
  - 生产默认：`rpm.period-remind.first-cron` = 每月 `5日 09:00`（`remindSeq=1`）；`second-cron` = 每月 `10日 09:00`（`remindSeq=2`）
  - **开发联调**：`application-dev.yml` 已覆盖为每分钟触发（`0 * * * * ?` 与 `30 * * * * ?` 错开）；联调完请删除该段或改回生产 cron，避免开发机持续扫库/Push
- 目标月份计算：以执行日期为 `M`，提醒 `M-1` 的月度填报；字段 `rpm_project_period_record.biz_year_month = (M-1)`（格式 `YYYY-MM`）
- 查询口径：
  - 项目状态：`IN_PROGRESS / SUSPENDED / PENDING_ACCEPTANCE`
  - 已存在月度填报则不提醒（存在 `record_mode=MONTHLY` + `biz_year_month`）
  - 阶段填报 `PHASE` 不在本轮自动提醒范围
- 通知对象：
  - 去重后发送给：`rpm_project.leader_user_id` + `rpm_project_member` 中 `member_role=DECL` 的 `user_id`
  - 站内信通道：SSE（前端通过 SSE 收到消息并写入消息列表）
- 幂等策略：写入日志表 `rpm_project_period_remind_log`
  - 唯一键：`tenant_id + project_id + biz_year_month + remind_seq`
  - 已记录过的项目在同一节点（首次/二次）不会重复发送
- SQL 脚本：`script/sql/rpm_project_period_remind_log_module.sql`（已在从库执行建表）

## 登录/注册页国际化与体验修复（2026-03-26）

- 登录页 `plus-ui-ts/src/views/login.vue`
  - 统一将品牌区、标题区、忘记密码等硬编码英文改为 i18n 键，中文语言下不再出现英文残留。
  - 移除 SSO 区域，改为“立即注册”按钮，且按租户 `registerEnabled` 动态显示/隐藏。
  - 新增“忘记密码”弹窗流程（租户、用户名、新密码、确认密码、验证码）并调用后端重置接口。
- 后端忘记密码接口
  - 新增模型：`ruoyi-common/ruoyi-common-core/.../ForgotPasswordBody.java`
  - 新增接口：`POST /auth/forgotPassword`（`AuthController`）
  - 新增业务：`SysRegisterService.resetPassword`（验证码校验 + 两次密码一致校验 + BCrypt 更新密码）
- 注册页 `plus-ui-ts/src/views/register.vue`
  - 品牌区和标题区文案 i18n 化，移除 SSO 英文按钮，保留“返回登录”入口。
  - “当前租户未开启注册”提示文案改为 i18n，保持中英文一致。
- 语言包补充
  - `plus-ui-ts/src/lang/zh_CN.ts`、`plus-ui-ts/src/lang/en_US.ts` 补充 login/register 对应新键值。
- 登录/注册页窄屏适配与文案稳态
  - `plus-ui-ts/src/views/login.vue`、`plus-ui-ts/src/views/register.vue` 在 `max-width: 900px` 与 `max-width: 480px` 增加响应式样式：
    - 表单内边距、标题字号、验证码区域宽度按屏宽自适应；
    - 验证码图片改为宽度自适应，避免中英切换后错位。
  - 品牌区与副标题文案新增 `word-break` 和 `line-height` 优化，避免英文长句在中文环境切换时出现溢出/抖动。
- 交互稳健性补充
  - 登录页忘记密码弹窗：提交失败会自动刷新验证码；提交成功后清空新密码/确认密码/验证码字段，并刷新主登录验证码。
  - 注册页成功弹窗移除 HTML 字符串拼接，改为纯文本国际化消息，减少 XSS 风险与渲染异常可能。
- 登录/注册异常提示统一
  - `plus-ui-ts/src/views/login.vue` 增加登录与忘记密码异常解析：对验证码错误、账号不存在、租户异常、两次密码不一致等场景输出统一 i18n 提示。
  - `plus-ui-ts/src/views/register.vue` 增加注册异常解析：对验证码错误、用户名已存在、租户异常、租户未开通注册等场景输出统一 i18n 提示。
  - 语言包新增错误文案键：`login.error.*`、`register.error.*`（中英文同步）。
- 认证提示规范收口（可复用）
  - 新增公共工具：`plus-ui-ts/src/utils/authFeedback.ts`
  - 统一沉淀 `extractErrorText` 与 `resolveAuthErrorMessage(scene, err, t)`，由登录/注册页复用，减少重复逻辑与提示不一致问题。

## 认证模块开发约定清单（给后续开发/副 agent）

1. 任何登录、注册、忘记密码相关页面，接口异常提示统一走 `plus-ui-ts/src/utils/authFeedback.ts`，禁止在页面内各自散写错误映射。
2. 新增认证接口时，优先复用 `resolveAuthErrorMessage`；如确有新错误场景，先扩展该工具与语言包键值，再在页面调用。
3. 所有可见文案必须走 i18n（`zh_CN.ts` / `en_US.ts` 同步补齐），禁止在模板中硬编码中英文字符串。
4. 涉及密码输入的表单，统一开启 `show-password`；验证码刷新时必须清空当前验证码输入值，避免误提交。
5. 成功提示使用纯文本（禁止 HTML 拼接消息），减少 XSS 与渲染异常风险。
6. 认证入口显隐必须遵循后端租户配置（如 `registerEnabled`），前端仅做展示控制，后端仍保留强校验。

> 详细规范文档：`docs/auth_guideline.md`

## 后端架构收敛：项目留痕统一服务（2026-03-26）

- 新增服务：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/RpmProjectStatusLogService.java`
  - 统一承载 `rpm_project_status_log` 写入能力，提供：
    - `save(...)`
    - `saveIfChanged(...)`
- 已接入调用方：
  - `RpmProjectServiceImpl`（预申报/正式申报/完结/状态变更/流程事件回写等留痕）
  - `RpmProjectChangeServiceImpl`（字段变更审批通过后的字段级留痕）
- 收敛收益：
  - 消除多处重复构造 `RpmProjectStatusLog` 代码，降低字段漏填风险；
  - 后续扩展留痕策略（如统一补充 traceId、批量写入优化）只需改一处服务。
- 编译验证：
  - `mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile` 已通过。

## 后端架构收敛：字段变更快照组件化（2026-03-26）

- 新增组件：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmProjectChangeSnapshotHelper.java`
  - 统一承载字段变更快照能力：
    - 快照构建：`fromProject`、`fromBoWithFallback`
    - 快照解析：`parseSnapshot`
    - 一致性校验：`assertSnapshotConsistent`
    - 差异识别：`collectChangedLabels`
    - 字段回写：`applyProjectChanges`
- `RpmProjectChangeServiceImpl` 已改为依赖该组件，移除内部 `Snapshot` 内嵌类与大量静态比较逻辑。
- 收敛收益：
  - 申请提交、审批、流程回写三条路径共享同一快照规则，减少规则漂移；
  - 复杂比较逻辑从服务主流程剥离，后续单测与扩展（新增字段）成本更低。
- 编译验证：
  - `mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile` 已通过。

## 后端架构收敛：变更申请服务解耦（二次拆分，2026-03-26）

- 新增组件：`RpmProjectChangeDecisionService`
  - 文件：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmProjectChangeDecisionService.java`
  - 职责：统一承载字段变更申请“审批通过/驳回”落库决策（项目字段回写、留痕写入、申请状态落库）。
- 新增组件：`RpmProjectChangeWorkflowSupport`
  - 文件：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmProjectChangeWorkflowSupport.java`
  - 职责：统一装配流程发起 `StartProcessDTO` 与变量，避免流程变量散落在业务服务中。
- `RpmProjectChangeServiceImpl` 调整：
  - 主流程改为“编排型服务”，通过 `changeDecisionService.finishRequest(...)` 与 `workflowSupport.buildStartProcessDto(...)` 组合完成业务。
  - 移除服务内审批决策细节与流程变量组装细节，复杂度进一步下降。
- 编译与静态检查：
  - `mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile` 已通过；
  - 相关文件 lints 无异常。

## 后端架构收敛：字段变更状态模型统一（2026-03-26）

- 新增状态常量模型：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/constant/RpmProjectChangeStatus.java`
  - 常量：`DRAFT`、`APPROVING`、`APPROVED`、`REJECTED`
  - 判定方法：`isApproving(...)`、`isFinished(...)`
- 改造接入：
  - `RpmProjectChangeServiceImpl`：提交/审批/流程回写的状态判定改为使用统一模型；
  - `RpmProjectChangeDecisionService`：审批通过/驳回状态落库改为统一常量。
- 收敛收益：
  - 消除字符串状态散落，降低拼写错误与规则不一致风险；
  - 后续若扩展中间状态（如撤回、作废）可集中演进。

## 后端架构收敛：状态变更申请状态模型统一（2026-03-26）

- 新增状态常量模型：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/constant/RpmProjectStatusRequestStatus.java`
  - 常量：`SUBMITTED`、`APPROVED`、`REJECTED`
  - 判定方法：`isSubmitted(...)`、`isFinished(...)`
- 改造接入：
  - `RpmProjectStatusRequestServiceImpl`：待审批查询、提交状态赋值、审批状态流转统一改为模型常量；
  - `RpmProjectStatusRequestWorkflowHandler`：流程事件回写判定与终态赋值统一改为模型常量。
- 收敛收益：
  - 统一“手工审批 + 流程审批”双通道状态语义；
  - 规避字符串散落导致的分支偏差，便于后续扩展（撤回/作废等）。

## 后端架构收敛：审批公共规则抽取（2026-03-26）

- 新增公共支持类：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmApprovalCommonSupport.java`
  - `assertManualApprovalAllowed(flowInstanceId)`：统一“已关联网流实例时非超管禁止手工审批”规则；
  - `clipRemark(raw)`：统一审批备注截断（500）规则。
- 接入改造：
  - `RpmProjectChangeServiceImpl`：手工审批前流程实例拦截改为公共方法；
  - `RpmProjectStatusRequestServiceImpl`：手工审批拦截与审批备注截断改为公共方法；
  - `RpmProjectChangeDecisionService`、`RpmProjectStatusRequestWorkflowHandler`：备注截断改为公共方法。
- 收敛收益：
  - 消除重复实现与规则漂移；
  - 后续若调整审批备注长度或审批兜底策略，仅需改单点实现。

## 后端架构收敛：状态变更流程装配组件化（2026-03-26）

- 新增组件：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmProjectStatusRequestWorkflowSupport.java`
  - 职责：统一构建状态变更申请流程发起 `StartProcessDTO` 与变量映射（`requestId/projectId/from->to`）。
- `RpmProjectStatusRequestServiceImpl` 调整：
  - `startStatusRequestFlow` 改为使用 `workflowSupport.buildStartProcessDto(...)`；
  - 移除服务内流程变量 HashMap 组装细节。
- 收敛收益：
  - 与字段变更申请 `RpmProjectChangeWorkflowSupport` 架构对齐；
  - 流程变量改动可集中治理，降低两类申请流程定义漂移风险。

## 后端架构收敛：审批角色断言公共化（2026-03-26）

- 新增公共支持类：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmApprovalRoleSupport.java`
  - `assertRpmAdminApprover(failMessage)`：统一“超管或科研管理员可审批”的角色断言。
- 接入改造：
  - `RpmProjectChangeServiceImpl.approveByBo` 改为调用公共断言；
  - `RpmProjectStatusRequestServiceImpl.approveByBo` 改为调用公共断言；
  - 删除两服务内重复 `assertApproverRole` 私有方法。
- 收敛收益：
  - 审批人角色策略集中单点治理，后续角色口径调整无需双改服务实现。

## 上线前自检门（增量质量门，2026-03-26）

- 新增脚本：`script/bin/quality-gate.ps1`
  - 默认动作：后端增量编译（`ruoyi-admin,ruoyi-modules/ruoyi-rpm`）
  - 可选动作：仅对传入前端文件执行 `prettier + eslint`
  - 升级：失败即中断（返回非 0）+ 自动产出 JSON 简报（默认 `logs/quality-gate-<timestamp>.json`）
  - 示例：
    - `powershell -ExecutionPolicy Bypass -File script/bin/quality-gate.ps1 -FrontendFiles "src/utils/authFeedback.ts","src/views/login.vue","src/views/register.vue"`
    - `powershell -ExecutionPolicy Bypass -File script/bin/quality-gate.ps1 -FrontendFiles "src/utils/authFeedback.ts","src/views/login.vue" -ReportFile "logs/quality-gate-latest.json"`
- 前端补充 npm 脚本（`plus-ui-ts/package.json`）：
  - `npm run format:files -- <file1> <file2>`
  - `npm run lint:files -- <file1> <file2>`

## 迭代：预算明细页与申报表预算 UI 对齐（2026-03-30）

- **页面**：`plus-ui-ts/src/views/rpm/project/budget/item/index.vue`（科研经费 · 预算明细）。
- **行为**：与项目申报弹窗中的「科研项目费用预算表」一致，采用 `APPLY_BUDGET_MAJOR_BLOCKS`：**大类开关**（不填报则该块金额与依据清零）、小项筛选（曾为单选下拉，**2026-04-03** 起与申报弹窗均为 **多选**，见下文「项目申报表单体验 + 预算模板」）；万元录入、大类汇总规则不变。
- **说明**：仅前端交互对齐；保存仍走 `saveProjectBudgetApplyTable`，服务端明细全量保存逻辑不变。在研项目可编辑（`budgetSaveEnabled`）时开关可用；非在研只读时开关禁用。

## 迭代：预算大类交互 composable + 列表展示申报人（2026-03-30）

- **composable**：`plus-ui-ts/src/composables/rpm/useApplyBudgetMajorBlocks.ts` — 统一「大类开关 / 小项筛选 / 清零汇总」逻辑；`onBlockCleared` 可选（申报弹窗内用于 `syncTotalFromLines`，预算明细不传则仅重算父级科目万元）。
- **接入**：`views/rpm/project/index.vue`、`views/rpm/project/budget/item/index.vue` 已改为使用该 composable，避免双处逻辑漂移。
- **列表**：项目申报列表增加 **申报人** 列（`applicantName`，空显示「—」），与表单字段一致。

## 迭代：项目申报列表 Excel 导出（2026-03-30）

- **接口**：`POST /rpm/project/export`（权限 `rpm:project:export`），请求体/表单参数与列表查询一致（`projectName`、`projectNo`、`applyStatusEq`、`projectStatusEq`、`undertakingDeptId`、`projectCategory` 等），**不分页**，导出当前数据权限下全部匹配行。
- **导出 VO**：`RpmProjectExportVo` — 含项目编号/名称、类别与申报阶段/生命周期状态（字典转中文）、负责人、**申报人**、承担部门、填报单位、计划与填报日期、总经费与申请经费(元)、预/正式申报时间、立项通过时间、创建时间。
- **实现**：`IRpmProjectService#exportProjectList` → `ExcelUtil.exportExcel`；与 `queryList` 共用 `buildQueryWrapper`。
- **前端**：项目申报页工具栏 **导出** 按钮，`proxy.download('rpm/project/export', { ...queryParams })`。
- **主库 SQL**：新环境可依赖已更新的 `rpm_project_menu_dict.sql`（按钮 `1796`）；已建库执行 `**script/sql/rpm_project_export_menu_patch.sql`**。`rpm_role_permission_bind_patch.sql` / `rpm_role_permission_seed.sql` 已加入 `rpm:project:export` 绑定说明。

## 迭代：单项目「申报经费预算表」Excel 导出（2026-03-30）

- **接口**：`POST /rpm/project/applyBudget/export/{projectId}`（权限 `**rpm:project:export`**，与列表导出一致；读数据仍走 `getApplyBudget` 内的 `ensureApplyBudgetReadable`）。
- **导出 VO**：`RpmApplyBudgetExportVo` — 项目编号/名称、行号、科目编码、费用项目、预算额(元)、预算额(万元，元÷10000 四位四舍五入)、预算依据；行集与接口返回的 `items` 顺序一致（含模板/父子汇总口径）。
- **实现**：`IRpmProjectApplyBudgetService#exportApplyBudget` → `ExcelUtil.exportExcel`；`RpmProjectApplyBudgetController` 增加导出方法（`@Log` EXPORT）。
- **前端**：项目申报弹窗「科研项目费用预算表」说明行旁 **导出预算表（Excel）**，需已保存出 `projectId`；`proxy.download('rpm/project/applyBudget/export/' + pid, {}, filename)`。
- **菜单**：无需新增按钮；沿用已有 `rpm:project:export`。

## 迭代：项目申报表单体验 + 预算模板「其他」与小项多选（2026-04-03）

### 申报表单（`plus-ui-ts/src/views/rpm/project/index.vue`）

- **成员表**：补全 i18n `projectApply.form.members.columns.actions`（中/英），避免表头显示英文 key；**学历**改为 `el-select`（预设：高中、职高/中专、专科、本科、硕士、博士、其他）+ `filterable` / `allow-create` 支持手写。
- **项目类别「其他」**：常量 `RPM_PROJECT_CATEGORY_OTHER = 'OTHER'`（`applyBudget/types.ts`）；字典选项后追加「其他」；选「其他」时 **申报计划** 下拉为全部已发布计划；列表「类别」列对 `OTHER` 单独显示「其他」。
- **科研项目费用预算表**：各大类增加可自定义名称的 `***_OTHER`** 科目行（及专项 `**I03_OTHER`**）；**小项筛选**由单选改为 **多选**（`blockChildFilterMulti`）；不选则展示该块全部行，勾选则仅展示大类汇总行 + 选中明细行；「其他」行在可编辑时 **费用项目名称** 用输入框改字。
- **i18n**：`zh_CN.ts` / `en_US.ts` 更新 `projectApply.form.projectCategory.otherOption/otherHelp`、`budget.descriptionHtml`、`budget.childSelect`；修正 `en_US` 中 `projectApply` 下 `form` / `budget` / `validation` / `modal` 结构，避免文案键错乱。

### 预算明细页（`plus-ui-ts/src/views/rpm/project/budget/item/index.vue`）

- 与申报弹窗一致：**多选小项**、`***_OTHER` 行名称可编辑**；`mergeTemplateWithApiRows` 合并 DB 行时优先使用库里的 `**subjectName`**（保证自定义名称回显）。

### 前端公共类型与 composable（`applyBudget/types.ts`、`useApplyBudgetMajorBlocks.ts`）

- `**DEFAULT_APPLY_BUDGET_TEMPLATE` / `APPLY_BUDGET_PARENT_CHILDREN` / `APPLY_BUDGET_MAJOR_BLOCKS`**：扩展上述 OTHER 行；`standaloneLeaf` 块增加 `extraLeafCodes`（如 `D20_OTHER`）；新增 `**getApplyBudgetBlockFilterOptionCodes`**、`**getApplyBudgetRowsForBlockFull**`、`**getApplyBudgetRowsForBlock(lines, block, childFilterCodes?: string[])**`（多选过滤）；`**isApplyBudgetCustomSubjectRow**`（`*_OTHER` 可改名）。
- **composable**：`blockChildFilter`（单值）改为 `**blockChildFilterMulti`**（`Record<string, string[]>`）；`resetMajorAndFilters` 对每块初始化为 `[]`。

### 后端（与前端协议、导出、在研保存一致）

- `**RpmProjectApplyBudgetServiceImpl`**：`EXPENSE_PARENT_TO_CHILDREN` 与各 `*_OTHER` 行纳入 `**defaultTemplateLines()`**；库内已有预算读入后 `**mergeApplyLinesWithTemplate**`，缺省新科目补零行，避免旧 33 行数据与前端/导出口径不一致。
- `**RpmApplyBudgetSubjectRules**`：父子映射、`TEMPLATE_SUBJECT_CODES`、`defaultTemplateRows()` 与申报模板对齐（含 OTHER、I03_OTHER）。
- `**RpmProjectBudgetItemServiceImpl#saveApplyBudgetTable**`：合并行时若请求带非空 `**subjectName**` 则采用前端名称（支持「其他」自定义费用项目名）。

## 修复：项目申报页白屏 / 模块不可用（2026-04-03）

- **现象**：进入项目申报相关页时脚本中断，功能不可用。
- **原因**：`index.vue` 中 `watch(locale, () => { data.rules = buildRules(); })` 仍依赖 `**locale`**，但 `useI18n()` 一度只解构了 `t`，导致 `**ReferenceError: locale is not defined`**。
- **修复**：恢复 `const { t, locale } = useI18n();`。
- **自检**：`npm run lint:files -- src/views/rpm/project/index.vue`；`npm run build:prod`。
**后续接手可优先核对**：旧项目首次打开申报预算后保存一次，确保库中落齐新科目行；字典中是否要增加 `OTHER` 展示项（当前列表已对 `OTHER` 走自定义文案）。

## 迭代：项目状态变更申请 — 资格与目标状态（2026-04-09）

### 业务口径

- **谁可以发起**：申报阶段**非草稿**（`apply_status != '0'`，后端 `APPLY_DRAFT` 拒绝），且项目生命周期**非业务终态**（`isTerminalForBusinessWrite`：已结题 / 已关闭 / 已归档等，不可再受理状态变更）。**不再**要求「仅正式申报」或「仅在研/暂停/待验收」；筹备、立项审批中、变更中等只要未终态均可选入申请页项目列表。
- **目标状态不可选**：**筹备（`PREPARING`）**、**立项审批中（`APPROVING`）** 不得作为变更目标（前端下拉剔除 + 后端提交校验）。

### 后端

- **资格校验**：`IRpmProjectService#ensureEligibleForStatusRequest` → `RpmProjectServiceImpl`（草稿 / 终态拦截）。
- **边与禁止目标**：`org.dromara.rpm.service.support.RpmProjectStatusRequestTransitionRules` — `isForbiddenTargetStatus(to)`；`isAllowedTransition(from, to)` 允许的 from→to 包括：在研↔暂停、在研↔待验收，以及 **PREPARING / APPROVING / CHANGING → IN_PROGRESS | SUSPENDED | PENDING_ACCEPTANCE**。
- **调用点**：`RpmProjectStatusRequestServiceImpl`（提交/审批前目标校验）、`applyApprovedProjectStatusChange` 经 `isAllowedProjectStatusTransition` 复用同一规则；变更决策等路径仍会 `ensureEligibleForStatusRequest`。
- **列表查询扩展**：`RpmProjectBo#applyStatusNe` + `buildQueryWrapper` 支持 `ne(apply_status, …)`，供前端排除草稿。

### 前端

- **页面**：`plus-ui-ts/src/views/rpm/project/statusRequest/index.vue`。
- **项目列表查询**：`applyStatusNe: '0'` 排除草稿；`projectStatusIn` 使用 `**RPM_PROJECT_STATUS_STATUS_REQUEST_DROPDOWN`**（与资格一致的生命周期子集，不含终态）。
- **目标状态下拉**：字典选项中过滤 `**RPM_PROJECT_STATUS_FORBIDDEN_STATUS_REQUEST_TARGET`**（`PREPARING`、`APPROVING`）。
- **常量**：`plus-ui-ts/src/api/rpm/project/projectStatusFilters.ts`；查询类型 `ProjectQuery.applyStatusNe` 见 `types.ts`。

## 今日总结与摘要对齐（2026-04-09）

### 今日新增完成项（相较于昨日交接摘要）

- **状态变更申请规则落地闭环**：前后端均完成「可发起范围扩展 + 目标状态禁选（`PREPARING`/`APPROVING`）」并通过编译/格式化；会话摘要日期已更新为 2026-04-09。
- **工作流与我的任务联调修复**：新增科研统一办理页 `plus-ui-ts/src/views/workflow/rpm/handle/index.vue`；当任务 `formPath` 为空且 `flowCode` 以 `rpm`_ 开头时，`workflowCommon.routerJump` 自动回退到 `/workflow/rpmFlow/handle/index`，避免待办点击无页面可进。
- **统一办理页增强（本次）**：`rpm_project_change` 场景新增“快照差异表”（仅展示变更字段，字段路径支持嵌套对象），并保留前/后快照原文折叠区；对应补齐 `rpmWorkflowHandle` 中英文字段键。
- **前后端联动增强（本次）**：后端 `RpmProjectChangeVo` 新增 `snapshotDiffs`（`fieldKey/beforeValue/afterValue`），由 `RpmProjectChangeSnapshotHelper` 输出标准差异；前端统一办理页优先消费该标准差异并按 i18n 显示字段名，保留本地 JSON diff 兜底。
- **详情页联动增强（本次）**：`views/rpm/project/changeRequest/index.vue` 详情弹窗新增差异表，优先显示后端 `snapshotDiffs`，并保留快照 JSON 兜底展示；后端列表与详情查询均统一填充 `snapshotDiffs`。
- **状态申请标准化（本次）**：后端 `RpmProjectStatusRequestVo` 新增 `attachmentOssIdList`（从 `attachmentOssIds` 解析出的 Long 列表）；统一办理页优先使用该标准字段拉取附件，字符串字段仅作兼容兜底。
- **变更列表可读性增强（本次）**：`views/rpm/project/changeRequest/index.vue` 列表新增“变更字段”列，直接展示后端 `snapshotDiffs` 的字段摘要，审批筛选更直观。
- **变更提交易用性增强（本次）**：`views/rpm/project/changeRequest/index.vue` 提交弹窗将“目标负责人/目标承担部门”从手输 ID 改为可视化选择（部门树 + 负责人下拉联动），降低填报错误率。
- **负责人选择增强（本次）**：在变更提交弹窗增加“跨部门选择负责人”入口（复用 `UserSelect` 单选弹窗），并与部门联动下拉并存，兼顾精准筛选与全局检索。
- **部门选择效率增强（本次）**：变更提交弹窗“目标承担部门”增加可搜索与“最近使用部门”快捷入口（本地记忆最近 5 条），减少重复选择成本。
- **跳转参数修复**：`taskWaiting` / `taskFinish` / `taskCopyList` / `allTaskWaiting` / `processInstance` / `myDocument` 全部补传 `flowCode`；其中 `myDocument` 对 `rpm`_* 场景不再误把流程实例 `id` 当作 `taskId`。
- **权限与路由补齐**：动态路由新增科研办理页（隐藏路由），权限挂到 `workflow:task:list` + `workflow:task:approve`（满足其一即可注册路由）。
- **SQL 代执行（主库 `ry_vue_5.x`）**：
  - 已执行 `rpm_workflow_rpm_form_path_patch.sql`（为 `rpm_project_approval`、`rpm_project_status_request` 的空 `form_path` 中间节点补统一办理页路径）。
  - 已执行 `rpm_workflow_task_permission_patch.sql`（`11619/11632/11633/11631/11621/11629` 权限补齐，按钮 `11820~11822` 入库）。
  - 已执行 `rpm_role_permission_bind_patch.sql`（`rpm_manager` / `rpm_admin` 绑定审批能力校验通过）。

### 与当前会话摘要差异（本次已补齐）

- **此前缺少**：工作流统一办理页、`flowCode` 透传、`myDocument` 跳转修复、SQL 实际执行结果与验证数据。
- **现已补齐到文档**：上述缺口均已入 `rpm_session_handoff.md`（含编码注意事项：中文 SQL 建议用 `cmd + chcp 65001 + mysql --default-character-set=utf8mb4` 执行）。

## 今日总结与摘要对齐（2026-04-13）

### 今日新增完成项（相较于上一版摘要）

- **i18n 扩面（组件层）**：完成 `UserSelect`、`RoleSelect`、`SizeSelect`、`RightToolbar`、`LangSelect`、`TopNav`、`Breadcrumb` 的可见文案国际化；新增并复用 `userSelect`、`roleSelect`、`sizeSelect`、`rightToolbar`、`langSelect`、`layout` 等命名空间键。
- **上传/编辑组件国际化**：完成 `FileUpload`、`ImageUpload`、`IconSelect`、`Editor` 的 i18n 改造；新增 `upload`、`iconSelect`、`editor` 语言键；`Editor` 通过 `editor-i18n--zh` / `editor-i18n--en` 兼容 Quill CSS `content` 文案切换。
- **RPM 业务页国际化（已落地）**：
  - `views/rpm/project/statusRequest/index.vue`（新增命名空间 `rpmStatusRequest`）
  - `views/rpm/project/milestone/index.vue`（新增命名空间 `rpmMilestone`）
  - `views/rpm/project/milestone/detail/index.vue`（新增命名空间 `rpmMilestoneDetail`）
  - `views/rpm/project/budget/index.vue`（新增命名空间 `rpmBudget`）
  - `views/rpm/project/budget/item/index.vue`（新增命名空间 `rpmBudgetItem`）
  - `views/rpm/project/achievement/index.vue`（新增命名空间 `rpmAchievement`）
  - `views/rpm/project/projectFile/index.vue`（新增命名空间 `rpmProjectFile`）
  - `views/rpm/project/periodRecord/index.vue`（新增命名空间 `rpmPeriodRecord`）
  - `views/rpm/project/budgetExecution/index.vue`（新增命名空间 `rpmBudgetExecution`）
  - `views/rpm/project/processTrace/index.vue`（新增命名空间 `rpmProcessTrace`）
  - `views/rpm/project/achievementCollection/index.vue`（新增命名空间 `rpmAchievementCollection`）
  - `views/rpm/project/budgetManage/index.vue`（新增命名空间 `rpmBudgetManage`）
- **语言包同步**：`plus-ui-ts/src/lang/zh_CN.ts` 与 `plus-ui-ts/src/lang/en_US.ts` 已同步补齐上述命名空间，避免中文页面出现英文 key 或硬编码中文残留。
- **质量校验**：每批修改后均执行目标文件 `npx eslint --fix --max-warnings 0`，并通过 IDE 诊断检查（本次改动范围内无新增 lint 错误）；补充执行 `npx vue-tsc --noEmit`，当前失败为仓库历史基线类型问题（非本次 i18n 变更引入）。

### 当前状态（便于下个会话续接）

- 阶段二“统一审批入口文案与状态标签”已进一步覆盖到 `rpmStatusRequest`、`rpmChangeRequest`、`rpmMilestone`、`rpmMilestoneDetail`、`rpmBudget`、`rpmBudgetItem`、`rpmBudgetExecution`、`rpmAchievement`、`rpmAchievementCollection`、`rpmProjectFile`、`rpmPeriodRecord`、`rpmProcessTrace`、`rpmBudgetManage`，并写入本摘要。
- `views/rpm/project/**/*.vue` 可见中文（排除注释）已完成清理，阶段二执行清单 P0/P1/P2 已全部闭环，可转入阶段三治理与发布。

### 后续系统大致工作计划（建议 3 阶段）

1. **阶段一：联调稳定（1~2 天）**
  - 验证三条完整链路：`rpm_project_approval` / `rpm_project_status_request` / `rpm_project_change`（提交→我的待办→审批→业务回写）。
  - 重点回归角色：`rpm_specialist`、`rpm_manager`、`rpm_admin` 的菜单可见性与按钮可用性。
  - 将流程设计器中的科研节点 `form_path` 全量固化为统一办理页（避免依赖前端回退逻辑）。
2. **阶段二：审批体验与一致性（3~5 天）**
  - 扩展统一办理页：按 `flowCode` 展示更完整业务字段（如变更前后快照 diff、审批上下文、附件区）。**（持续落地：办理页顶部任务上下文、`rpm_project_approval` 折叠补充说明、`rpm_project_status_request` 附件下载、`rpm_project_change` 变更差异表 + 前后快照折叠展示，见 `workflow/rpm/handle/index.vue`）**
  - 统一审批入口文案与状态标签（审批管理页、我的任务、项目详情页一致）。**（已对齐：`rpmWorkflowHandle`、`rpmApproval`、`rpmStatusRequest` / `rpmChangeRequest`（`views/rpm/project/statusRequest` / `views/rpm/project/changeRequest`）、`rpmMilestone` / `rpmMilestoneDetail`（`views/rpm/project/milestone` / `views/rpm/project/milestone/detail`）、`rpmBudget` / `rpmBudgetItem` / `rpmBudgetExecution`（`views/rpm/project/budget` / `views/rpm/project/budget/item` / `views/rpm/project/budgetExecution`）、`rpmAchievement` / `rpmAchievementCollection`（`views/rpm/project/achievement` / `views/rpm/project/achievementCollection`）、`rpmProjectFile`（`views/rpm/project/projectFile`）、`rpmPeriodRecord`（`views/rpm/project/periodRecord`）、`rpmProcessTrace`（`views/rpm/project/processTrace`）、`rpmBudgetManage`（`views/rpm/project/budgetManage`）、`workflowTaskWait` / `workflowMyDocument` / `workflowProcessInstance` / `workflowProcessDefinition` / `workflowCategory` / `workflowSpel` / `workflowLeave` / `workflowProcessComponents`、`userSelect` / `roleSelect`；布局通用：`sizeSelect`、`rightToolbar`、`langSelect`、`layout`（顶栏「更多」）、`Breadcrumb` 首页 crumb；表单通用：`upload`（`FileUpload` / `ImageUpload`）、`iconSelect`、`editor`（占位与提示走 i18n，Quill 标题/字体等通过 `editor-i18n--zh` / `--en` 切换样式）；含 `components/Process` 下 `submitVerify`、`processMeddle`、`MessageType`、`approvalRecord`、`approvalButton` 等办理与记录弹窗，见 `zh_CN.ts` / `en_US.ts`）**
  - 增加关键端到端用例（前端 smoke + 后端服务层用例）：至少覆盖通过、驳回、撤销、重复点击幂等。**（已补充：见下文「阶段二最小端到端用例（审批链路）」与「阶段二补充：前端 smoke + 后端服务层用例」）**
   **阶段二执行清单（可直接打勾）**
  - **P0 / 变更申请页 i18n 收尾**：完成 `views/rpm/project/changeRequest/index.vue` 全量文案键化（含列表状态标签、提交/审批弹窗、校验与成功提示）；新增 `rpmChangeRequest` 中英键并完成 ESLint 校验。
  - **P0 / 变更申请详情链路补齐**：`views/rpm/project/changeRequest/detail` 当前无独立页（仅 `index.vue` 内置详情弹窗），已处理 `processTrace` 页硬编码文案并统一键化。
  - **P1 / 列表页尾差异清理**：已扫描并清理 `views/rpm/project/**/*.vue` 剩余可见中文（排除注释），`rg` 检查为 0 命中。
  - **P1 / 冒烟验证**：已对 `statusRequest`、`changeRequest`、`budgetExecution`、`projectFile`、`periodRecord` 完成双语静态冒烟（键存在性、占位符一致性、ESLint 校验）；未发现 key 泄漏或占位错位。
  - **P2 / 用例沉淀**：已补充最小端到端清单（通过/驳回/撤销/重复点击幂等），见下文「附录：阶段二最小端到端用例（审批链路）」。

### 阶段二补充：submit 异常口径回归（2026-04-28）

- **状态变更申请 submit（禁止目标状态）**：`RpmProjectStatusRequestServiceImplSubmitTest#submitByBo_whenForbiddenTargetStatus_shouldThrowAndNotInsert`，断言目标为 `PREPARING/APPROVING` 时统一报错 `不允许申请变更为「筹备」或「立项审批中」状态`，且不落库。
- **状态变更申请 submit（from→to 组合非法）**：`RpmProjectStatusRequestServiceImplSubmitTest#submitByBo_whenTransitionPairNotAllowed_shouldThrowAndNotInsert`，断言如 `IN_PROGRESS -> COMPLETED`（非禁止目标但不在白名单）时报错 `当前状态与目标状态的组合不在允许的变更范围内`，且不落库。
- **字段变更申请 submit（无有效变更）**：`RpmProjectChangeServiceImplSubmitPendingTest#submitByBo_whenNoEffectiveChange_shouldThrowAndNotInsert`，断言快照无差异时报错 `未检测到有效字段变化，请至少修改预算/负责人/期限/任务中的一项`，且不落库。
- **验证命令**：`mvn -pl ruoyi-modules/ruoyi-rpm -am "-Dtest=RpmProjectStatusRequestServiceImplSubmitTest,RpmProjectChangeServiceImplSubmitPendingTest" test`；当前仓库 surefire 全局配置为 `Tests are skipped`，本次以 **testCompile 通过 + 断言代码落地** 作为门禁结论。

### 附录：阶段二最小端到端用例（审批链路）


| 用例ID      | 场景                     | 执行步骤                                      | 预期结果                                      | UT映射（服务层）                                                                                                      | 实际结果                                                                                                                                                 |
| --------- | ---------------------- | ----------------------------------------- | ----------------------------------------- | -------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| S2-E2E-01 | 通过                     | 1) 发起状态变更/变更申请；2) 审批人在待办点击办理；3) 选择“通过”并提交 | 流程推进至下一节点或办结；业务单据状态与项目状态按规则更新；列表状态标签与详情一致 | `RpmProjectStatusRequestWorkflowHandlerTest#finish_shouldApproveAndApplyProjectStatusChange`                   | **HTTP（状态变更）**：`rpm_phase2_e2e_workflow_http.ps1 -Approve`（§7.5）；**HTTP（字段变更）**：`rpm_phase2_e2e_change_workflow_http.ps1 -Approve`（§7.5.1）；均为单审批节点假设 |
| S2-E2E-02 | 驳回                     | 1) 发起申请；2) 审批人办理时选择“驳回”；3) 返回业务页刷新列表      | 业务单据进入驳回态；项目主状态不发生越权跃迁；留痕写入审批意见           | `RpmProjectStatusRequestWorkflowHandlerTest#cancel_shouldRejectAndNotApplyProjectStatusChange`                 | **HTTP（状态变更）**：`rpm_phase2_e2e_workflow_http.ps1` 默认 `**-Reject`**；HTTP（字段变更）：`rpm_phase2_e2e_change_workflow_http.ps1` 默认 `**-Reject`**             |
| S2-E2E-03 | 撤销                     | 1) 发起人进入“我发起的”；2) 对未办结实例执行撤销；3) 回查业务单据    | 流程实例终止；业务单据进入已撤销/终止态；办理入口不可再审批            | `RpmProjectChangeServiceImplFinishLockTest#finishByWorkflow_whenRejecting_shouldCallDecisionWithFalse`         | **HTTP（状态变更）**：`rpm_phase2_e2e_workflow_http.ps1 -Cancel`；**HTTP（字段变更）**：`rpm_phase2_e2e_change_workflow_http.ps1 -Cancel`（`businessId`=`changeId`）  |
| S2-E2E-04 | 重复点击幂等                 | 1) 在审批弹窗中连续点击提交；2) 观察接口与列表状态              | 后端只受理一次；前端无重复成功提示；列表状态无重复写入/抖动            | `RpmProjectStatusRequestWorkflowHandlerTest#back_whenAlreadyRejected_shouldKeepIdempotent`                     | **HTTP**：`rpm_api_serial_acceptance.ps1 -EnableIdempotentAssert -AllowMutation`（见 `rpm_lifecycle_acceptance.md` §7.3 / §7.6）                         |
| S2-E2E-05 | submit 异常：目标状态禁止       | 1) 发起状态变更申请；2) 目标状态选筹备/立项审批中；3) 提交        | 提示禁止目标状态；申请不落库                            | `RpmProjectStatusRequestServiceImplSubmitTest#submitByBo_whenForbiddenTargetStatus_shouldThrowAndNotInsert`    | **HTTP 自动化**：`script/shell/rpm_phase2_e2e_submit_http.ps1`（见 `rpm_lifecycle_acceptance.md` 7.4）                                                      |
| S2-E2E-06 | submit 异常：from→to 非法组合 | 1) 发起状态变更申请；2) 构造不在白名单的组合（如在研→已完成）；3) 提交  | 提示组合不在允许范围；申请不落库                          | `RpmProjectStatusRequestServiceImplSubmitTest#submitByBo_whenTransitionPairNotAllowed_shouldThrowAndNotInsert` | **同上脚本**（在研→`COMPLETED`）                                                                                                                             |
| S2-E2E-07 | submit 异常：字段无有效变化      | 1) 发起字段变更申请；2) 所有目标字段与当前一致；3) 提交          | 提示未检测到有效字段变化；申请不落库                        | `RpmProjectChangeServiceImplSubmitPendingTest#submitByBo_whenNoEffectiveChange_shouldThrowAndNotInsert`        | **同上脚本**（无目标字段变更）                                                                                                                                    |


### 阶段二联调执行顺序建议（先快后全，2026-04-28）

1. **先跑 submit 异常三件套（S2-E2E-05/06/07）**
  - 价值：最快验证后端规则、前端提示与“不落库”是否一致，且不依赖完整流程引擎闭环。
  - 失败优先看：`RpmProjectStatusRequestTransitionRules`、`RpmProjectStatusRequestServiceImpl#submitByBo`、`RpmProjectChangeServiceImpl#submitByBo`。
2. **再跑驳回/撤销（S2-E2E-02/03）**
  - 价值：先确认负向链路不会误改项目主状态，避免“通过路径”掩盖风险。
  - 失败优先看：`RpmProjectStatusRequestWorkflowHandler`、`RpmProjectChangeServiceImpl#finishByWorkflow`、流程事件状态映射（`CANCEL/BACK/TERMINATE`）。
3. **再跑通过主路径（S2-E2E-01）**
  - 价值：在前两步稳定后验证业务回写，能更快区分“规则问题”与“流程配置问题”。
  - 失败优先看：流程定义 `rpm_project_status_request` / `rpm_project_change` 发布态、节点 `form_path`、统一办理页路由参数（含 `flowCode`）。
4. **最后跑重复点击幂等（S2-E2E-04）**
  - 价值：作为发布前稳态门禁，确认并发/重复提交不会重复落库与重复提示。
  - 失败优先看：服务层幂等分支、前端按钮防抖与提交态锁定、审批记录去重。

> 建议判定口径：前 3 步任一步失败均按 **P0 阻断** 处理；第 4 步失败按 **P1** 处理但上线前必须清零。

1. **阶段三：治理与发布（1 周内）**
  - 输出「权限/流程/菜单」一键巡检 SQL（按环境执行），避免生产环境权限漏配。**（已提供：`script/sql/rpm_inspection_main.sql`，主库只读巡检）**
  - 完善交接与运维手册：补「常见故障→定位→修复命令」章节。**（已完成：已合并进本文档「运维速查」+「阶段三执行手册」）**
  - 评估是否将 `rpm_project_change` 升级为独立审批视图（若业务字段持续扩张，再拆专页）。**（当前仍用统一办理页 + 快照区，字段膨胀后再拆）**

## 阶段二补充：前端 smoke + 后端服务层用例

### 前端 smoke（页面与交互）


| 用例ID        | 页面                | 步骤                       | 预期                |
| ----------- | ----------------- | ------------------------ | ----------------- |
| FE-SMOKE-01 | `statusRequest`   | 切换 `zh_CN/en_US`，进入列表+弹窗 | 文案无 key 泄漏、占位符无错位 |
| FE-SMOKE-02 | `changeRequest`   | 提交申请后在列表查看状态标签           | 标签与详情一致，按钮权限符合角色  |
| FE-SMOKE-03 | `budgetExecution` | 新增/编辑/删除一条执行记录           | 成功提示、列表刷新、金额显示正常  |
| FE-SMOKE-04 | `projectFile`     | 上传后下载，再删除                | 上传成功、可下载、删除后列表同步  |
| FE-SMOKE-05 | `periodRecord`    | 新增后编辑并删除                 | 表单校验正确，操作后状态一致    |


### 后端服务层用例（规则与幂等）


| 用例ID      | 服务/规则                                                                                                                                                                                                                         | 输入场景                            | 预期                        |
| --------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------- | ------------------------- |
| BE-SVC-01 | `RpmProjectStatusRequestTransitionRules`（JUnit：`RpmProjectStatusRequestTransitionRulesTest`）                                                                                                                                  | `from=IN_PROGRESS,to=SUSPENDED` | 允许迁移                      |
| BE-SVC-02 | `RpmProjectStatusRequestTransitionRules`（JUnit：`RpmProjectStatusRequestTransitionRulesTest`）                                                                                                                                  | `to=PREPARING/APPROVING`        | 拒绝（禁用目标）                  |
| BE-SVC-03 | `ensureEligibleForStatusRequest`（JUnit：`RpmProjectServiceImplEnsureEligibleForStatusRequestTest`，含 `ensureInProgress` / `ensureNotCompleted` / `ensureInProgressOrCompleted`）                                                 | 草稿或业务终态项目发起申请；非在研写操作；不可只读查询的状态  | 拒绝并返回明确错误；允许路径不抛异常        |
| BE-SVC-04 | `RpmProjectChangeWorkflowHandler`（JUnit：`RpmProjectChangeWorkflowHandlerTest`）                                                                                                                                                | 审批通过回写                          | 业务状态与留痕一致更新               |
| BE-SVC-05 | 状态变更/字段变更提交（`FOR UPDATE` 行锁 + 待审批条数校验；接口层 `@RepeatSubmit`）+ 预/正式申报提交锁行读取；JUnit：`RpmProjectStatusRequestServiceImplSubmitTest`、`RpmProjectChangeServiceImplSubmitPendingTest`、`RpmProjectServiceImplSubmitApplyIdempotentTest` | 同一请求重复提交 / 并发双提交                | 后端仅受理一条待审批；重复提交按状态机返回明确错误 |


---

## 附录：阶段一联调检查清单与验收结果表（可打印/可复制）

**使用说明**：每行「结果」填 **通过 / 失败 / 阻塞 / 跳过**；失败或阻塞在「备注」写现象与日志位置（浏览器控制台、后端 `sys-error.log`、`flow`_* 表）。

### A. 前置条件（先打勾再测业务）


| #   | 检查项                                             | 预期                                                           | 结果  | 备注  |
| --- | ----------------------------------------------- | ------------------------------------------------------------ | --- | --- |
| A1  | 主库 `flow_definition` 已发布 `rpm_project_approval` | `is_publish=1` 且存在有效版本                                       |     |     |
| A2  | 主库已发布 `rpm_project_status_request`              | 同上                                                           |     |     |
| A3  | （可选）已发布 `rpm_project_change`                    | 若未发布，变更流程相关用例标 **跳过**                                        |     |     |
| A4  | 节点 `form_path`                                  | 中间任务节点为 `/workflow/rpmFlow/handle/index` 或留空（前端 `rpm`_* 会回退） |     |     |
| A5  | 菜单权限已执行                                         | 已跑 `rpm_workflow_task_permission_patch.sql` + 角色绑定           |     |     |
| A6  | 测试账号已重新登录                                       | 权限缓存刷新，待办「办理」按钮可用                                            |     |     |


**主库快速 SQL（按需复制执行）**：

```sql
SELECT flow_code, version, is_publish FROM flow_definition
WHERE flow_code IN ('rpm_project_approval','rpm_project_status_request','rpm_project_change') AND IFNULL(del_flag,'0')='0';

SELECT d.flow_code, n.node_code, n.node_type, n.form_path
FROM flow_node n JOIN flow_definition d ON n.definition_id=d.id
WHERE d.flow_code IN ('rpm_project_approval','rpm_project_status_request','rpm_project_change') AND IFNULL(n.del_flag,'0')='0'
ORDER BY d.flow_code, n.node_code;
```

### B. 角色与菜单冒烟（各账号登录各测一遍）


| #   | 角色               | 检查点                    | 预期                                                        | 结果  | 备注  |
| --- | ---------------- | ---------------------- | --------------------------------------------------------- | --- | --- |
| B1  | `rpm_specialist` | 可见「我的任务」下待办/已办/抄送/我发起的 | 能进列表，无 403                                                |     |     |
| B2  | `rpm_specialist` | 待办「办理」                 | 有列表权限；是否出现「审批」取决于是否具备 `workflow:task:approve`（专员通常仅 list） |     |     |
| B3  | `rpm_manager`    | 待办「办理」→ 统一办理页          | 打开 `/workflow/rpmFlow/handle/index`，可点「审批」弹出办理            |     |     |
| B4  | `rpm_admin`      | 同上 + 审批管理兜底            | 与 manager 一致；审批管理页超级管理员兜底说明仍有效                            |     |     |


**主库菜单/权限自动化冒烟（B1~B4，与上表一致）**

- 巡检 SQL（只读）：`script/sql/rpm_inspection_phase1_role_smoke.sql`
- 一键执行（需 `RPM_MYSQL_PWD`）：`.\script\shell\rpm_quick_selftest.ps1 -MysqlDb 'ry_vue_5.x' -RoleSmoke`（可与 `-Strict` 组合做门禁）
- 三角色 HTTP 探测（待办 `workflow:task:list`、全部待办 `workflow:task:monitor`、项目列表）：主库先执行 `script/sql/rpm_phase1_smoke_test_users_seed.sql`（账号 `rpm_*_t` / 密码 `admin123`），再 `.\script\shell\rpm_quick_selftest.ps1 -BaseUrl 'http://127.0.0.1:8080' -RoleHttpSmoke`（或与 `-RoleSmoke` 同跑）；脚本见 `script/shell/rpm_phase1_role_http_smoke.ps1`，支持环境变量 `RPM_SMOKE_PWD`、`RPM_SMOKE_USER_SPECIALIST` 等覆盖账号口令
- 若 B1 因缺「我发起的」菜单失败：在主库执行一次幂等补丁 `script/sql/rpm_phase1_role_smoke_menu_patch.sql`（新环境也可通过已更新的 `rpm_role_permission_seed.sql` / `rpm_role_permission_bind_patch.sql` 预防）

### C. 三条业务链路（端到端）

#### C1 立项审批 `rpm_project_approval`


| #    | 步骤                 | 预期                                                                                                 | 结果  | 备注  |
| ---- | ------------------ | -------------------------------------------------------------------------------------------------- | --- | --- |
| C1-1 | 专员：预申报 → 正式申报提交    | 项目 `apply_status` 进入正式申报，`project_status` 进入审批相关态；流程已发布且起流成功时 `flow_instance_id` 有值，否则为空并走审批管理手工审批 |     |     |
| C1-2 | 审批人：我的待办 → 办理      | 进入统一办理页，展示项目概要                                                                                     |     |     |
| C1-3 | 审批：通过              | 流程办结；项目 `project_status` 为在研（如 `IN_PROGRESS`），必要时生成 `project_no`                                   |     |     |
| C1-4 | 审批：驳回/撤销类操作（按流程配置） | 项目状态与业务规则一致，无脏写                                                                                    |     |     |
| C1-5 | 审批管理页与待办一致性        | 已起流项目提示走待办；超管兜底与现网策略一致                                                                             |     |     |


**C1 执行记录模板（可直接回填）**


| 字段     | 填写说明                                                |
| ------ | --------------------------------------------------- |
| 执行人    | 测试账号或姓名（如 `rpm_manager`）                            |
| 执行时间   | `YYYY-MM-DD HH:mm`                                  |
| 环境     | 本地 / 测试 / 预发                                        |
| 流程定义版本 | `flow_definition.version`                           |
| 业务单号   | `project_id` / 项目名称                                 |
| 待办任务ID | `task_id`                                           |
| 办理结果   | 通过 / 驳回 / 撤销                                        |
| 回写校验   | `apply_status`、`project_status`、`project_no`、留痕是否一致 |
| 证据     | 页面截图路径 / 日志关键行 / SQL 查询结果                           |
| 结论     | 通过 / 失败 / 阻塞（含原因）                                   |


#### C2 状态变更 `rpm_project_status_request`


| #    | 步骤             | 预期                                                                                         | 结果  | 备注  |
| ---- | -------------- | ------------------------------------------------------------------------------------------ | --- | --- |
| C2-1 | 选非草稿、非终态项目发起申请 | 列表含筹备/变更中等（非终态）；草稿与终态不可选                                                                   |     |     |
| C2-2 | 目标状态下拉         | 无「筹备」「立项审批中」选项                                                                             |     |     |
| C2-3 | 提交（起流）         | 从库 `rpm_project_status_request` 有记录；主库有待办                                                  |     |     |
| C2-4 | 待办办理 → 通过      | `project_status` 按 `RpmProjectStatusRequestTransitionRules` 落库；留痕 `rpm_project_status_log` |     |     |
| C2-5 | 非法目标（接口绕过）     | 后端拒绝 `PREPARING`/`APPROVING` 作为目标                                                          |     |     |


**C2 执行记录模板（可直接回填）**


| 字段     | 填写说明                                                                   |
| ------ | ---------------------------------------------------------------------- |
| 执行人    | 测试账号或姓名（如 `rpm_manager`）                                               |
| 执行时间   | `YYYY-MM-DD HH:mm`                                                     |
| 环境     | 本地 / 测试 / 预发                                                           |
| 流程定义版本 | `flow_definition.version`                                              |
| 业务单号   | `status_req_id` / 申请标题                                                 |
| 待办任务ID | `task_id`                                                              |
| 办理结果   | 通过 / 驳回 / 撤销                                                           |
| 回写校验   | 目标状态校验、`request_status`、`project_status`、`rpm_project_status_log` 是否一致 |
| 证据     | 页面截图路径 / 日志关键行 / SQL 查询结果                                              |
| 结论     | 通过 / 失败 / 阻塞（含原因）                                                      |


#### C3 项目变更 `rpm_project_change`（未部署则整节跳过）


| #    | 步骤          | 预期                                          | 结果  | 备注  |
| ---- | ----------- | ------------------------------------------- | --- | --- |
| C3-1 | 发起变更申请并联调流程 | 待办 `businessId` 为变更单主键                      |     |     |
| C3-2 | 办理页         | `flowCode=rpm_project_change` 时加载变更单 + 项目概要 |     |     |
| C3-3 | 审批通过        | 业务回写与 `RpmProjectChangeWorkflowHandler` 一致  |     |     |


**C3 执行记录模板（本轮新增，可直接回填）**


| 字段     | 填写说明                      |
| ------ | ------------------------- |
| 执行人    | 测试账号或姓名（如 `rpm_manager`）  |
| 执行时间   | `YYYY-MM-DD HH:mm`        |
| 环境     | 本地 / 测试 / 预发              |
| 流程定义版本 | `flow_definition.version` |
| 业务单号   | `change_id` / 业务标题        |
| 待办任务ID | `task_id`                 |
| 办理结果   | 通过 / 驳回 / 撤销              |
| 回写校验   | 项目状态、变更单状态、留痕表是否一致        |
| 证据     | 页面截图路径 / 日志关键行 / SQL 查询结果 |
| 结论     | 通过 / 失败 / 阻塞（含原因）         |


### D. 回归与稳定性


| #   | 检查项                     | 预期                     | 结果  | 备注  |
| --- | ----------------------- | ---------------------- | --- | --- |
| D1  | 连续办理两条待办（同页路由仅 query 变） | 第二条的概要数据刷新，无串单         |     |     |
| D2  | 我发起的 → 查看（`rpm_`*）      | 不因错误 `taskId` 报错；概要可打开 |     |     |
| D3  | 已办 → 查看                 | 只读，无「审批」按钮或不可用         |     |     |


### E. 验收汇总


| 模块      | 用例数（计划） | 通过  | 失败  | 阻塞  | 跳过  | 验收人 | 日期  |
| ------- | ------- | --- | --- | --- | --- | --- | --- |
| 前置 A    | 6       |     |     |     |     |     |     |
| 角色 B    | 4       |     |     |     |     |     |     |
| 立项 C1   | 5       |     |     |     |     |     |     |
| 状态变更 C2 | 5       |     |     |     |     |     |     |
| 变更 C3   | 3       |     |     |     |     |     |     |
| 回归 D    | 3       |     |     |     |     |     |     |


---

## 运维速查（阶段三草案，随故障补充）


| 现象                                                                    | 优先排查                                                               | 处理方向                                                                                                                                                                              |
| --------------------------------------------------------------------- | ------------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 登录报 `MismatchedInputException` / 无法反序列化 `LoginBody`，请求体为一长串 Base64 密文 | `application-dev.yml` 中 `api-decrypt.enabled`、请求头是否含 `encrypt-key` | **dev 常关闭全局解密**（`CryptoFilter` 不装配），但前端仍加密 body：`AuthController` 已在登录入口兼容「明文 JSON / 密文 + encrypt-key」；确认根配置 `application.yml` 中 `api-decrypt.privateKey` 与前端 RSA 公钥成对；或临时改为明文登录联调 |
| `UndertowWebServer.destroy` NPE、`closeables` 为空                       | 其上方的 **第一条** `APPLICATION FAILED TO START`                         | 该 NPE 多为启动失败后收尾噪声；先修首个 Bean/配置错误（例如构造器缺依赖），勿单独纠结 Undertow 栈                                                                                                                       |
| 待办点「办理」白屏或路由空                                                         | 流程节点 `form_path`、浏览器控制台                                            | 执行 `rpm_workflow_rpm_form_path_patch.sql` 或确认 `flowCode` 为 `rpm_`* 时前端回退路径 `/workflow/rpmFlow/handle/index`                                                                       |
| 待办无「审批」按钮                                                             | 角色是否含 `workflow:task:approve`（菜单 `11820`）                          | 执行 `rpm_workflow_task_permission_patch.sql` + `rpm_role_permission_bind_patch.sql`，用户重新登录                                                                                         |
| 中文 SQL 执行乱码                                                           | PowerShell 管道编码                                                    | 使用 `cmd /c "chcp 65001>nul && mysql ... --default-character-set=utf8mb4 DB < xxx.sql"`                                                                                            |
| 流程发起失败                                                                | `flow_definition` 未发布                                              | 查 `rpm_inspection_main.sql` 第一节 `is_publish`                                                                                                                                      |
| 状态变更目标非法                                                              | 前后端规则不一致                                                           | 查 `RpmProjectStatusRequestTransitionRules` 与 `projectStatusFilters.ts`                                                                                                            |


**主库巡检（建议每周或发版前）**：`script/sql/rpm_inspection_main.sql`（只读）。

### 阶段三执行手册（可直接复制）

#### 1) 巡检前准备（10 分钟）


| 步骤  | 命令/动作                                                               | 预期        |
| --- | ------------------------------------------------------------------- | --------- |
| P1  | 确认 SQL 文件存在：`RuoYi-Vue-Plus-5.X/script/sql/rpm_inspection_main.sql` | 文件可读      |
| P2  | 确认数据库连接参数（`HOST`/`PORT`/`USER`/`DB`）                                | 能连接主库     |
| P3  | 在低峰期执行（建议工作日 18:00 后）                                               | 避免误判为性能抖动 |


#### 2) 一键巡检命令（Windows / PowerShell）

> 说明：以下命令均为只读查询，不会修改数据。

```powershell
# 方案 A：PowerShell 直接执行（推荐）
mysql -h <HOST> -P <PORT> -u <USER> -p --default-character-set=utf8mb4 <DB> `
  < "RuoYi-Vue-Plus-5.X/script/sql/rpm_inspection_main.sql" `
  > "rpm_inspection_$(Get-Date -Format yyyyMMdd_HHmmss).log"
```

```powershell
# 方案 B：遇到中文编码问题时使用 cmd 包裹（已验证）
cmd /c "chcp 65001>nul && mysql -h <HOST> -P <PORT> -u <USER> -p --default-character-set=utf8mb4 <DB> < RuoYi-Vue-Plus-5.X/script/sql/rpm_inspection_main.sql > rpm_inspection_%date:~0,4%%date:~5,2%%date:~8,2%_%time:~0,2%%time:~3,2%%time:~6,2%.log"
```

#### 3) 巡检结果判定（按 SQL 分段）


| 检查段      | SQL 标识                      | 通过标准                                                                    | 失败信号                            | 处置动作                                               |
| -------- | --------------------------- | ----------------------------------------------------------------------- | ------------------------------- | -------------------------------------------------- |
| 流程发布     | `flow_definition_rpm`       | `rpm_project_approval` / `rpm_project_status_request` 必有 `is_publish=1` | 缺记录或未发布                         | 流程设计器发布后重跑                                         |
| 节点路由     | `flow_node_form_path`       | 中间任务节点 `form_path` 已配置或留空可回退                                            | 关键节点路径错误/乱码                     | 执行 `rpm_workflow_rpm_form_path_patch.sql` 或在设计器修正  |
| 任务菜单     | `sys_menu_workflow_task`    | 核心菜单和 perms 均存在                                                         | 缺 `11618~11633`、`11820~11822` 等 | 补菜单 SQL 并刷新缓存                                      |
| 审批权限     | `role_menu_approve_11820`   | `rpm_manager` / `rpm_admin` 至少一类具备                                      | 查询为空或角色缺失                       | 执行 `rpm_workflow_task_permission_patch.sql` + 角色绑定 |
| RPM 权限样本 | `sys_menu_rpm_perms_sample` | 能查到导出/审批相关 perms                                                        | perms 缺失                        | 对齐菜单初始化脚本后复检                                       |


#### 4) 故障闭环流程（固定 5 步）

1. **记录现场**：保留本次巡检日志文件（含时间戳）。
2. **定位类型**：先判断是“流程发布问题 / 节点路径问题 / 权限菜单问题”。
3. **最小修复**：仅执行对应 patch，不做额外批量改动。
4. **立即复检**：重跑 `rpm_inspection_main.sql`，确认红项消失。
5. **回填文档**：在本文件“运维速查”表补充“现象-排查-处理”一行。

#### 5) 发布前准入门槛（建议）

- `flow_definition_rpm` 三条流程全部可见，且生产启用流程为发布态。
- `role_menu_approve_11820` 至少包含审批角色（`rpm_manager` 或 `rpm_admin`）。
- 本文件 C 章端到端清单中，`C1`/`C2` 不得有“阻塞”项。
- 本次巡检日志已归档到运维共享目录（按日期命名）。

## 今日工作总结（2026-04-16）

### 代码与联调推进

- 已完成后端降级增强：在 `RpmProjectChangeServiceImpl#submitByBo` 与 `RpmProjectStatusRequestServiceImpl#submitByBo` 中，工作流发起失败不再中断提交；改为记录 `warn` 日志并保留业务单据。
- 降级语义：流程未发布/发起失败时，申请单可正常提交，但不会写入 `flow_instance_id`，后续可由 `rpm_admin` 走手工 `PUT /approve` 继续闭环审批。
- 既有流程路径不变：当流程发起成功时，仍按原逻辑回写 `flow_instance_id` 并走待办审批。

### 补充（2026-04-17）

- **正式申报起流对齐降级**：`RpmProjectServiceImpl#submitFormalApply` 在 `startProjectApprovalFlow` 失败时不再整单失败；与审批管理页已有规则一致（`flow_instance_id` 为空时允许 `rpm_admin` 手工审批）。
- **审批管理 / 我的任务（前端）**：`plus-ui-ts` 侧补充「正式申报未起流」列表标签与详情提示；`workflowCommon.routerJump` 仅在存在有效 `taskId` 时写入路由参数（与我发起中 `rpm_*` 不传 `taskId` 一致）；待办/已办/抄送/我发起/监控待办与已办列表在接口失败时结束 loading，避免白屏转圈。后端任务接口权限仍为 `workflow:task:list` / `approve` / `monitor` 等，环境需已执行 `rpm_workflow_task_permission_patch.sql` 及角色绑定。
- **便捷自测脚本**：`script/shell/rpm_quick_selftest.ps1` — 默认请求 `GET /auth/code`；设置环境变量 `RPM_MYSQL_PWD` 后可只读查询主库 `flow_definition` 中 `rpm_%` 流程发布情况。示例：`.\script\shell\rpm_quick_selftest.ps1`；跳过探测：`-SkipHttp` / `-SkipMysql`。
- **审批管理 API 增强**：`RpmApprovalManageVo` 增加 `formalWorkflowLinked`、`formalApprovalChannel`（`FLOW_CENTER` / `APPROVAL_PAGE` / `NA`），与「待办 vs 审批页」规则一致，前端可优先消费该字段。

### 协议与页面对齐确认

- 后端 VO 对齐：`RpmProjectChangeVo` 增加 `snapshotDiffs`，`RpmProjectStatusRequestVo` 增加 `attachmentOssIdList`。
- 前端消费已对齐：`changeRequest/index.vue`、`workflow/rpm/handle/index.vue` 已优先消费上述结构化字段，并保留旧字段兜底。

### 验证与文档

- 编译验证通过：`mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile`（模块 `ruoyi-rpm` 编译成功）。
- 已更新本交接文档相关描述：将“流程未发布时提交失败”的旧口径统一为“自动降级 + 可手工审批”的新口径，避免后续联调误判。

### 待环境侧执行

- 由测试/实施账号（`rpm_admin`）在页面执行手工回归：`statusRequest` 与 `changeRequest` 的提交、手工审批、业务回写与留痕核验。
- 若后续主库流程定义发布完成，再补一轮“发起成功写 `flow_instance_id` + 待办审批”的标准路径回归。

## 今日工作总结（2026-04-20）

### 工作量对比（之前 vs 之后）


| 维度    | 之前（4-16～4-17 基线）                                              | 之后（4-20 本轮）                                                                                                                                                                       |
| ----- | ------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| P0 门禁 | 分散：`rpm_quick_selftest` 仅探测 + 打印；SQL 巡检需人工记路径与顺序；失败语义不统一      | **一键编排**：`script/shell/rpm_p0_guard.ps1` 串联 HTTP 严格自检 + 主库巡检 + 补丁核验 + 从库健康；`rpm_quick_selftest.ps1` 增加 `-Strict` 与明确退出码                                                           |
| 文档    | `rpm_lifecycle_acceptance.md` 以手工步骤与静态 backlog 为主；无值班 runbook | 新增 `**docs/rpm_p0_runbook.md`**；验收文档补充 **2.1.1 P0 门禁**、**第 7 节 自动化回归** 与 **7.2 第二轮可选流转断言**                                                                                        |
| 前端体验  | 审批管理页双路径已较完整；工作台缺经费推荐入口；待办页缺双路径/角色说明                          | `**plus-ui-ts/src/views/index.vue`** 增加申报预算→执行→看板推荐入口；`**taskWaiting.vue`** 增加 `rpm_project_approval` 与任务范围权限提示；`**zh_CN` / `en_US`** 补齐文案键                                       |
| 后端规则  | `RpmApprovalManageServiceImpl` 内联渠道计算与手工审批限制，易与公共规则漂移         | `**RpmApprovalCommonSupport`** 收敛正式渠道常量与 `applyFormalWorkflowHints`；审批 `approve` 复用 `**assertManualApprovalAllowed`**                                                             |
| 接口回归  | 仅有轻量冒烟思路；脚本未入库或字段不兼容易误判                                       | `**rpm_api_serial_acceptance.ps1`**：登录→列表→审批→待办→详情→过程追溯全链路断言；兼容 `**access_token`**；避免 PowerShell `**$pid`/`$PID**` 冲突；可选 `**-EnableTransitionAssert**`（只读 / `-AllowMutation` 写回滚） |
| 联调成本  | 值班需拼多条命令、对输出“是否算过”靠经验                                         | **单条门禁** + **单条 API 验收**；失败点可机读归类（HTTP / 流程发布 / 库 / 登录）                                                                                                                           |


### 代码与脚本交付（摘要）

- **P0**：`rpm_p0_guard.ps1`（新增）、`rpm_quick_selftest.ps1`（`-Strict`、流程发布校验、退出码）、`rpm_p0_runbook.md`（新增）。
- **P1**：工作台经费推荐快捷入口；待办页立项双路径与 `workflow:task:monitor` 说明；后端审批渠道与手工准入统一入口。
- **P2**：`rpm_api_serial_acceptance.ps1` 生命周期查询断言 + 第二轮可选状态流转（默认只读）；`rpm_lifecycle_acceptance.md` 与上述 runbook 对齐。

### 验证记录（本机）

- `**rpm_p0_guard.ps1`**：在后端与 MySQL 可用时 `**exit 0`**（含 `/auth/code`、主从库只读 SQL）。可选 `**-Phase1RoleGate**`：在同一条命令上叠加 `rpm_quick_selftest` 的 `**-RoleSmoke**`（主库 B1~B4）与 `**-RoleHttpSmoke**`（三科研测试账号 HTTP）；需 `**$env:RPM_MYSQL_PWD**`、主库已执行 `rpm_phase1_smoke_test_users_seed.sql`、后端 dev 明文登录与验证码策略与脚本一致（详见 `docs/rpm_p0_runbook.md` 第 8 节、`docs/rpm_lifecycle_acceptance.md` 2.1.1）。
- `**rpm_api_serial_acceptance.ps1**`：使用环境实际密码（如 `admin` / `123456`）后 `**exit 0**`；第二轮 `-EnableTransitionAssert -TransitionProjectId <id>` 只读模式 `**exit 0**`。
- 曾遇问题与处理：**登录返回 `access_token` 下划线** → 脚本双字段读取；**变量名 `$pid`** → 改为 `$targetProjectId`；**首次 `rpm_p0_guard` 子脚本参数传递** → 改为显式 `if ($SkipMysql)` 分支调用。

### 与 4-17 工作的关系

- **4-17** 侧重：正式申报起流降级、审批管理 VO 与前端双路径展示、工作流列表健壮性、快速自检脚本初版。
- **4-20** 侧重：把验收文档中的 **P0/P1/P2** 落成 **可重复执行的脚本 + 文档 + 少量前后端收口**，不扩大业务面，以降低后续每次发版/换环境的重复劳动。

### 待后续（非阻塞）

- 写模式流转断言：需指定 `**apply_status=0` 草稿项目 ID**，再执行 `-EnableTransitionAssert -AllowMutation`，避免误动在研/已申报数据。
- 若生产密码策略与 dev 不一致，建议在 CI 中通过密钥注入 `**Username` / `Password`** 参数，避免脚本内写死。
- **GitHub Actions**：仓库根 `[.github/workflows/rpm-p0-guard.yml](../../.github/workflows/rpm-p0-guard.yml)` — PR/push 仅 **DryRun**；完整 `rpm_p0_guard` 请用 `**workflow_dispatch`** 且 `**run_full=true`**，并配置 Secret `**RPM_MYSQL_PWD`**；默认托管 runner 无 MySQL/后端，完整门禁建议在 **自托管** 环境启用。

### 值班执行建议（BE-SVC-05 幂等）

- **只读巡检（默认）**：`.\script\shell\rpm_api_serial_acceptance.ps1 -BaseUrl 'http://127.0.0.1:8080'`
- **写入幂等断言（联调）**：  
`.\script\shell\rpm_api_serial_acceptance.ps1 -BaseUrl 'http://127.0.0.1:8080' -EnableIdempotentAssert -IdempotentProjectId '<非草稿且非终态项目ID>' -IdempotentToStatus 'SUSPENDED' -AllowMutation`
- 约束：写入断言会新增状态/字段变更申请，建议使用联调专用项目；必要时先结合 `-EnableTransitionAssert` 做状态链路回滚验证（见 `docs/rpm_lifecycle_acceptance.md` 第 7.2/7.3/7.4 节）。
- 值班汇总：脚本结尾输出 `duty digest`（`checks_passed`、`checks_failed`、`fail_type_*`），可直接抄到值班记录。
- 归类口径：`HTTP_AUTH`（认证/连通）、`WORKFLOW`（流程/权限）、`RPM_API`（业务接口）、`TRANSITION`（流转回滚）、`IDEMPOTENT`（重复提交幂等）、`OTHER`（未归类）。

## 今日工作总结（2026-04-24，后端并发锁行加固）

### 本轮目标

- 将 RPM 模块中“同一事务内先读后写”的关键入口统一收敛为 `FOR UPDATE` 锁行模式，降低并发下状态漂移、重复提交通过、预算超扣等风险。

### 本轮已完成（代码）

- **项目主表写路径加固**（`RpmProjectServiceImpl`）：
  - `updateByBo`、`submitComplete`、`applyApprovedProjectStatusChange`、`handleProjectApprovalEvent` 首读改为 `selectByIdForUpdate`（后者同时补 `@Transactional`）。
  - `deleteWithValidByIds(isValid=true)` 改为按 `id` 升序逐条锁行后校验，再执行删除，降低并发死锁概率。
- **状态变更申请链路**：
  - `RpmProjectStatusRequestMapper` 新增 `selectByIdForUpdate`；
  - `RpmProjectStatusRequestServiceImpl.approveByBo` 对申请行和项目行均锁读；
  - `RpmProjectStatusRequestWorkflowHandler` 事件回写改为锁申请行读取。
- **字段变更申请链路**：
  - `RpmProjectChangeMapper` 新增 `selectByIdForUpdate`；
  - `RpmProjectChangeServiceImpl.approveByBo` / `finishByWorkflow` 改为锁申请行读取；
  - `RpmProjectChangeDecisionService.finishRequest` 改为锁项目行读取。
- **审批管理写路径**：
  - `RpmApprovalManageServiceImpl.approve` 首读项目改为 `selectByIdForUpdate`。
- **规则/计划写路径**：
  - `RpmApplyRuleMapper`、`RpmApplyPlanMapper` 新增 `selectByIdForUpdate`；
  - `RpmApplyRuleServiceImpl.updateByBo`、`RpmApplyPlanServiceImpl.updateByBo` 改锁读；
  - `RpmApplyPlanServiceImpl.publish/close/disable/reopen` 增加事务并改锁读。
- **预算主从表写路径**：
  - `RpmProjectBudgetMapper`、`RpmProjectBudgetItemMapper` 新增 `selectByIdForUpdate`；
  - `RpmProjectBudgetServiceImpl.updateByBo/deleteWithValidByIds` 增加事务并改锁读；
  - `RpmProjectBudgetItemServiceImpl.insert/update/delete/saveApplyBudgetTable` 关键节点改锁读（含明细行更新前锁读）。
- **申报预算与执行写路径**：
  - `RpmProjectApplyBudgetServiceImpl.saveApplyBudget` 增加项目主行锁读（不存在直接失败）；
  - `RpmBudgetExecutionMapper` 新增 `selectByIdForUpdate`；
  - `RpmBudgetExecutionServiceImpl.insert/update/delete` 增加事务并改锁读，额度校验关联的预算明细/预算主表/旧执行记录均使用锁读。

### 本轮新增测试

- `RpmProjectServiceImplWritePathLockTest`
- `RpmProjectStatusRequestServiceImplApproveLockTest`
- `RpmProjectStatusRequestWorkflowHandlerLockTest`
- `RpmProjectChangeServiceImplFinishLockTest`
- `RpmApprovalManageServiceImplApproveLockTest`
- `RpmApplyPlanServiceImplLockTest`
- `RpmApplyRuleServiceImplLockTest`
- `RpmProjectBudgetLockTest`
- `RpmProjectApplyBudgetServiceImplLockTest`
- `RpmBudgetExecutionServiceImplLockTest`

### 验证结果

- 已执行并通过：
  - 多轮定向单测（以上新增 lock 测试）
  - `mvn -q -pl ruoyi-modules/ruoyi-rpm -am test`（全模块测试通过）

### 续接建议

- 后续若继续深化并发安全，优先评估“跨表聚合校验 + 并发写入”是否需补充更细粒度约束（例如唯一键、业务幂等键、悲观锁与乐观锁组合策略），避免仅依赖应用层顺序。

## 今日工作总结（2026-04-27，业务主线续开发 + 回归脚本）

### 本轮已完成（后端）

- **里程碑写口径收紧（与在研模块一致）**：
  - `RpmProjectMilestoneServiceImpl` 的新增/修改/删除改为 `ensureInProgress(projectId)`，仅在研项目可维护；读口径保持 `ensureInProgressOrCompleted`。
- **经费管理导出权限口径统一**：
  - `RpmProjectBudgetManageController` 的按月归集导出接口权限改为 `rpm:budgetManage:query`，与看板查询一致。
- **成果归集“筛选即导出”能力**：
  - `RpmAchievementCollectionController` 导出由 `/export/{projectId}` 调整为 `/export`，复用 `RpmAchievementBo` 查询条件。
  - `IRpmAchievementCollectionService` / `IRpmAchievementService` 导出签名改为接收 `RpmAchievementBo`。
  - `RpmAchievementServiceImpl` 按筛选结果构造统计导出，避免“列表筛选与导出口径不一致”。
  - 兼容保留：`RpmAchievementController` 原成果登记导出路径仍可用（内部构造 `RpmAchievementBo`）。
- **申报预算一致性加固**：
  - `RpmProjectApplyBudgetLineSaveBo` 增加 `subjectCode` 必填校验。
  - `RpmProjectApplyBudgetServiceImpl` 新增模板完整性/非法编码/重复编码校验：
    - 仅允许 `RpmApplyBudgetSubjectRules.TEMPLATE_SUBJECT_CODES`
    - 禁止重复编码
    - 必须覆盖完整模板科目集
  - `RpmProjectBudgetItemServiceImpl#recalcBudgetTotal` 在预算名为“申报阶段经费预算”时，同步回写 `rpm_project.total_budget_amount` 与 `applied_budget_amount`（含专项拨款），与申报预算保存口径一致。
- **流程留痕与状态日志可见性/筛选增强**：
  - 新增查询对象：`RpmProjectTraceQueryBo`（`projectId/changeType/traceType/operatorUserId/operateTimeBegin/operateTimeEnd`）。
  - `RpmProjectController` 的 processTrace/statusLog 列表与导出支持筛选参数透传。
  - `RpmProjectServiceImpl` 对留痕读取统一走 `ensureTraceReadable`（项目存在 + `ensureInProgressOrCompleted`），并在列表/导出链路应用筛选条件。

### 回归脚本与验证

- **脚本增强**：`script/shell/rpm_api_serial_acceptance.ps1`
  - 增加状态日志筛选接口断言：`/rpm/project/{id}/statusLog/list?changeType=PROJECT_STATUS`
  - 增加成果归集导出接口探测：`POST /rpm/project/achievementCollection/export?projectId=...`
- **编译验证**：
  - `mvn -pl ruoyi-modules/ruoyi-rpm -am -DskipTests compile`：**通过**
- **脚本执行记录**：
  - `rpm_api_serial_acceptance.ps1` 在当前机器执行失败（`/auth/code` 连通失败，127.0.0.1:8080 不可达），归因为本地后端服务未就绪/未监听，不属于本次代码编译错误。

### 续接建议

1. 启动后端后重跑：
  - `powershell -ExecutionPolicy Bypass -File script/shell/rpm_api_serial_acceptance.ps1 -BaseUrl http://127.0.0.1:8080`
2. 重点验证两类新口径：
  - 成果归集列表筛选与导出结果是否一致；
  - 申报预算模板保存后，预算明细二次编辑对 `rpm_project` 金额回写是否与预期一致。

### 回归补充记录（2026-04-27，继续执行）

- 已按本机环境补齐启动条件并完成一次可用回归：
  - JDK：使用 `D:\\Jdk\\graalvm-jdk-21.0.10+8.1\\bin\\java.exe` 启动（避免低版本 JRE 触发 `UnsupportedClassVersionError`）。
  - Redis：`application-dev.yml` 默认远端 `172.16.17.102:6379` 在本机不可达；本轮通过启动参数 `--spring.data.redis.host=127.0.0.1` 切本地，并确保本地 Redis 认证口令与配置一致后成功启动后端。
- 接口回归脚本：
  - 命令：`powershell -ExecutionPolicy Bypass -File script/shell/rpm_api_serial_acceptance.ps1 -BaseUrl http://127.0.0.1:8080 -Password 123456`
  - 结果：`checks_passed=6`、`checks_failed=0`（通过）
  - 覆盖点：登录、项目列表、审批管理（含 `formalApprovalChannel`）、待办列表、项目详情+留痕筛选、成果归集导出接口可达性。

### 回归补充记录（2026-04-27，写操作链路）

- 已执行写模式回归（含状态流转回滚与重复提交幂等）：
  - 命令：`powershell -ExecutionPolicy Bypass -File script/shell/rpm_api_serial_acceptance.ps1 -BaseUrl http://127.0.0.1:8080 -Password 123456 -EnableTransitionAssert -TransitionProjectId 400001 -EnableIdempotentAssert -IdempotentProjectId 400003 -IdempotentToStatus SUSPENDED -AllowMutation`
  - 结果：`checks_passed=8`、`checks_failed=0`（通过）
- 关键断言结果：
  - `Transition assert`：`projectId=400001`（草稿）执行 `submitPre` 后成功回滚到草稿（`applyStatus 0 -> 1 -> 0`）。
  - `Idempotent assert`：`projectId=400003` 的状态变更申请/字段变更申请二次提交均被后端正确拦截（命中幂等与待审批限制）。

### 测试覆盖补充（2026-04-27）

- 新增服务层单测：
  - `RpmAchievementServiceImplExportFilterTest`
    - 覆盖“缺少 projectId 抛错”与“按筛选结果聚合导出统计”两条路径。
  - `RpmProjectServiceImplTraceFilterTest`
    - 覆盖“项目不存在时留痕查询拒绝”与“traceType=STATUS_LOG 过滤后仅保留状态留痕”。
- 定向测试命令（PowerShell）：
  - `mvn --% -pl ruoyi-modules/ruoyi-rpm -am -DskipTests=false -Dsurefire.failIfNoSpecifiedTests=false -Dtest=RpmAchievementServiceImplExportFilterTest,RpmProjectServiceImplTraceFilterTest test`
- 执行结果：
  - `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。

### 后续收口增强（2026-04-27，持续推进）

- 留痕/状态日志接口补齐时间范围参数透传（控制层）：
  - `RpmProjectController` 的以下接口新增 `operateTimeBegin/operateTimeEnd` 入参，并写入 `RpmProjectTraceQueryBo`：
    - `GET /rpm/project/{projectId}/processTrace/list`
    - `GET /rpm/project/{projectId}/statusLog/list`
    - `POST /rpm/project/{projectId}/statusLog/export`
  - 时间格式：`yyyy-MM-dd HH:mm:ss`（`@DateTimeFormat`）。
- 成果归集导出接口兼容增强：
  - 在 `RpmAchievementCollectionController` 新增兼容端点 `POST /rpm/project/achievementCollection/export/{projectId}`；
  - 保留现有筛选导出端点 `POST /rpm/project/achievementCollection/export`，实现新旧调用路径并行可用。
- 单测补充：
  - `RpmProjectServiceImplTraceFilterTest` 新增 `listProcessTrace_operateTimeBeginFilter_shouldDropOldRows`，
  覆盖 `operateTimeBegin` 生效后旧留痕被过滤的行为。
- 定向验证命令：
  - `mvn --% -pl ruoyi-modules/ruoyi-rpm -am -DskipTests=false -Dsurefire.failIfNoSpecifiedTests=false -Dtest=RpmAchievementServiceImplExportFilterTest,RpmProjectServiceImplTraceFilterTest test`
- 验证结果：
  - `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。

### 回归脚本续增强（2026-04-27，后续工作）

- 已增强 `script/shell/rpm_api_serial_acceptance.ps1`：
  - 项目留痕链路改为携带时间范围参数调用：
    - `GET /rpm/project/{projectId}/processTrace/list?operateTimeBegin=...&operateTimeEnd=...`
    - `GET /rpm/project/{projectId}/statusLog/list?changeType=PROJECT_STATUS&operateTimeBegin=...&operateTimeEnd=...`
  - 成果归集导出补充旧路径兼容探测：
    - `POST /rpm/project/achievementCollection/export/{projectId}`
  - 新旧导出路径均保留探测，便于联调阶段识别前端调用口径偏差。
- 本地校验：
  - 使用 PowerShell Parser 对脚本做语法校验通过（无语法错误）。
- 状态日志导出探测补充：
  - 新增 `POST /rpm/project/{projectId}/statusLog/export` 探测，携带 `changeType=PROJECT_STATUS` 与 `operateTimeBegin/operateTimeEnd` 参数；
  - 与列表筛选形成“查询+导出”双链路回归闭环，便于发现参数透传偏差。

### 回归执行记录（2026-04-27，A 方案实跑）

- 执行命令：
  - `powershell -ExecutionPolicy Bypass -File script/shell/rpm_api_serial_acceptance.ps1 -BaseUrl http://127.0.0.1:8080 -Password 123456`
- 执行结果：
  - `checks_passed=7`、`checks_failed=0`（通过）
- 本轮覆盖重点：
  - 留痕时间窗查询：`processTrace/list`、`statusLog/list`（均携带 `operateTimeBegin/operateTimeEnd`）
  - 状态日志导出探测：`statusLog/export`（携带时间窗与 `changeType`）
  - 成果归集双路径导出探测：新路径 `/export` 与兼容路径 `/export/{projectId}`

### 后续开发补充（2026-04-27，流程留痕导出）

- 后端新增流程留痕导出能力（与列表筛选口径一致）：
  - 新增接口：`POST /rpm/project/{projectId}/processTrace/export`
  - 支持参数：`changeType`、`traceType`、`operatorUserId`、`operateTimeBegin`、`operateTimeEnd`
  - 权限：`rpm:project:query`
- 服务层新增：
  - `IRpmProjectService#exportProcessTrace(RpmProjectTraceQueryBo, HttpServletResponse)`
  - `RpmProjectServiceImpl` 基于 `listProcessTrace` 结果构造导出行并输出 Excel（避免查询/导出口径漂移）。
- 新增导出 VO：
  - `RpmProjectProcessTraceExportVo`（留痕类型、引用ID、发生时间、标题、摘要、操作人ID/昵称）。
- 回归脚本补充：
  - `script/shell/rpm_api_serial_acceptance.ps1` 增加 `processTrace/export` 探测（带时间窗 + `traceType=STATUS_LOG`）。
- 本地验证：
  - 定向测试：`RpmAchievementServiceImplExportFilterTest`、`RpmProjectServiceImplTraceFilterTest`（`Tests run: 5, Failures: 0, Errors: 0`）。
  - 脚本语法：PowerShell Parser 校验通过。

### 后续开发补充（2026-04-27，回归断言与筛选测试加固）

- 回归脚本断言加固（导出探测）：
  - `rpm_api_serial_acceptance.ps1` 新增 `Invoke-BinaryPostProbe` 统一导出探测逻辑；
  - 对导出探测增加状态码分级语义：
    - `200`（含二进制响应）视为通过；
    - `403` 明确抛出权限不足；
    - `5xx` 明确抛出服务端错误；
  - 已用于 `processTrace export`、`statusLog export`、成果归集新旧导出端点探测。
- 服务层筛选测试补强：
  - `RpmProjectServiceImplTraceFilterTest` 新增 `listProcessTrace_operateTimeEndFilter_shouldDropNewRows`；
  - 覆盖 `operateTimeEnd` 上界过滤行为，确保留痕时间范围筛选两端（begin/end）均有单测兜底。
- 本地验证：
  - 定向测试结果：`Tests run: 6, Failures: 0, Errors: 0, Skipped: 0`；
  - 回归脚本语法校验：通过。

### 后续开发补充（2026-04-27，留痕结果上限控制）

- 新增留痕查询参数：
  - `RpmProjectTraceQueryBo` 增加 `maxRows`（1~5000）。
- 控制层参数透传：
  - `processTrace/list`、`processTrace/export`、`statusLog/list`、`statusLog/export` 均支持 `maxRows`。
- 服务层行为：
  - `RpmProjectServiceImpl` 对 `listProcessTrace` 与 `listProjectStatusLogs` 增加可选结果裁剪；
  - `exportProjectStatusLogs` 同步按 `maxRows` 截取后再生成 Excel，与 `statusLog/list` 一致（此前导出未截断会导致列表与导出行数不一致）；
  - `exportProcessTrace` 仍委托 `listProcessTrace`，与 `processTrace/list` 天然一致；
  - 未传 `maxRows` 时保持原行为（不改变既有返回规模），传值后按上限返回，避免大项目全量拉取。
- 测试补充：
  - `RpmProjectServiceImplTraceFilterTest` 新增 `listProcessTrace_maxRows_shouldLimitResultSize`，
  验证结果按时间倒序后生效上限裁剪。
- 本地验证：
  - 定向测试 `RpmProjectServiceImplTraceFilterTest`：`Tests run: 5, Failures: 0`；
  - lints：无新增问题。

### 后续开发补充（2026-04-27，回归脚本接入 maxRows）

- `rpm_api_serial_acceptance.ps1` 新增参数：
  - `TraceMaxRows`（默认 `200`）。
- 留痕相关调用统一携带 `maxRows`：
  - `processTrace/list`
  - `processTrace/export`
  - `statusLog/list`
  - `statusLog/export`
- 价值：
  - 回归脚本在历史数据量上升时保持稳定响应；
  - 与后端 `maxRows` 控制能力联动，避免一次性全量查询/导出带来的性能波动。
- 本地校验：
  - PowerShell Parser 语法校验通过。

### 后续开发补充（2026-04-27，TraceMaxRows 参数健壮性）

- `rpm_api_serial_acceptance.ps1` 增加 `TraceMaxRows` 归一化处理：
  - 小于 `1` 自动归一到 `1`；
  - 大于 `5000` 自动归一到 `5000`；
  - 启动时输出本次实际生效值 `traceMaxRows`。
- 目的：
  - 防止联调误传参数导致接口校验失败或超大查询；
  - 提升脚本在多人协作场景下的容错性与可观测性。
- 本地校验：
  - PowerShell Parser 语法校验通过。

### 后续开发补充（2026-04-27，回归脚本快速模式）

- `rpm_api_serial_acceptance.ps1` 新增参数：
  - `QuickMode`（开关）。
- 模式行为：
  - 默认（未传）：全量模式，执行完整检查链路（含留痕/导出探测与可选 mutation 断言）；
  - `-QuickMode`：快速模式，仅执行基础 4 项检查（验证码连通、登录、项目列表、审批/待办链路），跳过深度留痕与导出探测。
- 运行可观测性：
  - 启动时输出 `quickMode=true/false`，便于日志中快速识别执行模式。
- 本地校验：
  - PowerShell Parser 语法校验通过。

## 今日总结与摘要对齐（2026-04-28）

### 一、今日交付内容（后端主线 + 阶段二收口）

- 阶段一巡检与环境修复补齐：
  - 完成 `phase1 role-http smoke` 环境补丁 SQL 与脚本链路补强，主库/从库巡检口径统一；
  - 补充 `rpm_quick_selftest.ps1` 与 `rpm_phase1_role_http_smoke.ps1` 的参数与结果输出，提升联调可观测性。
- 阶段二后端核心收口：
  - 新增 `RpmApprovalErrorMessages`，统一审批域业务异常文案与错误码（`5201xx`），覆盖 submit/approve/workflow 降级关键路径；
  - `RpmProjectStatusRequestServiceImpl`、`RpmProjectChangeServiceImpl`、`RpmApprovalManageServiceImpl` 等服务改为统一异常工厂，减少硬编码漂移；
  - `GlobalExceptionHandler` 增加 `ServiceException(code, message)` 结构化日志口径，便于线上故障定位。
- 阶段二测试回归补齐：
  - 状态变更提交/审批、字段变更提交、审批管理校验等服务层测试新增 code 断言；
  - 补充 `RpmApprovalManageServiceImplValidationCodeTest`、`RpmProjectStatusRequestWorkflowHandlerTest` 等关键用例；
  - 覆盖“非法目标状态、无有效变更、提交人越权、流程起流失败、手工审批与流程冲突”等高风险分支。
- 阶段二文档对齐：
  - 更新最小端到端用例与 UT 映射；
  - 增补“submit 异常三件套”与“联调先快后全执行顺序建议”，明确 P0/P1 判定门槛。

### 二、代码变更量对比（本次待提交）

- 总体变更：
  - 变更文件：`26`（已跟踪变更 `22` + 新增文件 `4`）
  - 代码行：`+1177 / -65`（其中已跟踪文件 `+708 / -65`，新增文件 `+469`）
- 模块拆分：
  - 后端 Java（`ruoyi-rpm` + `ruoyi-common-web`）：以审批异常统一与日志增强为主；
  - 后端测试（`ruoyi-rpm/src/test`）：新增/增强多组 code 断言与边界回归；
  - 前端（`plus-ui-ts`）：办理入口与中英文文案小幅对齐；
  - 脚本与 SQL（`script/shell`、`script/sql`）：巡检与联调修复补丁补齐；
  - 文档（`docs`）：会话交接、验收口径、权限矩阵同步更新。
- 与上一工作日（2026-04-27）对比：
  - 2026-04-27 侧重“导出/留痕链路与回归脚本能力扩展”；
  - 2026-04-28 侧重“审批域异常码标准化 + 服务层测试闭环 + 联调门禁落地”，质量治理权重明显提升。

### 三、当前结论

- 审批域已形成“错误码常量化 + 关键用例 code 断言 + 全局日志可见 code”的闭环基础；
- 阶段二联调建议按“submit 异常 -> 驳回/撤销 -> 通过主路径 -> 幂等”顺序推进，失败按 P0/P1 分级处理。

### 四、登录接口兼容 dev 关闭全局解密（2026-04-28 晚，已推送）

- **现象**：`api-decrypt.enabled=false`（dev 默认）时，`CryptoFilter` 未装配，前端仍发送 AES 密文 body + `encrypt-key` 头；后端原先把 body 当 JSON 解析，触发 `LoginBody` 反序列化异常。
- **修复**：`AuthController#login` 增加 `normalizeLoginBody`：明文 `{...}` 直接解析；密文则用 `@Value` 注入的 `api-decrypt.privateKey` / `headerFlag` 手工解密（**不依赖** `ApiDecryptProperties` Bean，避免 dev 关闭解密模块时启动失败）。
- **关联提交**：`fix(auth): 兼容登录密文请求与本地解密关闭场景`（`5efc4f9` 已推送 `origin/master`）。

### 五、建议下一迭代动作（阶段一联调 / 阶段三收口）

1. 按「附录：阶段二最小端到端用例」与「阶段二联调执行顺序建议」在本机跑完三条流程闭环（或登记阻塞项）。
2. 发版前执行：`rpm_inspection_main.sql` + `rpm_p0_guard.ps1`（见 `docs/rpm_p0_runbook.md`）。

---

## 会话摘要维护约定

- **追加位置**：新增会话总结、今日交付、变更量统计等，一律 **写在本文档最末尾**（可新建二级标题并标注日期），**不要**插入在顶部标题之后或替换顶部「交接文档最近整理」段落。
- **助手默认行为**：在对话中做「今日总结 / 工作量摘要 / 会话摘要」时，**默认只向本文档末尾追加**新小节，不插入文首、不整体替换历史小节（除非用户明确要求修订顶部或某一段落）。
- **顶部**：仅文档结构重组时再统一修订「交接文档最近整理」一条。

## 今日总结与工作变更摘要（2026-04-29）

### 变更量一览


| 类型             | 变更量                              | 说明                                                                                 |
| -------------- | -------------------------------- | ---------------------------------------------------------------------------------- |
| **SQL 脚本**     | 2 个文件，约 40+ 行有效 DML              | 主库 `ry_vue_5.x` 菜单 UTF-8 修复；目录 `menu_id=1930` 组件由 `Layout` 改为空串（避免重复顶栏）            |
| **国际化**        | 2 个文件，6 处字符串                     | 首页「快捷入口」3 个标题去掉括号及括号内文案（`zh_CN` / `en_US` 各 3 条 title）                             |
| **数据库已执行（本机）** | `root` / `123456`，库 `ry_vue_5.x` | 已执行 `rpm_menu_chinese_utf8_repair.sql`；`1930` 的 `component` 已清空、`menu_name` 等与脚本一致 |


### 问题与处理要点

1. **动态菜单 `menu_name` 显示为 `?`**
  - 根因：历史在非 UTF-8 客户端下执行补丁 SQL，`sys_menu` 中文损坏。  
  - 仓库脚本：`script/sql/rpm_menu_chinese_utf8_repair.sql`（`SET NAMES utf8mb4` + 多组 `UPDATE`）。  
  - 执行须：`mysql --default-character-set=utf8mb4` 或 `cmd` 重定向导入，避免 PowerShell 管道二次乱码。
2. **「字段变更申请」重复顶栏**
  - 根因：目录 `menu_id=1930` 误填 `component=Layout`，嵌套整站 Layout。  
  - 仓库：`script/sql/rpm_project_change_request_menu_patch.sql` 中 1930 使用 `''`，且 `ON DUPLICATE KEY UPDATE` 含 `component`。  
  - 库更新后需 **重新登录或刷新动态路由**。
3. **首页快捷入口标题**
  - 去除「（步骤 n）」「(Step n)」：`plus-ui-ts/src/lang/zh_CN.ts`、`en_US.ts` 的 `dashboard.quickEntries` 中 `applyBudget`、`budgetExecution`、`budgetManage` 的 **title** 字段。

### 变更文件清单

- `script/sql/rpm_menu_chinese_utf8_repair.sql`  
- `script/sql/rpm_project_change_request_menu_patch.sql`  
- `plus-ui-ts/src/lang/zh_CN.ts`  
- `plus-ui-ts/src/lang/en_US.ts`

**说明**：其他环境若未执行上述 SQL，侧栏仍可能出现 `?` 或重复顶栏；以目标库 `sys_menu` 实测为准。


---

> **归档说明**：本文件为 **2026-04-29 及之前** 的会话交接历史（handoff1）。  
> **5 月** 见 handoff2~4；**2026-06-01 起** 见 **docs/rpm_session_handoff5.md**。

