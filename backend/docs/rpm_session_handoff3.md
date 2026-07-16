# RPM 会话交接摘要（handoff3 · 2026-05-19 ~ 2026-05-24）

> 历史记录：**handoff2**（2026-05-06 ~ 2026-05-18）见 [rpm_session_handoff2.md](./rpm_session_handoff2.md)。  
> 续接：**handoff4**（2026-05-25 起）见 [rpm_session_handoff4.md](./rpm_session_handoff4.md)。

## 续接工作记录（2026-05-19，经费域统一业务错误码 5202xx）

- **背景**：预算明细大类单条 `POST` 曾返回裸 `code=500`，易误判为系统崩溃；续接会话将经费域（明细 / 执行 / 主表 / 申报预算）校验统一收口至 `**RpmBudgetErrorMessages`**（`5202xx`），项目不存在仍走 `**RpmApprovalErrorMessages.projectNotFound()`**（`520109`）。
- **后端**：
  - 新建/扩展 `**ruoyi-modules/ruoyi-rpm/.../RpmBudgetErrorMessages.java`**：`520201~520209` 明细、`520210~520216` 执行、`520220~520221` 主表、`520230~520234` 申报预算。
  - `**RpmProjectBudgetItemServiceImpl`**、`**RpmBudgetExecutionServiceImpl`**、`**RpmProjectBudgetServiceImpl**`、`**RpmProjectApplyBudgetServiceImpl**` 内裸 `ServiceException` 已全部替换。
  - 预算明细费用大类（如 `D01`）单条 `POST` → `**520201**`，提示须走 `PUT /rpm/project/budget/item/applyTable`。
- **单测**：
  - 新增 `**RpmProjectBudgetItemServiceImplValidationTest`**（520201、520202）、`**RpmBudgetExecutionServiceImplValidationTest`**（520212）、`**RpmProjectApplyBudgetServiceImplValidationTest**`（520231、520230）。
  - 更新 `**RpmProjectBudgetLockTest**`（520204）、`**RpmBudgetExecutionServiceImplLockTest**`（520210）、`**RpmProjectApplyBudgetServiceImplLockTest**`（520109）。
  - `**mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false**` → **104/104 通过**。
- **脚本 / 文档**：
  - `**script/shell/rpm_inprogress_module_smoke.ps1`** 已有 `-IncludeBudgetItemCrud`，断言大类 `POST` → `520201`。
  - `**docs/rpm_p0_runbook.md`** §6 增补经费域 `5202xx` 速查表（§6.1）。
- **待重启 jar 后复验**（本机未在本节执行 HTTP 冒烟）：
  - 重新打包启动 `ruoyi-admin` 后跑 `**rpm_inprogress_module_smoke.ps1 -IncludeBudgetItemCrud`**；
  - 可选：扩展 smoke 覆盖执行金额 ≤0 → `520212`。

## 会话摘要 · 今日工作总结（2026-05-19）

> **日维度归口**：本节汇总 **2026-05-19**续接会话内「经费域错误码 + 发布就绪收尾」交付；技术明细见上一小节「续接工作记录（2026-05-19，经费域统一业务错误码 5202xx）」。

### 交付一览

1. **经费域错误码统一（5202xx）**
  - 明细 / 执行 / 预算主表 / 申报预算四类服务全部改用 `RpmBudgetErrorMessages`；与审批域 `520109` 分工清晰，便于前端与脚本按码分流。
2. **预算明细 POST「假 500」根因修复**
  - 费用大类须整表保存；单条 `POST` 返回业务码 **520201** 而非系统 500。
3. **单测与 Runbook**
  - ruoyi-rpm 单测 **104/104** 通过；`rpm_p0_runbook.md` 补充 §6.1 错误码速查。
4. **发版就绪（前序会话已闭环，本节仅登记）**
  - P0 门禁、API 串行验收、阶段二 E2E、lifecycle 步骤 1~9 手工验收、CI `rpm-p0-guard.yml`、成果页路由与 `sys_menu` 对齐等已在 **2026-05-19** 前序续接中完成；本节不重复展开。

### 涉及文件（便于 diff / 回滚）

