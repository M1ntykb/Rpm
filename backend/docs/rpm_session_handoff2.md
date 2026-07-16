# RPM 会话交接摘要（handoff2 · 2026-05-06 ~ 2026-05-18）

> 历史记录：**handoff1**（2026-04-29 之前）见 [rpm_session_handoff1.md](./rpm_session_handoff1.md)。  
> 续接：**handoff3**（2026-05-19 起）见 [rpm_session_handoff3.md](./rpm_session_handoff3.md)。

## 今日工作总结（2026-05-06）

- **入库动作**：已将相对 **2026-04-29** 基线积压的本地变更 **一次性提交并推送** 至远程 `origin/master`（提交说明见下节）。
- **工作量对比（相对当日最后提交** `8bff3e8`**；本次入库** `git show --stat` **合计）**：
  - **变更文件**：**35** 个（含新增脚本/SQL/组件/PDF 等），约 **+1390 / -99** 行（净增约 **1291** 行）。
  - **说明**：此前仅统计已跟踪工作区 diff 时约为 27 文件、**+860 / -98** 行；纳入新增文件后行数与文件数以上述入库统计为准。
  - **本轮一并纳入的新增文件**：在研模块冒烟脚本 `script/shell/rpm_inprogress_module_smoke.ps1`；SQL：`rpm_menu_chinese_utf8_repair.sql`、`rpm_project_file_menu_main_only.sql`、`rpm_subject_attribute_patch.sql`；单测 `RpmProjectServiceImplManageOverviewBatchTest.java`；前端 `plus-ui-ts/src/views/rpm/project/components/ProjectPortfolioCard.vue`；参考资料 PDF 两份（金蝶/泛微产品介绍）。
- **范围摘要**：
  - **RPM 项目域**：实体与导出/Bo/Vo、项目管理服务与控制器、审批管理实现与公共支持类加固。
  - **工作流**：`IFlwInstanceService` / `FlwInstanceServiceImpl` 实例侧能力补充。
  - **前端**：项目 API 与类型、中英文语言包、项目列表与管理页（含组合看板卡片）。
  - **工程与运维**：`ruoyi-rpm/pom.xml`、串行验收脚本、多份权限/菜单/一致性 SQL 补丁；文档 `README.md`、`rpm_role_permission_matrix.md`、本会话摘要。
  - **测试**：审批加锁相关单测增强；新增项目管理总览批量场景单测。
- **续接建议**：在目标环境按需执行新增或修订的 SQL 补丁；用 `rpm_inprogress_module_smoke.ps1` 与 `rpm_api_serial_acceptance.ps1` 做回归；关注流程实例服务变更对办理/查询链路的影响。

### 单测与 `ruoyi-workflow` 依赖（2026-05-06 补充）

- **根工程默认跳过测试**：根 `pom.xml` 中 `skipTests` 默认为 `true`。要跑 RPM 或任意模块单测需显式  `**-DskipTests=false`**（仅 `-Dtest=...` 不会自动打开测试）。
- **仅编 `ruoyi-rpm` 时的 classpath**：`mvn -pl ruoyi-modules/ruoyi-rpm test` 会使用 **本地仓库已安装的** `ruoyi-workflow` JAR。若该 JAR 早于接口中 `IFlwInstanceService#terminateByInstanceId(Long, String)` 等变更，会出现 **testCompile「找不到符号」**。处理方式二选一：
  - 先安装当前源码中的 workflow：`mvn -pl ruoyi-modules/ruoyi-workflow -am install -DskipTests`（或从根目录完整 `install` / `package` 一次）；
  - 或始终带反应堆依赖编译测试：`**mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false`**，确保 `ruoyi-workflow` 与 RPM 同源同编。
- **PowerShell**：`-Dtest` 含逗号时建议整体加引号，例如 `"-Dtest=RpmApprovalManageServiceImplApproveLockTest,RpmProjectServiceImplManageOverviewBatchTest"`；与 `-am` 联用时若上游模块无匹配用例，可再加 `**"-Dsurefire.failIfNoSpecifiedTests=false"`**。
- **Mockito**：对 `terminateByInstanceId` 做 `verify` 时，若第一个参数用 `eq(实例Id)`、第二个用 `anyString()` / `contains(...)`，**两个参数须均为 matcher**（不能混用裸 `long` 与 matcher），否则触发 `InvalidUseOfMatchersException`。相关修正已在 `RpmApprovalManageServiceImplApproveLockTest` 中落地。

### 本次推送记录（Git）

- **提交说明（摘要）**：`feat(rpm): 项目管理总览与审批加固、流程实例扩展及脚本文档同步`
- **提交哈希**：以推送后远程 `origin/master` 最新一次为准；本地可执行 `git log -1 --oneline` 查看。
- **详细说明**：见该提交完整正文（`git log -1` / `git show`）；推送时间与操作者以本地 Git 客户端记录为准。

## 今日补充（2026-05-06 晚，续开发）

- **P1 经费入口易混淆（`rpm_lifecycle_acceptance` 6 节）**：在 **项目申报** 页 `plus-ui-ts/src/views/rpm/project/index.vue` 与 **项目组合** 页 `plus-ui-ts/src/views/rpm/project/manage/index.vue` 增加 `el-alert` 说明文案，并按权限展示快捷跳转（项目组合、项目预算、预算执行、经费看板对应路由 `/rpm/projectManage`、`/rpm/funding/budget`、`/rpm/funding/budgetExecution`、`/rpm/funding/budgetManage`）。文案与英文键：`projectApply.fundingGuide.*`、`projectManage.fundingGuide.*`（`zh_CN.ts` / `en_US.ts`）。

## 今日补充（2026-05-06，阶段二联调）

- **阶段二「submit 异常三件套」HTTP 自动化（S2-E2E-05/06/07）**：新增 `script/shell/rpm_phase2_e2e_submit_http.ps1`；验收文档增加 `docs/rpm_lifecycle_acceptance.md` **§7.4**；交接附录表中 05/06/07 的「实际结果」列已指向该脚本。执行顺序仍建议先跑本脚本，再跑驳回/撤销/通过与幂等（手工或既有 `rpm_api_serial_acceptance.ps1` 开关）。
- **阶段二「状态变更工作流」HTTP 写库（S2-E2E-01/02/03）**：新增 `script/shell/rpm_phase2_e2e_workflow_http.ps1`。支持任意 `**-Username/-Password`** 发起；可选 `**-TaskUsername/-TaskPassword`** 办理待办（与 `pageByTaskWait` 的 `processed_by` 一致）。默认执行 **驳回 + 撤销**；`**-Approve`** 显式开启通过路径（项目会变为 `SUSPENDED`）。说明见 `rpm_lifecycle_acceptance.md` **§7.5**。
- **阶段二「字段变更工作流」HTTP 写库**：新增 `script/shell/rpm_phase2_e2e_change_workflow_http.ps1`（`rpm_project_change`，默认驳回+撤销，`-Approve` 校验 `progressPlan` 回写）。说明见 **§7.5.1**。附录表 **S2-E2E-03** 已补字段变更撤销；**S2-E2E-04** 指向 `rpm_api_serial_acceptance.ps1 -EnableIdempotentAssert`。

