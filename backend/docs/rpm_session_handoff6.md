# RPM 会话交接摘要（handoff6 · 2026-09-07）

> 环境与更早日更见 [handoff5](./rpm_session_handoff5.md)。本窗口相对 GitHub `master` 基线 **`9ca339c`**（架构评审 S1/P0）。
> **未执行** live DB SQL（`127.0.0.1` / `172.16.17.102`）。**未做 OCR**（仍 BLOCKED）。**未提交** `backend/docs/_ui_verify/`。
> 本地 MySQL 已有 `uk_rpm_project_no`，本窗口不重复执行该补丁。

---

## 按 FIND 落地

| ID | 状态 | 做了什么 | 刻意缺口 / 续接注意 |
|----|------|----------|---------------------|
| FIND-18 | 已落地 | `RpmProjectServiceImpl` 生命周期状态字面量改为 `RpmProjectStatus.*`；孤儿巡检改用 `RpmProjectStatus.APPROVING`；源码扫描单测防回退 | 其它类（Lifecycle/UpgradeRules/ApprovalManage 等）仍有字面量，非本窗口范围 |
| FIND-02 | 最小 Outbox 已落地 | 表脚本 `script/sql/update/update_rpm_workflow_outbox.sql`（**未执行**）；同从库事务 `RpmWorkflowOutboxWriter.enqueue`；`RpmWorkflowOutboxDispatcher` afterCommit 或无事务立即派发；失败指数退避，满 8 次 DEAD；`RpmWorkflowOutboxRetryScheduler` cron 默认 `0 */2 * * * ?`；Coordinator 走 Outbox | **非生产完备**：单进程 `@Scheduled`、无跨实例锁、无指标、无人工补偿台。有事务时 afterCommit 失败 HTTP 可能已 200，靠重试收敛。须在从库执行 DDL 后才可联调起流 |
| FIND-06 | 增量已落地 | 抽出 `IRpmProjectTraceService` / `IRpmProjectExportService` / `RpmProjectWorkflowCoordinator`；`RpmProjectServiceImpl` 门面转发 | 主 Service 仍承担 CRUD/状态机/子表同步；不要再引入第二套 QueryService |
| FIND-07 | 查询切片已落地 | `RpmProjectQueryBo` + `RpmProjectQuerySupport`；`/rpm/project/list` 与 `/export` 改接 QueryBo（查询参数名不变）；写命令仍用 `RpmProjectBo` | Create/Update DTO、生命周期命令对象未拆 |
| FIND-08 | 解析输出已落地 | `RpmApplyFormParseVo.memberList` → `List<RpmProjectMemberVo>`；`budgetLines` → `List<RpmApplyFormBudgetLineVo>`；解析器内部仍用 BO，赋 VO 时转换 | 其它 VO 若仍反向依赖 BO，下一窗口再切 |
| FIND-12 | 增量 | `WorkflowService.terminateInstanceInternal` 默认方法；`RpmApprovalManageServiceImpl` 改 `ObjectProvider<WorkflowService>`，不再直接注入 `IFlwInstanceService` | RPM **仍依赖** `ruoyi-workflow` / `ruoyi-system` 实现模块；未抽 `ruoyi-workflow-api` |
| FIND-13 | 增量 | `IFlwDefinitionService` 增加 `checkAndSave` / `updateDefinition` / `unPublish` / `copyDef` / `changeActive`，事务在 Service；Controller 去掉 `@Transactional` | HTTP 仍暴露 Warm-Flow `FlowDefinition` / `Definition` |
| FIND-16 | 已落地 | `ErrorHttpMapping` 收口 body.code；JSON API **保持 HTTP 200**（前端 axios 只读 `body.code`）；校验失败历史码仍为 **500**，不改为 400；仅 SSE 401 / IO 中断 500 使用 `@ResponseStatus` | 不要给 `ServiceException` 加 `@ResponseStatus` |
| FIND-15 | **已决策，不翻转默认** | 根 POM 保持 `skipTests=true`，避免拖慢日常 `package`。CI / 门禁：`-DskipTests=false` 或 `-Pci-tests`。`ruoyi-rpm` 模块本身默认仍跑测 | 勿把根 POM 默认改成 `skipTests=false` |

## 验证

工作目录：`backend/`。本窗口实测（2026-09-07）：

```bash
mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false
```

**BUILD SUCCESS**。`ruoyi-rpm`：`Tests run: 376, Failures: 0, Errors: 0, Skipped: 6`。`ruoyi-common-web`：17（含 `GlobalExceptionHandlerTest` 8）。

仅 `-pl ruoyi-modules/ruoyi-rpm`（无 `-am`）在未 install 父 BOM 时会解析失败；门禁请带 `-am`，或先 `install` 再单模块测。

Linux/CI 下申报表样表路径不再依赖 Windows `TEMP`（`RpmApplyFormTestPaths`）。

## Outbox 启用（下一窗口，仍不要在本 agent 对 live 库执行）

1. 在从库 `rpm_research_project` 执行 `script/sql/update/update_rpm_workflow_outbox.sql`。
2. 确认起流路径写 Outbox 且 `flow_instance_id` 由 dispatcher `linkBack` 回写。
3. 若需生产化：跨实例抢占、指标、DEAD 人工补偿台。

## 不要做

- live SQL on `127.0.0.1` / `172.16.17.102`
- OCR
- 提交 `backend/docs/_ui_verify/`
- 把根 POM `skipTests` 默认改成 `false`