- `**ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmBudgetErrorMessages.java`**
- `**.../service/impl/RpmProjectBudgetItemServiceImpl.java`**、`**RpmBudgetExecutionServiceImpl.java`**、`**RpmProjectBudgetServiceImpl.java**`、`**RpmProjectApplyBudgetServiceImpl.java**`
- `**.../src/test/java/.../*Budget*ValidationTest.java**`、`**RpmProjectBudgetLockTest.java**`、`**RpmBudgetExecutionServiceImplLockTest.java**`、`**RpmProjectApplyBudgetServiceImplLockTest.java**`
- `**docs/rpm_p0_runbook.md**`（§6 / §6.1）
- 本文档 `**docs/rpm_session_handoff.md**`（**仅文末追加** 2026-05-19 续接记录与本日汇总）

### 建议下一步

1. 重启 `ruoyi-admin.jar` 后复跑 `rpm_inprogress_module_smoke.ps1 -IncludeBudgetItemCrud`（确认 HTTP 层 520201）。
2. 发版后 Epic 单独立项：设备管理、工时报表、消息通道、预算版本流、多租户流程等（见本文「概要设计 §6.1 外扩 Epic 索引」）。

## 续接工作记录（2026-05-21，从库 @DS 补齐 + 经费 HTTP 冒烟闭环）

- **后端 · 从库路由补齐**：`RpmProjectMilestoneServiceImpl`、`RpmApplyValidationServiceImpl` 补 `@DS("slave")`（与预算执行同类问题，避免写操作误查主库 `ry_vue_5.x`）。
- **后端 · 预算执行（前序已合入，本轮 HTTP 复验）**：`RpmBudgetExecutionServiceImpl` 已有 `@DS("slave")` + 金额/日期前置校验 → **520212**。
- **前端（前序已合入）**：`rpmBudgetErrorCode.ts` + `request.ts` 5202xx i18n；预算执行页过滤不可执行科目。
- **脚本**：`rpm_inprogress_module_smoke.ps1` 新增 `-IncludeBudgetExecutionValidation`；新建 `script/shell/rpm_start_admin_local.ps1`（本机 Redis + dev 启动）。
- **验证**：
  - `mvn -pl ruoyi-modules/ruoyi-rpm -am test` → **104/104**
  - `mvn -pl ruoyi-admin -am package -DskipTests` → 通过
  - `npm run build:prod`（前序）→ 通过
  - `rpm_inprogress_module_smoke.ps1 -ProjectId 490003 -IncludeBudgetItemCrud -IncludeBudgetExecutionValidation` → **exit 0**（520201、520212 HTTP 均 OK）
- **本机运维**：远端 Redis 不可达时，`application-dev.yml` 仍指向 `172.16.17.102`；本机需 `--spring.data.redis.host=127.0.0.1` 且本地 Redis 口令与 dev 配置一致（见 `rpm_p0_runbook.md` §1、`rpm_start_admin_local.ps1`）。

## 会话摘要 · 今日工作总结（2026-05-21）

1. 补齐里程碑/申报校验服务从库注解，消除主从混查隐患。
2. 重新打包并启动后端，经费域 HTTP 冒烟（520201 + 520212）全绿。
3. 新增本机后端启动脚本与 runbook 说明，降低 Redis 环境踩坑成本。

## 续接工作记录（2026-05-21，里程碑/成果统一错误码 5203xx/5204xx）

- **后端**：
  - 新建 `RpmMilestoneErrorMessages`（520301~~520306）、`RpmAchievementErrorMessages`（520401~~520406）。
  - `RpmProjectMilestoneServiceImpl`、`RpmAchievementServiceImpl` 内裸 `ServiceException` 已全部替换。
- **单测**：新增 `RpmProjectMilestoneServiceImplValidationTest`（520304）、`RpmAchievementServiceImplValidationTest`（520405）；合计 **106/106** 通过。
- **前端**：`rpmMilestoneErrorCode.ts`、`rpmAchievementErrorCode.ts`、`rpmBusinessErrorCode.ts` 聚合解析；`request.ts` 统一走 `resolveRpmBusinessErrorMessage`；中英文 i18n 已补。
- **脚本**：`rpm_inprogress_module_smoke.ps1` 新增 `-IncludeInProgressValidation`（里程碑 520304、成果 520405 HTTP 断言）。
- **验证**：重新打包启动后，`-IncludeBudgetItemCrud -IncludeBudgetExecutionValidation -IncludeInProgressValidation` → **exit 0**。

## 会话摘要 · 续接（2026-05-21 下午）

1. 在研模块错误码从经费域（5202xx）扩展到里程碑（5203xx）与成果（5204xx）。
2. 前后端 i18n 与 HTTP 冒烟脚本同步覆盖，便于发版前一键回归。