## 今日工作总结（2026-05-09，后续开发路线落地）

- **主库 SQL**：已执行 `rpm_workflow_task_permission_patch.sql` → `rpm_role_permission_bind_patch.sql` → `rpm_permission_consistency_check.sql`（本机 `ry_vue_5.x`，结果无 MISSING）。
- **P0 门禁**：`rpm_p0_guard.ps1 -SkipHttp` **exit 0**（主从巡检与 `gate_*` PASS）；全量含 HTTP 时因本机 `127.0.0.1:8080` 无 `ruoyi-admin` 未通过，属环境前置未满足。
- **阶段二脚本**：`rpm_phase2_e2e_submit_http.ps1` / `rpm_phase2_e2e_workflow_http.ps1` / `rpm_phase2_e2e_change_workflow_http.ps1` 均已 **DryRun exit 0**；真实 HTTP 待后端启动后按 `docs/rpm_lifecycle_acceptance.md` **§4.1** 补跑。
- **文档**：`rpm_lifecycle_acceptance.md` 增补 **§4.1** 自动化登记、§4 步骤 9、**§6.1** 概要设计预留 backlog；`README.md` 增补 RPM 联调顺序、单测命令、演示账号说明。
- **单测抽检**：`mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false "-Dtest=RpmProjectServiceImplTraceFilterTest" "-Dsurefire.failIfNoSpecifiedTests=false"` 通过（验证 `-am` + 显式关闭 `skipTests` 口径）。

## 今日补充（2026-05-09 晚，代为实跑 HTTP）

- **后端**：`mvn -pl ruoyi-admin -am package -DskipTests` 后使用 `**D:\Jdk\graalvm-jdk-21.0.10+8.1\bin\java.exe -jar ruoyi-admin\target\ruoyi-admin.jar --spring.profiles.active=dev`** 启动（系统默认 Java 若为 18 会 `UnsupportedClassVersionError`）。
- **已通过**：主库 SQL 链；**全量** `rpm_p0_guard.ps1`；`rpm_phase2_e2e_submit_http.ps1`（业务码断言）；`rpm_inprogress_module_smoke.ps1`；`rpm_api_serial_acceptance.ps1 -QuickMode`。
- **从库数据**：为消除 `520107`，曾将演示项目 `400003` 上一条 `**APPROVING`** 字段变更单改为 `REJECTED`；为消除 `520106`，曾将一条 `**SUBMITTED`** 状态变更单改为 `REJECTED`（均为联调残留，详见 `rpm_lifecycle_acceptance.md` §4.1）。
- **脚本修复**：`rpm_phase2_e2e_submit_http.ps1` 增加 UTF-8 WebClient、`User-Agent`、**520104/520105/520108** 码断言；`rpm_phase2_e2e_workflow_http.ps1` / `rpm_phase2_e2e_change_workflow_http.ps1` 合并 `User-Agent`，并将 `**$pid` 改为 `$resolvedProjectId`/参数 `$projectId`**（避免与 PowerShell 只读 `**$PID`** 冲突）。
- **原「仍失败」项（HTTP 记录当时）**：`startWorkflow=true` 时起流后出现 `**rollback-only`**。已在服务层落地修复（见下节「今日代码更新摘要」）；**仍需** `package` 重启 `ruoyi-admin` 后复跑两脚本 closure。

## 今日代码更新摘要（2026-05-09）

- **工作流 + 多数据源事务**：新增 `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmWorkflowMasterTransactionHelper.java`，对 `WorkflowService#startWorkFlow` 使用 `@DS("master")` 与 `Propagation.REQUIRES_NEW`，将 Warm-Flow 起流固定到**主库独立事务**，避免外层 `@DS("slave")` 业务方法与起流写库绑在同一事务连接上导致 `**Transaction rolled back because it has been marked as rollback-only`**。
- **接入点**：`RpmProjectServiceImpl`（立项审批起流）、`RpmProjectChangeServiceImpl`、`RpmProjectStatusRequestServiceImpl` 中发起流程处改为注入并调用 `workflowMasterTransactionHelper.startWorkFlowInNewMasterTransaction(...)`。
- **VO / 详情展示**：`RpmProjectChangeVo` 增加 `snapshotDiffs`（内嵌 `ChangeDiffItemVo`：`fieldKey` / `beforeValue` / `afterValue`）；`RpmProjectChangeServiceImpl` 在详情路径用 `RpmProjectChangeSnapshotHelper#collectChangedItems` 填充。`**RpmProjectStatusRequestVo`** 补充 `**attachmentOssIdList`**（标准化附件 ID 列表）、`**flowInstanceId`**（流程实例，便于待办关联）等前端友好字段。
- **单测**：`RpmProjectServiceImpl*`、`RpmProjectChangeServiceImpl*`、`RpmProjectStatusRequestServiceImpl*` 等相关用例统一 Mock `**RpmWorkflowMasterTransactionHelper`**，与生产注入一致。
- **脚本与文档（同步变更）**：`script/shell/rpm_inprogress_module_smoke.ps1`、`rpm_phase2_e2e_submit_http.ps1` 修订；`rpm_phase2_e2e_workflow_http.ps1`、`rpm_phase2_e2e_change_workflow_http.ps1`（阶段二 HTTP 写库）；根 `**README.md`**、`**docs/rpm_lifecycle_acceptance.md`**、本会话摘要。
- **已 closure（2026-05-11）**：`package` 后代为实跑 `**rpm_phase2_e2e_workflow_http.ps1`** / `**rpm_phase2_e2e_change_workflow_http.ps1`**（`startWorkflow=true`，默认驳回+撤销），exit 0，无 `rollback-only`；`**rpm_lifecycle_acceptance.md` §4.1** 已更新登记。

## 会话整理同步（2026-05-09）

### 今日代码变更精炼（续接会话优先读）

面向 `@DS("slave")` 包裹的科研写路径：抽出 `**RpmWorkflowMasterTransactionHelper`**（`@DS("master")` + `Propagation.REQUIRES_NEW`），将 `**WorkflowService#startWorkFlow`** 固定到主库独立事务，消除与从库事务同步导致的 `**rollback-only**`。立项审批（`RpmProjectServiceImpl`）、字段变更（`RpmProjectChangeServiceImpl`）、状态变更申请（`RpmProjectStatusRequestServiceImpl`）发起流程处统一改调 `startWorkFlowInNewMasterTransaction`。展示层：`RpmProjectChangeVo` 增加 `**snapshotDiffs**`；`RpmProjectStatusRequestVo` 补充 `**attachmentOssIdList**`、`**flowInstanceId**` 等。配套 9 个相关单测改为 Mock 该 Helper；阶段二 HTTP 脚本与 `README`、`**rpm_lifecycle_acceptance.md**` 同步。**打包重启 `ruoyi-admin` 后** 已对 `**rpm_phase2_e2e_workflow_http.ps1`** / `**rpm_phase2_e2e_change_workflow_http.ps1`** 在 `**startWorkflow=true`** 下完成 closure（2026-05-11），**§4.1** 已登记为通过。

### 变更路径索引（相对仓库内 `RuoYi-Vue-Plus-5.X/`）

- **新增**：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmWorkflowMasterTransactionHelper.java`；`script/shell/rpm_phase2_e2e_workflow_http.ps1`；`script/shell/rpm_phase2_e2e_change_workflow_http.ps1`
- **后端（2026-05-11）**：`.../service/impl/` 下 `RpmBudgetExecutionServiceImpl`、`RpmProjectBudgetItemServiceImpl`、`RpmProjectBudgetServiceImpl`、`RpmProjectMilestoneServiceImpl`、`RpmAchievementServiceImpl`、`RpmApplyPlanServiceImpl`、`RpmApplyRuleServiceImpl`、`RpmProjectPeriodRecordServiceImpl`、`RpmProjectDocTypeServiceImpl`、`RpmProjectFileServiceImpl` — 去除 `MapstructUtils`，与既有 Project/Change/StatusRequest 实现策略一致。
- **前端（2026-05-11）**：`plus-ui-ts/src/views/index.vue`；`plus-ui-ts/src/lang/zh_CN.ts`、`en_US.ts`（工作台快捷入口与 i18n）。
- **后端**：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/vo/RpmProjectChangeVo.java`、`RpmProjectStatusRequestVo.java`；`.../service/impl/RpmProjectServiceImpl.java`、`RpmProjectChangeServiceImpl.java`、`RpmProjectStatusRequestServiceImpl.java`
- **单测**（`ruoyi-modules/ruoyi-rpm/src/test/java/org/dromara/rpm/service/impl/`）：`RpmProjectChangeServiceImplFinishLockTest.java`、`RpmProjectChangeServiceImplSubmitPendingTest.java`；`RpmProjectServiceImplEnsureEligibleForStatusRequestTest.java`、`RpmProjectServiceImplManageOverviewBatchTest.java`、`RpmProjectServiceImplSubmitApplyIdempotentTest.java`、`RpmProjectServiceImplTraceFilterTest.java`、`RpmProjectServiceImplWritePathLockTest.java`；`RpmProjectStatusRequestServiceImplApproveLockTest.java`、`RpmProjectStatusRequestServiceImplSubmitTest.java`
- **脚本**：`script/shell/rpm_inprogress_module_smoke.ps1`、`rpm_phase2_e2e_submit_http.ps1`
- **文档**：`README.md`、`docs/rpm_lifecycle_acceptance.md`、`docs/rpm_session_handoff.md`

### 工作区说明

- 上述清单对齐**对话发起时**工作区 **modified / untracked**；若此后已 `git add` / `commit`，以本地 `**git status`** 为准。

### 续接第一动作

- **已完成（2026-05-11）**：`mvn -pl ruoyi-admin -am package -DskipTests`；本机已启动的 `ruoyi-admin` 上实跑 `**rpm_phase2_e2e_workflow_http.ps1`** / `**rpm_phase2_e2e_change_workflow_http.ps1`**（`startWorkflow=true`，默认驳回+撤销）→ exit 0；`**rpm_lifecycle_acceptance.md` §4.1** 已更新。
- **新环境**：仍按上述顺序执行；若流程定义/种子项目不同，按需调整 `-Username` / `-TaskUsername` / `-ProjectId`（见脚本头注释与 **§7.5**）。

## 今日工作总结（2026-05-09，跨项目总览前端 + 演示种子 + 本机 SQL 种入）

### 一、前端（`plus-ui-ts`）

- **经费管理** `views/rpm/project/budgetManage/index.vue`：未选项目时调用 `**GET /rpm/project/budgetManage/dashboard`**（`getBudgetManagePortfolioDashboard`），展示跨项目指标、近期预算版本（含 项目编号/名称）、按月执行汇总；单项目仍走原 `dashboard/{projectId}` 与 `el-descriptions` 总览。跨项目快捷按钮跳转 `/rpm/funding/budget`、`budgetItem`、`budgetExecution`（不带 `projectId`）；导出仍依赖已选项目。占位符统一 `**rpmCommon.filterProjectOptional`**；`portfolioOverviewHint` 提示；`dashboardLoading`。
- **成果归集** `views/rpm/project/achievementCollection/index.vue`：未选项目时 `**/portfolio/summary` + 列表不传 `projectId`**；表格跨项目列 `**projectNo` / `projectName`**；指标说明区分组合/单项目（`metric*DescPortfolio`）；导出无项目时禁用；「去成果登记」无项目时仅进路由。首屏 `onMounted` 即拉列表与汇总。
- **预算明细** `views/rpm/project/budget/item/index.vue`：未选项目时拉 `**getBudgetManagePortfolioDashboard`** 展示近期预算表，行内 **维护明细** → `router.push` `/rpm/funding/budgetItem?projectId=&budgetId=`；`rpm_budget_status` + 经费总览口径 `el-alert`。
- **项目组合抽屉** `views/rpm/project/manage/index.vue`：字段变更入口路径修正为 `**/rpm/changeRequest/index`**（与菜单 path 一致，减少 404）。
- **国际化**：`zh_CN.ts` / `en_US.ts` 增补 `rpmBudgetItem.portfolioBrowseEmpty`、`rpmAchievementCollection.metric*DescPortfolio`。
- **构建验证**：本机已执行 `**npm run build:prod`**（`plus-ui-ts`）通过。

### 二、数据与脚本（`script/sql`）

- `**rpm_module_overview_demo_seed.sql`**（幂等）：在 **490001 / 490002** 基础上扩展 **在研示例 490003**（`RP2026DEM003`）；补充当月预算执行、**三种状态**字段变更（通过 / 待审批 / 驳回）、**流程留痕**（`rpm_project_status_log`、`rpm_project_approval`）、**占位 OSS + 项目材料**。
- **分库适配**：`sys_oss` 在主库 `**ry_vue_5.x`**，脚本内使用 `**`ry_vue_5.x`.sys_oss`** 插入与 `EXISTS` 子查询；默认在库 `**rpm_research_project**` 下 `SOURCE` 整文件即可。

### 三、本机已代为执行（MySQL）