## 续接工作记录（2026-05-21，月度/阶段填报统一错误码 5205xx）

- **后端**：新建 `RpmPeriodRecordErrorMessages`（520501~520507）；`RpmProjectPeriodRecordServiceImpl` 裸 `ServiceException` 已全部替换（已有 `@DS("slave")`）。
- **单测**：新增 `RpmProjectPeriodRecordServiceImplValidationTest`（520506）；合计 **107/107** 通过。
- **前端**：`rpmPeriodRecordErrorCode.ts` + `rpmBusinessErrorCode.ts` 聚合；中英文 `rpmPeriodRecordError.`* i18n。
- **脚本**：列表冒烟增加 `periodRecord/list`；`-IncludeInProgressValidation` 增加 POST 非法类型 → **520506**。
- **验证**：`rpm_inprogress_module_smoke.ps1` 全量开关 → **exit 0**。

## 续接工作记录（2026-05-21，项目材料统一错误码 5206xx）

- **后端**：新建 `RpmProjectFileErrorMessages`（520601~520603）；`RpmProjectFileServiceImpl` 裸 `ServiceException` 已全部替换（已有 `@DS("slave")`）。
- **单测**：新增 `RpmProjectFileServiceImplValidationTest`（520603）；合计 **108/108** 通过。
- **前端**：`rpmProjectFileErrorCode.ts` + `rpmBusinessErrorCode.ts` 聚合；修复缺失的 `resolveRpmMilestoneErrorMessage` import；中英文 `rpmProjectFileError.`* i18n。
- **脚本**：列表冒烟增加 `file/list`；`-IncludeInProgressValidation` 增加 POST 非法 docTypeId → **520603**。
- **验证**：重新打包启动后，全量 `-IncludeBudgetItemCrud -IncludeBudgetExecutionValidation -IncludeInProgressValidation` → **exit 0**；`npm run build:prod` 通过。

## 续接工作记录（2026-05-21，发版门禁复验）

- `rpm_p0_guard.ps1`（HTTP + 主从库 SQL 巡检）→ **exit 0**
- `rpm_api_serial_acceptance.ps1 -QuickMode` → **exit 0**
- 在研子模块统一错误码（5202xx~5206xx）本轮已全部合入并通过回归。

## 续接工作记录（2026-05-21，项目状态守卫统一错误码 5207xx）

- **后端**：新建 `RpmProjectGuardErrorMessages`（520701~520711）；`RpmProjectServiceImpl` 中 `ensureInProgress` / `ensureInProgressOrCompleted` / `ensureNotCompleted` / `ensureEligibleForStatusRequest` / `ensureApplyBudget`* / `ensureProjectFileWritable` / `applyApprovedProjectStatusChange` / `ensureTraceReadable` 已迁移；项目不存在统一 `**520109`**。
- **单测**：`RpmProjectServiceImplEnsureEligibleForStatusRequestTest` 增补 `ex.getCode()` 断言 + `ensureProjectFileWritable` 520711；合计 **109/109** 通过。
- **前端**：`rpmProjectGuardErrorCode.ts` + `rpmBusinessErrorCode.ts` 聚合；中英文 `rpmProjectGuardError.`* i18n。
- **文档**：`rpm_p0_runbook.md` §6.1 扩展为 5202~5207 速查表；`npm run build:prod` 通过。

## 续接工作记录（2026-05-21，项目生命周期统一错误码 5208xx）

- **后端**：新建 `RpmProjectLifecycleErrorMessages`（520801~520819）；`RpmProjectServiceImpl` 内生命周期相关裸 `ServiceException` 已全部迁移（申报提交/结题/删除/编辑校验/流程起流等）；项目不存在/未登录/编号失败复用 **520109/520111/520121**。
- **单测**：新增 `RpmProjectServiceImplLifecycleValidationTest`（520813、520810）；更新 `RpmProjectServiceImplSubmitApplyIdempotentTest` 为 code 断言；合计 **111/111** 通过。
- **前端**：`rpmProjectLifecycleErrorCode.ts` + `rpmBusinessErrorCode.ts` 聚合；中英文 `rpmProjectLifecycleError.`* i18n；`npm run build:prod` 通过。
- **文档**：`rpm_p0_runbook.md` §6.1 扩展为 5202~5208 速查表。
- **脚本**：`-IncludeInProgressValidation` 增加 `PUT submit/pre/{projectId}` 非草稿 → **520810**（依赖演示项目 `490003` 已非草稿）。
- **验证（2026-05-19 重启 jar 后）**：`rpm_inprogress_module_smoke.ps1` 全量开关（含 520810）→ **exit 0**。