- 连接：`127.0.0.1:3306`，`root` / `123456`（与 `application-dev.yml` 一致）。
- 已执行：`rpm_archived_project_sample_seed.sql`（保证 490001/490002）；随后 `**rpm_module_overview_demo_seed.sql**` 指向 `**rpm_research_project**`，**exit 0**。
- 抽查：`rpm_project`（490001–490003）3 条；`rpm_project_budget` 3；`rpm_project_file` 3；`rpm_project_change` 3；`rpm_project_status_log` 3。

### 四、续接时可验证的菜单

- 经费管理 / 预算明细 / 预算执行 / 成果归集 / 字段变更 / 项目材料 / 流程与留痕：**不选项目**应出现多项目或聚合数据；**490003** 可测预算明细保存与执行登记（在研）。

## 续接工作记录（2026-05-09，成果菜单路由对齐）

- **问题**：项目组合抽屉「成果归集」与成果归集页「去成果登记」使用了 `**/rpm/achv/...`**，与主库菜单脚本不一致（`rpm_project_menu_dict` 下 **1700.path=`rpm`** + `**achievementCollection` / `achievement**` → 前端应为 `**/rpm/achievementCollection**`、`**/rpm/achievement**`，见 `rpm_budget_manage_achievement_collection_menu_patch.sql`、`rpm_achievement_menu_patch.sql`）。
- **修改**：`plus-ui-ts/src/views/rpm/project/manage/index.vue` 中 `goDrawerAchievementCollection`；`plus-ui-ts/src/views/rpm/project/achievementCollection/index.vue` 中 `goAchievementRegister` 两处 `router.push`。
- **交接文档最近整理**：2026-05-11（增补 **2026-05-11 续**、§4.1 工作流 closure 登记；下文历史小节标题日期保留为当时迭代记录）。
  ### 2026-05-11 续（去 MapstructUtils、工作台快捷入口、阶段二工作流 closure）
  - `ruoyi-rpm` **去** `MapstructUtils`**（业务 Service）**  
  以下实现类改为私有静态 **Bo→Entity / Entity→Vo**（或列表 `stream`），不再 `import org.dromara.common.core.utils.MapstructUtils`：`RpmBudgetExecutionServiceImpl`、`RpmProjectBudgetItemServiceImpl`、`RpmProjectBudgetServiceImpl`、`RpmProjectMilestoneServiceImpl`、`RpmAchievementServiceImpl`、`RpmApplyPlanServiceImpl`、`RpmApplyRuleServiceImpl`（实体侧不拷 `projectCategories`/`applyStages`，插入后仍 `setProjectCategory(null)` 等）、`RpmProjectPeriodRecordServiceImpl`、`RpmProjectDocTypeServiceImpl`、`RpmProjectFileServiceImpl`。与既有 `RpmProjectServiceImpl` 等策略一致。  
  验证：`mvn -pl ruoyi-modules/ruoyi-rpm test` **通过**。
  - **前端工作台**（`plus-ui-ts`）  
  `src/views/index.vue`：快捷入口增加 **项目组合**（`/rpm/projectManage`）、**项目预算**（`/rpm/funding/budget`）；申报计划/规则改为站内路由 `/rpm/applyPlan`、`/rpm/applyRule`。文案键 `dashboard.quickEntries.projectPortfolio.*`、`projectBudget.*`（`zh_CN.ts` / `en_US.ts`）。
  - **代为实跑（`**http://127.0.0.1:8080`**）**  
  `mvn -pl ruoyi-admin -am package -DskipTests` **通过**；`rpm_phase2_e2e_workflow_http.ps1`（`admin`/`123456`，`-TaskUsername rpm_admin`，默认驳回+撤销，`startWorkflow=true`）**exit 0**；`rpm_phase2_e2e_change_workflow_http.ps1` **exit 0**；**未再出现** `rollback-only`。登记已写入 `docs/rpm_lifecycle_acceptance.md` **§4.1**。  
  **补充**：使用文档所述 **GraalVM 21** 路径重启 `ruoyi-admin.jar` 后，上述两条 §7.5 / §7.5.1 脚本 **再次复跑 exit 0**（与 §4.1 备注一致）。
  - **列表接口：`**projectId` 可选（跨项目总览）（后续前端可「总览 → 点进单项目」）**  
  **以下 `GET .../list` 在**不传** `projectId` 时，返回当前用户数据权限内、符合模块口径的**全部分页数据**；传 `projectId` 时行为与旧版一致。里程碑/预算执行/成果/材料/月度填报等无 Mapper 行级权限冗余的表，通过 `IRpmProjectService#listProjectIdsForInResearchModuleRead` 或 `listProjectIdsForOngoingBusinessRead`（填报模块）限定项目范围；状态变更/字段变更/预算执行 Mapper 上已有 `@DataPermission` 的仍走行级过滤。列表 VO 补充 `projectNo` / `projectName`（服务层 `selectVoByIds` 填充）便于总览展示。
  ### 2026-05-11 当日代码更新摘要
  - **主线：从库业务事务与工作流（主库写）分离**  
  新增 `RpmWorkflowMasterTransactionHelper`（`@DS("master")` + `Propagation.REQUIRES_NEW`），封装 `WorkflowService#startWorkFlow`，避免外层 `@DS("slave")` 科研读写与 Warm-Flow 起流同属一个 Spring 事务/连接时触发主库写失败 → 外层被标 `rollback-only`（典型报错：`Transaction rolled back because it has been marked as rollback-only`）。  
  接入：**立项审批** `RpmProjectServiceImpl#startProjectApprovalFlow`、**字段变更** `RpmProjectChangeServiceImpl#startChangeFlow`、**状态变更申请** `RpmProjectStatusRequestServiceImpl#startStatusRequestFlow`。
  - **VO / 查询体验**  
    - `RpmProjectChangeVo`：增加快照差异列表 `snapshotDiffs`（`ChangeDiffItemVo`：`fieldKey` / `beforeValue` / `afterValue`），列表查询经 `fillSnapshotDiffs` 填充。  
    - `RpmProjectStatusRequestVo`：附件 `attachmentOssIdList` 标准化；补充 `flowInstanceId`（与「工作流待办」联动语义一致）。
  - **阶段二可写链路 HTTP 冒烟**  
  新增 `script/shell/rpm_phase2_e2e_workflow_http.ps1`（状态申请：驳回 / 撤销 / 通过，`startWorkflow=true` 真写流程），`script/shell/rpm_phase2_e2e_change_workflow_http.ps1`（字段变更：同上；默认可走驳回/撤销，`-Approve` 用唯一 marker 写 `progressPlan`）。  
  同步调整：`rpm_inprogress_module_smoke.ps1`、`rpm_phase2_e2e_submit_http.ps1`（与本轮联调脚本口径一致）。
  - **单元测试**  
  `ruoyi-rpm` 下与立项/变更/状态申请写路径与锁语义相关的测例已对齐上述事务与 VO 行为（如 finish/submit/overview/approve/trace 等系列 `*Test`）。
  - **说明文档**  
  `README.md`、`rpm_lifecycle_acceptance.md` 与本交接文档对齐本轮「主从 + 工作流」与阶段二验收说明。