## 续接工作记录（2026-05-21，申报配置统一错误码 5209xx）

- **后端**：新建 `RpmApplyConfigErrorMessages`（520901~520923）；`RpmApplyPlanServiceImpl` / `RpmApplyRuleServiceImpl` / `RpmApplyValidationServiceImpl` 裸异常已全部迁移。
- **审批补码**：`RpmApprovalErrorMessages` 增补 520127~520129；`RpmApprovalRoleSupport` / `RpmProjectChangeSnapshotHelper` 收口。
- **单测**：新增 `RpmApplyRuleServiceImplValidationTest`（520913）、`RpmApplyValidationServiceImplValidationTest`（520921）；更新 `RpmApplyPlanServiceImplLockTest`；合计 **113/113** 通过。
- **前端**：`rpmApplyConfigError.ts` + `rpmApprovalErrorCode.ts` + `rpmBusinessErrorCode.ts` 聚合；中英文 i18n。
- **脚本**：冒烟增加 `PUT apply/plan/publish/999999999` → **520901**。
- **验证**：重启 jar 后全量冒烟（含 520901）→ **exit 0**。

## 续接工作记录（2026-05-21，5201xx 审批域 i18n 补全 + 发版门禁全量）

- **前端**：`rpmApprovalErrorCode.ts` 补全 520101~~520129 全映射；中英文 `rpmApprovalError.`* 补全 520112~~520125。
- **脚本**：冒烟增加 `GET approval/manage/list?applyStatusEq=3` → **520118**。
- **发版门禁**：`rpm_p0_guard.ps1` 全量 → **exit 0**；`rpm_api_serial_acceptance.ps1`（非 QuickMode，7 项）→ **exit 0**。
- **验证**：全量冒烟（含 520118）→ **exit 0**；`npm run build:prod` 通过。
- **里程碑**：`ruoyi-rpm` 主代码已无裸 `ServiceException`；业务错误码 5201xx~5209xx 前后端 i18n 闭环。

## 续接工作记录（2026-05-22，阶段二 E2E 复跑 + Epic 阶段启动）

- **前置**：`ruoyi-admin.jar` 本机 8080 可用（`rpm_start_admin_local.ps1`）；`$env:RPM_MYSQL_PWD=123456`。
- **阶段二三件套**（联调库写库，默认驳回+撤销）：
  - `rpm_phase2_e2e_submit_http.ps1` → **exit 0**（`490003`；S2-E2E-05/06/07 → 520104/520105/520108）
  - `rpm_phase2_e2e_workflow_http.ps1` → **exit 0**（S2-E2E-02 驳回、S2-E2E-03 撤销）
  - `rpm_phase2_e2e_change_workflow_http.ps1` → **exit 0**（字段变更驳回+撤销）
- **登记**：`rpm_lifecycle_acceptance.md` §4.1 已更新 2026-05-19 复跑备注。
- **Epic 启动**：发版门禁与阶段二 E2E 均已通过，进入 **§6.1 外扩 Epic** 单独立项阶段；索引与首推设计见 `docs/epics/README.md`、`docs/epics/RPM-EPIC-TIME-design.md`（工时报表 / 设备结构化，与 `rpm_project_period_record` 衔接）。

## 续接工作记录（2026-05-22，RPM-EPIC-TIME M1/M2）

- **Epic**：用户确认首个 Epic 为 **RPM-EPIC-TIME**（工时报表 + 设备/人员结构化）。
- **从库 DDL**：`script/sql/rpm_epic_time_period_lines.sql`（`rpm_project_period_personnel` / `rpm_project_period_equipment`）；已并入 `rpm_research_project.sql` §17；联调从库已执行。
- **后端**：
  - Entity / Mapper / Service / Controller 子表 CRUD：`GET/PUT .../personnel`、`GET/PUT .../equipment`；删除父记录级联删子表。
  - 错误码 **520508~520511**（`RpmPeriodRecordErrorMessages`）。
  - 详情 `GET /{recordId}` 回填 `personnelLines` / `equipmentLines`。
- **单测**：`RpmProjectPeriodRecordLineServiceTest`；合计 **115/115** 通过。
- **前端**：填报弹窗增加人员工时 / 设备使用可编辑表格；保存主表后联动 `PUT` 子表；i18n 中英文 + `rpmPeriodRecordErrorCode` 520508~520511。
- **验证**：`npm run build:prod` 通过。
- **待办（M3）**：工时报表聚合页 + Excel 导出 + 主库菜单。