## 续接工作记录（2026-05-12，`rpm_session_handoff` 只追加末尾 + 项目抽屉「状态变更」）

### 文档与规则

- **用户约定**：对 `docs/rpm_session_handoff.md` **禁止在文首/中部历史小节随对话改写**；新增总结、勘误、计划一律 **续接在文件最末尾**（可新建 `## 续接工作记录（日期，主题）`）。
- **项目 Cursor 规则**：已新增 `**RuoYi-Vue-Plus-5.X/.cursor/rules/rpm-session-handoff-append-only.mdc`**（`alwaysApply: true`），固化上述约定。
- **历史小节（约 L227）**：已改为**不写死各菜单 URL**的指针句，避免与文末重复维护；成果/经费等 **path 与 `sys_menu` 对照**以本节及 SQL 补丁为准。

### 代码（组合管理抽屉）

- **项目组合详情抽屉**：增加「状态变更申请」按钮 → `**/rpm/statusRequest?projectId=`**（与 `rpm_status_request_menu_patch.sql` 中 1820 `path=statusRequest` 一致）；权限 `**rpm:statusReq:list`**；文案键 `**projectManage.drawer.actions.statusRequest**`（`zh_CN` / `en_US`）。

## 续接工作记录（2026-05-12，成果登记页跨项目汇总与模板修复）

- `**plus-ui-ts/src/views/rpm/project/achievement/index.vue**`  
  - 未选项目：`el-alert` 复用 `**rpmAchievementCollection.portfolioOverviewHint**`；调用 `**getAchievementCollectionPortfolioSummary**` 展示跨项目按类型汇总（与成果归集同一接口）；无 `**rpm:achievementCollection:query**` 时静默不展示汇总条。  
  - 新增「**去成果归集**」→ `**/rpm/achievementCollection`**（`v-hasPermi="['rpm:achievementCollection:query']"`）。  
  - **修复**：单项目汇总 `v-for` 原循环变量名为 `**t`**，遮蔽 `useI18n()` 的 `**t`**；已改为 `**tc**`。
- **国际化**：`rpmAchievement.goCollection`（`zh_CN` / `en_US`）。

## 续接工作记录（2026-05-12，成果归集权限兜底 SQL + 本机已执行）

- **背景**：成果登记页跨项目汇总与「去成果归集」依赖 `**rpm:achievementCollection:query`**（菜单 1841）。`rpm_role_permission_bind_patch.sql` 已按 `perms` 包含该权限；为防菜单 `perms` 与脚本列表不一致导致漏绑，新增 `**script/sql/rpm_achievement_collection_menu_role_bind_supplement.sql`**：对 **2001 / 2002 / 2003** 显式 `INSERT IGNORE` 绑定 `**sys_menu` 1840（list）、1841（query）、1842（export）**。
- **本机**：已对 `**ry_vue_5.x`** 执行该脚本，**exit 0**（幂等，重复执行无害）。

## 续接工作记录（2026-05-12，项目预算页跨项目提示与经费看板入口）

- `**plus-ui-ts/src/views/rpm/project/budget/index.vue`**：未选项目时增加与经费管理一致的 `**rpmBudgetManage.portfolioOverviewHint`** 说明；在具备 `**rpm:budgetManage:query**` 时调用 `**getBudgetManagePortfolioDashboard(12)**` 展示三指标（版本数、执行笔数、当前版本明细行数），失败或无权限则静默；增加「去经费看板」→ `**/rpm/funding/budgetManage**`（`v-hasPermi="['rpm:budgetManage:query']"`）。国际化 `**rpmBudget.goBudgetManage**`（`zh_CN` / `en_US`）。

## 续接工作记录（2026-05-12，里程碑与周期填报：跨项目说明 + 跳转对齐）

- `**plus-ui-ts/src/views/rpm/project/milestone/index.vue**`：未选项目时增加 `**rpmMilestone.portfolioOverviewHint**`；保留原 `**rpmMilestone.alert**`；跳转：`**/rpm/periodRecord**`（`rpm:periodRecord:list`）、`**/rpm/projectManage**`（`rpm:project:list`）。  
- `**plus-ui-ts/src/views/rpm/project/periodRecord/index.vue**`：未选项目时增加 `**rpmPeriodRecord.portfolioOverviewHint**`；保留原 `**rpmPeriodRecord.alert**`；跳转：`**/rpm/milestone**`（`rpm:milestone:list`）、`**/rpm/projectManage**`（`rpm:project:list`）。  
- **国际化**：上述新键 `**zh_CN` / `en_US`**。

## 续接工作记录（2026-05-12，里程碑详情页缺 projectId 引导加强）

- `**plus-ui-ts/src/views/rpm/project/milestone/detail/index.vue`**：无有效 `**projectId`** 时，在原有 `**el-empty**` 上增加 `**el-alert**`（`**rpmMilestoneDetail.missingProjectIdHint**`）；操作区为「返回项目管理」+「去项目进度与里程碑」（`**/rpm/milestone**`，`v-hasPermi="['rpm:milestone:list']"`）。新增 `**goMilestoneList`** 与国际化 `**missingProjectIdHint` / `goMilestoneList`**（`zh_CN` / `en_US`）。

## 续接工作记录（2026-05-12，当日工作量汇总）

以下为 **2026-05-12** 本会话/当日在 RPM 相关上的交付汇总（细项见上文各节；本节便于交接与复盘）。


| 类别             | 内容                                                                                                                                                                                    |
| -------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **路由与菜单对齐**    | 成果归集 / 成果登记 `**router.push`** 与 `**sys_menu`** 一致（`**/rpm/achievementCollection`**、`**/rpm/achievement`**）；组合抽屉「状态变更」→ `**/rpm/statusRequest?projectId=**`（`**rpm:statusReq:list**`）。 |
| **成果登记**       | 未选项目跨项目汇总（`**getAchievementCollectionPortfolioSummary`**）、「去成果归集」；`**v-for` 变量遮蔽 `t()`** 修复；国际化 `**rpmAchievement.goCollection**`。                                                    |
| **权限与 SQL**    | 新增 `**rpm_achievement_collection_menu_role_bind_supplement.sql`**（角色 **2001/2002/2003** 绑定菜单 **1840–1842**）；本机主库执行记录见上文。                                                              |
| **文档与协作规则**    | `**rpm_session_handoff.md` 仅文末追加** 的约定；`**.cursor/rules/rpm-session-handoff-append-only.mdc`**；历史小节不写死 URL 的指针化表述。                                                                    |
| **项目预算**       | 未选项目：`**rpmBudgetManage.portfolioOverviewHint`**、可选 `**getBudgetManagePortfolioDashboard(12)`** 三指标、**「去经费看板」**；`**useRoute`/`useRouter`** 显式导入；`**rpmBudget.goBudgetManage`**。       |
| **里程碑 / 周期填报** | 未选项目：`**portfolioOverviewHint`** + 与 `**rpmMilestone.alert` / `rpmPeriodRecord.alert`** 双说明；互跳 **里程碑 ↔ 周期填报**、**项目管理**；对应 **i18n** 键。                                                 |
| **里程碑详情缺参**    | `**milestone/detail`**：无 `**projectId`** 时 `**el-alert**` 长引导 + `**el-empty**`；返回项目管理 + 去项目进度与里程碑（权限 `**rpm:milestone:list**`）。                                                       |
| **验证**         | 相关前端改动均经 `**plus-ui-ts` `npm run build:prod`** 通过（各次提交前）。                                                                                                                             |


**未纳入当日编码、仅备忘**：其他环境按需执行 `**rpm_achievement_collection_menu_role_bind_supplement.sql`**；全库 `**router.push` 与 `sys_menu`** 仍可择机再扫一轮。

## 续接工作记录（2026-05-12，项目材料与流程留痕：跨项目说明 + 跳转对齐）

- `**plus-ui-ts/src/views/rpm/project/projectFile/index.vue**`：未选项目时 `**el-alert**`（`**rpmProjectFile.portfolioOverviewHint**`）；跳转 **「去项目管理」** → `**/rpm/projectManage`**（`**rpm:project:list`**）、**「去流程留痕」** → `**/rpm/processTrace`**（同上，与 `**rpm_project_process_trace_menu_patch.sql`** 菜单 `**perms**` 一致）。补充 `**useRouter**`。  
- `**plus-ui-ts/src/views/rpm/project/processTrace/index.vue**`：在原有 `**rpmProcessTrace.portfolioAlert**` 下增加未选项目时的 **「去项目管理」**、**「去项目材料」**（`**/rpm/projectFile`**，`**v-hasPermi="['rpm:projectFile:list']"`**）；补充 `**useRouter**`。  
- **国际化**：`**rpmProjectFile.portfolioOverviewHint` / `goProjectManage` / `goProcessTrace`**；`**rpmProcessTrace.goProjectManage` / `goProjectFile`**（`**zh_CN` / `en_US**`）。  
- **构建**：`**npm run build:prod`** 已通过。

## 续接工作记录（2026-05-12，预算明细 / 预算执行 / 字段变更 / 状态变更：未选项目说明与跳转）

- `**plus-ui-ts/src/views/rpm/project/budget/item/index.vue`**：在原有跨项目 `**el-alert`**（`**rpmBudgetManage.portfolioOverviewHint**`）下增加 「去经费看板」（`**/rpm/funding/budgetManage**`，`**rpm:budgetManage:query`**）、**「去项目预算」**（`**/rpm/funding/budget`**，`**rpm:budget:list**`）；文案复用 `**rpmBudget.goBudgetManage**`、新增 `**rpmBudget.goProjectBudget**`。  
- `**plus-ui-ts/src/views/rpm/project/budgetExecution/index.vue**`：未选项目时 `**el-alert**`（仍用 `**rpmBudgetManage.portfolioOverviewHint**`）；跳转 **经费看板 / 项目预算 / 预算明细**（`**/rpm/funding/budgetItem`**，`**rpm:budgetItem:list`**）；`**useRouter**` 与 `**rpmBudgetExecution.goBudgetItem**`。  
- `**plus-ui-ts/src/views/rpm/project/changeRequest/index.vue**`：未选项目 `**rpmChangeRequest.portfolioOverviewHint**` + 保留原 `**alert**`；**去项目管理 / 去流程留痕**（`**rpm:project:list`**）；`**useRouter`**。  
- `**plus-ui-ts/src/views/rpm/project/statusRequest/index.vue**`：未选项目 `**rpmStatusRequest.portfolioOverviewHint**` + 保留原 `**alert**`；同上跳转；`**useRouter**`。  
- **国际化**：上述新键及 `**zh_CN` / `en_US`** 已补全。  
- **构建**：`**npm run build:prod`** 已通过。

## 续接工作记录（2026-05-12，成果归集 / 经费管理：未选项目快捷跳转补强）

- `**plus-ui-ts/src/views/rpm/project/achievementCollection/index.vue`**：在 `**portfolioOverviewHint`** 的 `**el-alert**` 下增加 「去项目管理」（`**/rpm/projectManage**`，`**rpm:project:list`**）、**「去成果登记维护」**（复用 `**goAchievementRegister`**，`**rpm:achievement:list**`），便于汇总加载前后均可跳转。  
- `**plus-ui-ts/src/views/rpm/project/budgetManage/index.vue**`：跨项目视图（未选项目）下 `**action-panel**` 增加 **「去项目管理」**（同上权限与路径）。  
- **国际化**：`**rpmAchievementCollection.goProjectManage`**、`**rpmBudgetManage.goProjectManage`**（`**zh_CN` / `en_US**`）。  
- **构建**：`**npm run build:prod`** 已通过。

## 续接工作记录（2026-05-13，当日工作量全量汇总）


| 模块         | 交付要点                                                                                                                                                                                   |
| ---------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **协作与文档**  | `**rpm_session_handoff.md` 仅文末追加** 约定；`**.cursor/rules/rpm-session-handoff-append-only.mdc`**；历史小节 URL 指针化，避免与文末双轨维护。                                                                  |
| **路由与菜单**  | 成果 `**/rpm/achievementCollection`**、`**/rpm/achievement`** 与 `**sys_menu**` 对齐；组合抽屉 状态变更 → `**/rpm/statusRequest?projectId=**`（`**rpm:statusReq:list**`）。                              |
| **成果**     | 成果登记：跨项目汇总、**「去成果归集」**、`**v-for` 遮蔽 `t()`** 修复；成果归集：未选项目 **去项目管理 / 去成果登记**（不依赖汇总加载）；`**rpm_achievement_collection_menu_role_bind_supplement.sql`** + 本机执行记录见专节。                        |
| **预算与经费**  | 项目预算：跨项目说明 + 看板三指标 + **去经费看板** + `**rpmBudget.goProjectBudget`**；预算明细：看板文案下 **去经费看板 / 去项目预算**；预算执行：跨项目说明 + **看板 / 项目预算 / 预算明细** 三入口；经费管理：跨项目 **action-panel** 增加 **去项目管理**。            |
| **里程碑与填报** | 里程碑 / 周期填报：`**portfolioOverviewHint`** 与原有 `**alert` 双条**；互跳 **里程碑 ↔ 周期填报**、**项目管理**；里程碑详情：缺 `**projectId`** 时 **长引导 `el-alert` + `el-empty` + 双按钮**。                                  |
| **材料与留痕**  | 项目材料：跨项目 `**el-alert`** + **项目管理 / 流程留痕**；流程留痕：在 `**portfolioAlert`** 下 **项目管理 / 项目材料**。                                                                                               |
| **变更与状态**  | 字段变更 / 状态变更申请：`**portfolioOverviewHint`** + 原 `**alert`** + **项目管理 / 流程留痕**；均补 `**useRouter`**。                                                                                        |
| **国际化**    | 上述页面新增 `**zh_CN` / `en_US`** 键（含 `**rpmBudget.goProjectBudget`**、`**rpmBudgetExecution.goBudgetItem`**、各 `**goProjectManage` / `goProcessTrace**`、里程碑详情 `**missingProjectIdHint**` 等）。 |
| **验证**     | 各轮前端改动均经 `**plus-ui-ts` `npm run build:prod`** 通过。                                                                                                                                     |