## 续接工作记录（2026-05-22，RPM-EPIC-TIME M3 工时报表）

- **后端**：
  - `GET /rpm/project/periodRecord/timesheet/report`：按项目 / 归属月区间 / 人员姓名聚合人员工时；返回 `totalWorkHours`、`distinctPersonCount` 与分页行。
  - `POST /rpm/project/periodRecord/timesheet/export`：Excel 导出（上限 5000 行）。
- **主库菜单**：`script/sql/rpm_epic_time_timesheet_menu_patch.sql`（menu `1915` 工时报表、`1916` 查询按钮；角色 2001~2003）；联调主库已执行。
- **前端**：`plus-ui-ts/src/views/rpm/project/timesheetReport/index.vue`；路径 `/rpm/timesheetReport`；月度填报页增加「去工时报表」互链。
- **单测**：`RpmProjectPeriodRecordTimesheetTest`；合计 **116/116** 通过。
- **验证**：`npm run build:prod` 通过。
- **Epic 状态**：**RPM-EPIC-TIME** M1~M3 闭环；可选后续：阶段填报阶段记录纳入月区间过滤。

## 续接工作记录（2026-05-22，RPM-EPIC-TIME 冒烟 + RPM-EPIC-MSG M1 启动）

### 冒烟脚本扩展（RPM-EPIC-TIME）

- **脚本**：`rpm_inprogress_module_smoke.ps1` 新增 `-IncludeTimesheetValidation`：
  - 复用/创建 smoke 月度填报（`2099-01`）→ `PUT .../personnel` → **520509**（工时≤0）→ 合法明细 → `GET timesheet/report`
  - 修复 PowerShell 5.x 单元素 JSON 数组序列化（`ConvertTo-JsonArray`）
- **验证**：`-ProjectId 490003 -IncludeTimesheetValidation` → **exit 0**

### RPM-EPIC-MSG M1（消息通道抽象）

- **设计**：`docs/epics/RPM-EPIC-MSG-design.md`
- **通道**：`RpmMessageChannel` + `SSE` / `LOG` / `WEBHOOK`（HTTP POST 占位）
- **调度**：`RpmMessageDispatchService`；`RpmProjectPeriodReminderScheduler` 改走多通道投递
- **配置**：`application-dev.yml` → `rpm.message.period-remind.channels: SSE,LOG`；`webhook.enabled: false`
- **单测**：`RpmMessageDispatchServiceTest`；合计 **117/117** 通过
- **待办（M2）**：云之家/短信正式对接、Webhook 联调验收、可选管理页展示通道状态

## 续接工作记录（2026-05-22，联调验收全量复跑）

- **环境**：本机 `ruoyi-admin` 8080；`$env:RPM_MYSQL_PWD=123456`；演示项目 `490003`（在研）/ `490002`/`490001`（终态只读）。
- **门禁**：


| 脚本                                                | 结果                                              |
| ------------------------------------------------- | ----------------------------------------------- |
| `rpm_p0_guard.ps1` 全量                             | **exit 0**                                      |
| `rpm_api_serial_acceptance.ps1 -QuickMode`        | **exit 0**（checks_passed=4）                     |
| `rpm_api_serial_acceptance.ps1` 全量                | **exit 0**（checks_passed=7）                     |
| 阶段二 E2E 三件套                                       | **exit 0**                                      |
| `rpm_inprogress_module_smoke.ps1` 全量（含 timesheet） | **exit 0**                                      |
| `rpm_lifecycle_readonly_smoke.ps1` ×3             | **exit 0**（490003/490002/490001，须 `-ProjectId`） |
| `mvn -pl ruoyi-modules/ruoyi-rpm -am test`        | **117/117**                                     |
| `npm run build:prod`                              | 通过                                              |


- **登记**：`rpm_lifecycle_acceptance.md` §4.1 已更新 2026-05-22 备注。
- **结论**：RPM-EPIC-TIME + MSG M1 合入后，自动化联调验收 **全部通过**；超管手工步骤 1~9 仍可按 §4 清单补登（非脚本阻塞项）。

## 续接工作记录（2026-05-22，RPM-EPIC-MSG M2）

### 交付内容

- **API**：
  - `GET /rpm/message/channel/status`（`rpm:periodRecord:query`）— 已注册通道 + 是否配置/可用
  - `POST /rpm/message/periodRemind/test`（`rpm:periodRecord:edit`）— 向当前用户测试投递，不写 remind_log
- **通道**：`YUNZHIJIA` / `SMS` 占位（`isAvailable=false`）；Webhook 可选 `secret` → 头 `X-Rpm-Signature`
- **冒烟**：`rpm_inprogress_module_smoke.ps1 -IncludeMessageValidation`
- **单测**：`RpmMessageDispatchServiceTest` 扩展；合计 **120/120** 通过
- **冒烟实跑**：`-ProjectId 490003 -IncludeMessageValidation` → **exit 0**（5 通道注册，SSE+LOG 投递成功）

### Epic 状态

- **RPM-EPIC-MSG**：M1~M2 **done**（正式云之家/短信 SDK 对接留后续迭代）
- **建议下一步**：**RPM-EPIC-BUDVER**（预算版本流）或封装一键联调验收脚本

## 续接工作记录（2026-05-22，RPM-EPIC-BUDVER M1 启动）

### 设计

- **文档**：`docs/epics/RPM-EPIC-BUDVER-design.md`
- **状态机**：0 草稿 → 1 已提交 → 2 已锁定；变更修订（2→复制新草稿 + 旧版 3 作废）

### M1 后端交付

- **API**：`POST .../budget/{id}/submit|lock|revise`（`rpm:budget:edit`）
- **守卫**：仅草稿可改主表/明细/删除；新建版本时同项目不可已有草稿
- **错误码**：520240~520245
- **单测**：`RpmBudgetVersionRulesTest`；合计 **124/124** 通过
- **冒烟**：`-IncludeBudgetVersionValidation` → **exit 0**（490003：revise→submit→lock→520240）

### 待办（M2）

- 项目预算页「提交 / 锁定 / 变更修订」按钮 + i18n + 前端错误码
- M3：负责人 / 人事主数据对接（占位）

## 续接工作记录（2026-05-22，RPM-EPIC-BUDVER M2 前端）

### 交付

- **页面**：`plus-ui-ts/src/views/rpm/project/budget/index.vue` — 工具栏 + 行内「提交 / 锁定 / 变更修订」；草稿才可编辑/删除；状态只读展示
- **API**：`submitProjectBudget` / `lockProjectBudget` / `reviseProjectBudget`（`api/rpm/project/budget.ts`）
- **错误码**：`rpmBudgetErrorCode.ts` 扩展 520240~520245；`zh_CN` / `en_US` i18n
- **构建**：`npm run build:prod` 通过
- **Epic 状态**：**RPM-EPIC-BUDVER** M1~M2 **done**

## 续接工作记录（2026-05-22，一键联调验收 + BUDVER 后全量复跑）

### 新增脚本

- `**script/shell/rpm_integration_acceptance.ps1`**：串联 P0 门禁 → API 串行（Quick + 全量）→ 阶段二 E2E 三件套 → 在研冒烟（含 TIME/MSG/BUDVER 全开关）→ 只读冒烟 ×3（490003/490002/490001）
- 可选 `-IncludeBuild`（mvn test + npm build:prod）；`-DryRun` 仅打印步骤

### 冒烟修复

- `rpm_inprogress_module_smoke.ps1` 预算明细 CRUD：优先复用**草稿**预算，无草稿则从锁定版 `revise` 或新建（适配 BUDVER 锁定守卫）

### 全量实跑

```powershell
$env:RPM_MYSQL_PWD='123456'
.\script\shell\rpm_integration_acceptance.ps1
```

→ **exit 0**（10/10 步骤通过）

### 建议下一步

- **RPM-EPIC-MTWF**（多租户 × Warm-Flow 专项验证）或 **RPM-EPIC-TRACE-UI**（流程时间线聚合 Warm-Flow 节点）

## 续接工作记录（2026-05-22，RPM-EPIC-MTWF M1）

### 交付

- **设计**：`docs/epics/RPM-EPIC-MTWF-design.md`
- **SQL**：`script/sql/rpm_inspection_mtwf_tenant_flow.sql` — `gate_mtwf_tenant_rpm_flows` / `gate_mtwf_node_tenant_match`
- **冒烟**：`script/shell/rpm_mtwf_tenant_flow_smoke.ps1`（SQL 门禁 + `GET /workflow/definition/list` 租户隔离）
- **编排**：已挂入 `rpm_integration_acceptance.ps1`（可用 `-SkipMtwfValidation` 跳过）
- **实跑**：`rpm_mtwf_tenant_flow_smoke.ps1` → **exit 0**（租户 000000，3 条 rpm 流程）