**备忘（未编码）**：其他环境按需执行 `**rpm_achievement_collection_menu_role_bind_supplement.sql`**；择机再扫 `**router.push` 与 `sys_menu`**；`**apply/plan`、`apply/rule**` 等非「项目下拉」页若需同类 UX 需单独定稿。

## 续接工作记录（2026-05-14，计划实施：环境索引 + 登录 JWT 兜底 + 验收复跑 + P1 双路径 + Epic 索引）

### SQL 与文档索引

- 新增主库首次对齐顺序说明（仅文档型 `SOURCE` 清单）：`**script/sql/rpm_main_safe_bootstrap_order.sql**`（工作流权限 → 可选 `form_path` → 角色种子/绑定 → 成果归集菜单兜底 → 可选一致性校验）。  
- `**script/sql/rpm_slave_safe_patches_order.sql**` 文末增加指针，指向上述主库顺序文件。

### 后端：并发登录踢旧 token 时 JWT 解析失败

- **现象**：Redis 中存在**其他密钥**签发的历史 JWT；新登录触发 `logoutByMaxLoginCount` → `UserActionListener#doLogout` 内 `StpUtil.getExtra(tokenValue, …)` 解析旧串报 `SaJwtException: jwt 签名无效`，导致 `/auth/login` 返回 500，脚本化验收无法登录。  
- **修复**：`**UserActionListener`** 中 `**doLogout`** / `**doKickout`** / `**doReplaced`** 统一走 `**removeOnlineTokenBestEffort`**：`getExtra` 失败时记录 warn 并仍 `**RedisUtils.deleteObject(ONLINE_TOKEN_KEY + tokenValue)`**。

### 验收与脚本（本机 GraalVM 21 起 `ruoyi-admin.jar`、`--spring.profiles.active=dev`）

- `**rpm_api_serial_acceptance.ps1**`（全量，非 QuickMode）→ **exit 0**。  
- `**rpm_phase2_e2e_workflow_http.ps1`**（默认驳回+撤销）→ **exit 0**。  
- 从库若存在 `**change_status=APPROVING`** 残留导致字段变更脚本 `**520107`**，可执行：`UPDATE rpm_project_change SET change_status='REJECTED' WHERE project_id=<项目ID> AND change_status='APPROVING'`（联调库按需）；随后 `**rpm_phase2_e2e_change_workflow_http.ps1`** → **exit 0**。  
- `**rpm_p0_guard.ps1`**（无 `-Phase1RoleGate`）此前已 **exit 0**；叠加 `-Phase1RoleGate` 时若 MySQL 报 **Too many connections**，属环境连接数限制，与脚本逻辑无关。

### 前端 P1：审批双路径提示

- `**plus-ui-ts/src/views/rpm/approval/manage/index.vue`**：列表上方 `**el-alert`**（`**rpmApproval.pageGuide.***`）+ 跳转立项审批待办（`**/task/taskWaiting?flowCode=rpm_project_approval**`）。  
- `**plus-ui-ts/src/views/workflow/task/taskWaiting.vue**`：立项审批待办提示下增加「**前往审批管理**」链至 `**/rpm/approval/manage`**（`**workflowTaskWait.goApprovalManage`**）。  
- 国际化：`**zh_CN.ts**` / `**en_US.ts**`。

### 路由巡检（RPM 视图）

- 已检索 `**plus-ui-ts/src/views/rpm/**/*.vue**` 内 `**router.push**`：未发现 `**/rpm/achv/**` 等历史错误前缀；成果相关路由为 `**/rpm/achievement**`、`**/rpm/achievementCollection**`。

### 构建与单测

- `**mvn -pl ruoyi-modules/ruoyi-rpm test**` → 通过。  
- `**plus-ui-ts` `npm run build:prod**` → 通过。

### 概要设计 §6.1 外扩 Epic 索引（单独立项，非本迭代必达）


| 建议 Epic ID        | 主题              | 说明（与 `rpm_lifecycle_acceptance.md` §6.1 对齐） |
| ----------------- | --------------- | ------------------------------------------- |
| RPM-EPIC-MSG      | 消息通道扩展          | 云之家 / 推送 / 短信等与月度填报提醒联动                     |
| RPM-EPIC-TIME     | 工时报表            | 扩展 `rpm_project_period_record` 或独立工时表       |
| RPM-EPIC-BUDVER   | 预算版本流           | 版本化与负责人、人事主数据对接                             |
| RPM-EPIC-MTWF     | 多租户 × Warm-Flow | 流程定义按租户发布与权限专项验证                            |
| RPM-EPIC-TRACE-UI | 流程时间线只读聚合       | 多数据源统一展示（体验增强）                              |


## 续接工作记录（2026-05-14，申报计划/规则页运营导航）

- **背景**：`rpm_session_handoff.md` 备忘中「`**apply/plan`、`apply/rule`** 非项目下拉页若需同类 UX 需单独定稿」——本次按与经费/项目模块一致的 **顶部说明 + 快捷链** 落地，路径与动态菜单及工作台一致：`/rpm/project`、`/rpm/applyPlan`、`/rpm/applyRule`、`/rpm/projectManage`。  
- **前端**：`**plus-ui-ts/src/views/rpm/apply/plan/index.vue`**、`**plus-ui-ts/src/views/rpm/apply/rule/index.vue`** 增加 `**el-alert**`；权限分别绑定 `**rpm:project:list**`、`**rpm:rule:list**` / `**rpm:plan:list**`。  
- **国际化**：`**rpmApplyPlan.navHint.*`**、`**rpmApplyRule.navHint.*`**（`**zh_CN.ts**` / `**en_US.ts**`）。  
- **验证**：`**npm run build:prod`** 通过。

## 续接工作记录（2026-05-14，申报计划/规则页全量 i18n）