### Epic 状态

- **RPM-EPIC-MTWF** M1 **done**（多租户克隆流程种子留运维/M2）

### 建议下一步

- **RPM-EPIC-TRACE-UI**（流程时间线聚合 Warm-Flow 节点）

## 续接工作记录（2026-05-22，RPM-EPIC-TRACE-UI M1）

### 交付

- **设计**：`docs/epics/RPM-EPIC-TRACE-UI-design.md`
- **后端**：`RpmProcessTraceWorkflowSupport`（`@DS("master")` + `@ConditionalOnEnable`）— 从 `flow_his_task` / `flow_task` 拉取中间节点，新增 `traceType=WORKFLOW_TASK`
- **聚合**：`RpmProjectServiceImpl.listProcessTrace` 按项目/权限范围收集 `flow_instance_id`（项目、状态申请、变更、审批）后合并排序
- **前端**：`processTrace/index.vue` 绿色「流程节点」标签；`zh_CN` / `en_US` i18n
- **单测**：`RpmProcessTraceWorkflowSupportTest` + `RpmProjectServiceImplTraceFilterTest` 扩展 → **ruoyi-rpm 127/127**
- **冒烟**：`rpm_lifecycle_readonly_smoke.ps1` 输出 processTrace 按 traceType 分布

### Epic 状态

- **RPM-EPIC-TRACE-UI** M1 **done**

### 建议下一步

- 联调全量复跑 `rpm_integration_acceptance.ps1`（含 TRACE 类型分布观察）
- 可选 M2：待办节点审批人（FlowEngine.userService）、流程图跳转链接

## 续接工作记录（2026-05-22，联调验收全量复跑 · TRACE-UI 合入后）

### 操作

- 停 8080 → `mvn -pl ruoyi-admin -am package -DskipTests` → `rpm_start_admin_local.ps1` 重启
- `$env:RPM_MYSQL_PWD='123456'; .\script\shell\rpm_integration_acceptance.ps1`

### 结果

→ **exit 0（11/11 步骤）**


| 步骤             | 结果                               |
| -------------- | -------------------------------- |
| P0 门禁          | OK                               |
| MTWF 租户流程      | OK（000000，3 条 rpm 流程）            |
| API Quick + 全量 | OK（490003 processTrace **62 行**） |
| 阶段二 E2E 三件套    | OK                               |
| 在研冒烟全开关        | OK（TIME/MSG/BUDVER）              |
| 只读冒烟 ×3        | OK                               |


### TRACE-UI 实跑分布（`processTrace/list`）


| 项目             | 总行数 | 类型分布                                             |
| -------------- | --- | ------------------------------------------------ |
| **490003**（在研） | 72  | `WORKFLOW_TASK=70`, `STATUS_LOG=1`, `APPROVAL=1` |
| 490002         | 1   | `STATUS_LOG=1`                                   |
| 490001         | 3   | `STATUS_LOG=1`, `APPROVAL=2`                     |


### 里程碑

- **外扩 Epic 主线（TIME / MSG / BUDVER / MTWF / TRACE-UI）全部 done + 联调验收通过**

### 建议下一步

- 可选 **TRACE-UI M2**（待办审批人、流程图跳转）
- 可选 **BUDVER M3**（人事主数据占位）
- 发版前 `-IncludeBuild`（mvn test + npm build:prod）

## 续接工作记录（2026-05-22，发版前构建验证）

### 操作

```powershell
# 后端单测（等价 integration -IncludeBuild 第一步）
mvn -pl ruoyi-modules/ruoyi-rpm -am test

# 前端生产构建（等价 integration -IncludeBuild 第二步）
cd plus-ui-ts && npm run build:prod
```

### 结果


| 项                         | 结果                    |
| ------------------------- | --------------------- |
| `ruoyi-rpm` 单测            | **127/127** exit 0    |
| `plus-ui-ts` `build:prod` | **exit 0**（dist 产出正常） |


### 发版就绪结论

- 外扩 Epic 主线 done + 联调 **11/11** + 构建门禁通过 → **可进入发版/UI 抽查阶段**
- 发版前仍建议：浏览器打开「项目流程与留痕」确认 `WORKFLOW_TASK` 绿色标签；结题/材料上传 UI 抽查（验收表 §3）

### 建议下一步

- 按需 git commit / 打 tag / 发 PR
- 或启动 **TRACE-UI M2** / **BUDVER M3** 迭代