- **范围**：`**plus-ui-ts/src/views/rpm/apply/plan/index.vue`**、`**plus-ui-ts/src/views/rpm/apply/rule/index.vue`** 内筛选区、表格、弹窗表单、按钮、确认框、成功提示、`**el-form` 校验** 全部由硬编码中文改为 `**useI18n().t`**；校验规则改为 `**computed<FormRules>`**（随语言切换更新）。  
- **语言包**：`**rpmApplyPlan`** / `**rpmApplyRule`** 下增补 `**search`**、`**actions`**、`**table**`、`**form**`、`**dialog**`、`**dialogTitle**`、`**rules**`、`**confirm**`、`**msg**`（`**zh_CN.ts**` / `**en_US.ts**`）；规则页列表空类别/阶段展示沿用 `**rpmApplyRule.table.emptyCell**`（原 `-`）。  
- **验证**：`**npm run build:prod`** 通过。

## 续接工作记录（2026-05-14，项目申报页 ↔ 申报计划/规则互链）

- **前端**：`**plus-ui-ts/src/views/rpm/project/index.vue`** 顶部「经费入口说明」`**el-alert`** 下增加 **申报计划**（`**/rpm/applyPlan`**，`**rpm:plan:list`**）、申报规则（`**/rpm/applyRule**`，`**rpm:rule:list**`）快捷链；新增 `**goApplyPlan**` / `**goApplyRule**`。  
- **国际化**：`**projectApply.fundingGuide`** 增补 `**linkApplyPlan`**、`**linkApplyRule`**，并略扩展 `**body**` 一句说明与运营页对齐（`**zh_CN.ts**` / `**en_US.ts**`）。  
- **验证**：`**npm run build:prod`** 通过。

## 续接工作记录（2026-05-14，工作台快捷入口与运营页文案对齐）

- **范围**：`**plus-ui-ts/src/lang/zh_CN.ts`**、`**en_US.ts`** 中 `**dashboard.quickEntries.applyPlan**` / `**applyRule**` 的 title / desc：中文说明与 `**rpmApplyPlan.navHint**`、`**rpmApplyRule.navHint**` 叙述方向一致；英文 **title** 与 `**projectApply.fundingGuide.linkApplyPlan`** / `**linkApplyRule`** 采用同一套 **sentence case**（`**Application plans`** / `**Application rules`**），**desc** 与运营页「计划窗口—规则校验」互依关系一致。  
- **验证**：`**npm run build:prod`** 通过。

## 续接工作记录（2026-05-14，工作台经费类快捷入口与 fundingGuide 对齐）

- **范围**：`**dashboard.quickEntries`** 中 `**applyBudget`**、`**projectBudget`**、`**budgetExecution**`、`**budgetManage**`（`**zh_CN.ts**` / `**en_US.ts**`）：中文 desc 与 `**projectApply.fundingGuide**`（立项前在编辑弹窗预算分区）及 `**projectManage.fundingGuide`**（在研后科研经费侧栏、经费看板跨项目归集）口径一致；英文 title 对上述四条采用与链式文案一致的 sentence case（如 `**Application budget`**、`**Project budget**`）。  
- **验证**：`**npm run build:prod`** 通过。

## 续接工作记录（2026-05-14，工作台 quickEntries 英文 title 全量 sentence case）

- **范围**：`**plus-ui-ts/src/lang/en_US.ts`** → `**dashboard.quickEntries`** 中剩余 **Title Case** 的 `**applyProject`**、`**projectPortfolio`**、`**orgUsers**` 的 title 改为 sentence case（`**Project application**`、`**Project portfolio**`、`**Organizations and users**`），与已统一的计划/规则/经费类快捷入口一致。  
- **验证**：`**npm run build:prod`** 通过。

## 续接工作记录（2026-05-14，工作台 dashboard 英文 stats / 图表 sentence case）

- **范围**：`**plus-ui-ts/src/lang/en_US.ts`** → `**dashboard`**：`**quickAccessHeader`**、`**recentItemsHeader**`、`**trendTitle**`、`**last6Months**` / `**12**` / `**24Months**`；`**stats.*.label**`（8 张统计卡）；`**chart**` 图例与坐标轴文案，统一为 sentence case，与 `**quickEntries**` 风格一致。  
- **验证**：`**npm run build:prod`** 通过。

## 会话摘要 · 今日工作总结（2026-05-15）

> **日维度归口**：以下汇总 **2026-05-15** 当次续接会话内交付；技术明细已分条落在本文 **2026-05-14** 各「续接工作记录」小节（自「工作台快捷入口与运营页文案对齐」至「工作台 dashboard 英文 stats / 图表 sentence case」），本节便于值班/周会一眼扫读。

### 交付一览

1. **工作台快捷入口（申报计划 / 申报规则）**
  - 调整 `**plus-ui-ts/src/lang/zh_CN.ts`**、`**en_US.ts`** 中 `**dashboard.quickEntries.applyPlan**`、`**applyRule**` 的 title / desc：中文与 `**rpmApplyPlan.navHint**`、`**rpmApplyRule.navHint**` 叙述方向一致；英文 **title** 与 `**projectApply.fundingGuide`** 链式文案统一为 **sentence case**（如 `**Application plans`** / `**Application rules`**）。
2. **工作台快捷入口（经费类四条）**
  - 调整 `**applyBudget`**、`**projectBudget`**、`**budgetExecution**`、`**budgetManage**` 的中英文 desc / title：与 `**projectApply.fundingGuide**`（立项前在编辑弹窗预算分区）及 `**projectManage.fundingGuide**`（在研侧栏科研经费、跨项目经费看板）口径一致；经费相关英文 **title** 采用 **sentence case**。
3. **工作台快捷入口（其余英文 title）**
  - `**applyProject`**、`**projectPortfolio`**、`**orgUsers**` 的 **title** 改为 **sentence case**（与计划/规则/经费类入口风格一致）。
4. **工作台首页英文版式用语**
  - `**dashboard`** 下 **面板标题**、**趋势区标题**、**近 6/12/24 个月** 文案；**8 张统计卡 `stats.*.label`**；**趋势图 `chart`** 图例与坐标轴 — 全部统一为 **sentence case**（`**bannerTitle`**、`**stats.*.tip`** 未改，避免产品名与提示句被过度「碎句化」）。
5. **验证**
  - 上述前端改动均经 `**plus-ui-ts`** 下 `**npm run build:prod`** 通过。

### 涉及文件（便于 diff / 回滚）

- `**plus-ui-ts/src/lang/zh_CN.ts`**（工作台 `**dashboard.quickEntries`** 中计划/规则/经费类 **desc** 等）  
- `**plus-ui-ts/src/lang/en_US.ts`**（工作台 `**dashboard`** 多块 **sentence case** 收敛）  
- 本文档 `**docs/rpm_session_handoff.md`**（按约定 **仅文末追加** 续接小节与本 **5-15 日汇总**）


---

> **归档说明**：本文件为 **2026-05-06 ~ 2026-05-18** 的会话交接历史（handoff2）。
> **2026-05-19 起** 见 **docs/rpm_session_handoff3.md**