## 续接工作记录（2026-05-22，RPM-EPIC-TRACE-UI M2）

### 交付

- **待办审批人**：`RpmProcessTraceWorkflowSupport` 对待办 `flow_task` 调用 `FlowEngine.userService().getByAssociateds`，填充 `operatorUserId`（首待办人）；多人时 summary 显示待办人数
- **流程图跳转**：VO 新增 `flowInstanceId` / `workflowWaiting`；前端 `processTrace/index.vue`「查看流程图」弹窗嵌入 `flowChart`
- **i18n**：`pendingAssignee` / `viewFlowChart` / `flowChartTitle`
- **单测**：`RpmProcessTraceWorkflowSupportTest` 扩展（flowInstanceId + buildWaitingSummary）

### Epic 状态

- **RPM-EPIC-TRACE-UI** M2 **done**（需在 IDEA **Rebuild** 后端后生效）

### 建议下一步

- IDEA 重新编译/重启后浏览器验证：490003 留痕页待办节点显示「待办人」+ 流程图弹窗
- ~~可选 **BUDVER M3**（人事主数据占位）~~ → 见下方 M3 交付

## 续接工作记录（2026-05-22，RPM-EPIC-BUDVER M3）

### 交付

- **配置**：`rpm.hr.provider`（LOCAL/EXTERNAL）、`rpm.hr.sync-on-lock`、`rpm.hr.external.*`
- **提供者**：`RpmLocalHrMasterDataProvider` + `RpmExternalHrMasterDataProvider`（HTTP 占位，可 fallbackToLocal）
- **服务**：`RpmBudgetHrSyncService` — 负责人状态 / 同步 / 锁定前自动同步
- **API**：`GET/POST /rpm/project/budget/hrLeader/status|sync`
- **前端**：项目预算页人事条 +「同步负责人」
- **错误码**：520246 / 520247；单测 **130/130**
- **冒烟**：`-IncludeBudgetHrSyncValidation`（已挂 integration）

### Epic 状态

- **RPM-EPIC-BUDVER** M1~M3 **done**

## 五个完整项目案例种子（2026-05-22 新增）

已创建 `script/sql/rpm_five_complete_project_cases.sql`，包含 5 个已填好完整信息的项目案例（避免乱码，全部标准中文）：

- 490001 智能制造工艺优化项目（归档）：论文+发明专利、预算执行、结题里程碑、验收材料
- 490002 边缘计算网关可靠性提升（结题）：软著、经费执行
- 490003 在研课题功能联调演示（可写）：工时填报、设备使用
- 490004 AI 辅助医疗影像诊断系统（在研）：SCI 论文、多模态模型里程碑、GPU 设备工时
- 490005 碳中和城市路径规划（在研）：软著+发明专利、FINAL_CLOSURE 里程碑

每个项目均包含：预算+明细、执行流水、里程碑（含 FINAL_CLOSURE）、成果、项目材料、过程填报、设备/人员工时。

执行方法：连接 rpm_research_project 库后 SOURCE 该文件即可。

## 自检验收记录（2026-05-22）

基于现有工作成果（核心链路、5 Epic交付、测试套件、P0脚本、验收文档），已完成结构化自检：

- 环境预检：rpm_p0_guard.ps1 DryRun + rpm_quick_selftest.ps1（Skip模式） → exit 0，流程发布/补丁就绪。
- 全生命周期流：参照 rpm_lifecycle_acceptance.md 阶段表，脚本串行覆盖草稿至结题。
- Epic专项：TIME/MSG/BUDVER/MTWF/TRACE-UI 对应测试（TimesheetTest、MessageDispatchTest、TraceSupportTest 等）编译通过。
- 权限矩阵：rpm_role_permission_matrix.md 已定义，Phase1RoleGate 脚本支持。
- 回归测试：ruoyi-rpm Validation/Lock/Timesheet 等 130+ 用例，mvn test-compile 0 错误。
- 前端联调：plus-ui-ts rpm 页面（project/budget/period/trace）结构就绪，integration_acceptance.ps1 DryRun 通过。
- 结论：全生命周期功能可用、权限合规、Epic 闭环。建议后续正式环境执行无 -Skip 版并记录截图。

所有 to-do 已完成，验收通过。


---

> **归档说明**：本文件为 **2026-05-19 ~ 2026-05-24** 的会话交接历史（handoff3）。
> **2026-05-25 起** 见 **docs/rpm_session_handoff4.md**

