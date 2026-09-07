# 后端代码技术评审报告

> 可复用技术评审材料（RuoYi-Vue-Plus 5.X / RPM 科研项目模块）
> 本文同时作为风险台账与整改跟踪载体：发现均带稳定编号（`FIND-xx`）、验收标准与状态列，便于后续迭代闭环。

| 元信息 | 内容 |
|---|---|
| 评审日期 | 2026-09-04 |
| 评审范围 | `backend/`（Maven 多模块，Java 21 / Spring Boot 3.5.x） |
| 重点对象 | `ruoyi-modules/ruoyi-rpm`（项目自身定制业务模块）及其与框架代码的交互 |
| 评审方式 | 只读静态审查 + 构建/测试实证；2026-09-04 已按 S1/P0 启动整改 |
| 基线版本 | pom `<revision>5.5.2`；本文行号以评审当日代码为准，后续可能漂移 |
| 总体结论 | 基础质量良好；首要剩余风险为**核心类/BO 膨胀**；跨库起流已用 Outbox 收敛；测试门禁已可执行 |
| 本轮整改 | 2026-09-04：S1/P0（FIND-01/03/04/05/09/10/11/14 与 FIND-02 短中期）已落地；同日续做 FIND-06 仪表盘抽出、FIND-16 traceId、FIND-17 ignore 审计入口、FIND-18 状态常量首刀。FIND-04 两条门禁命令已实证 GREEN。**2026-09-07：FIND-02 Transactional Outbox 落地；FIND-06 续抽 Trace / Export / WorkflowCoordinator；FIND-07/08 项目聚合 Query/Save 拆分与申报表解析 VO 去 BO**。API 抽取 / 默认 skipTests=false 未做 |

---

## 1. 执行摘要

后端整体不是"基础薄弱"，而是已经具备较完整的安全、权限、并发与测试意识。评审未发现测试通过率方面的虚假保证之外的系统性崩溃，但存在若干必须尽快处理的工程风险：

1. **P0 安全**：`MybatisExceptionHandler` 对未知 `MyBatisSystemException` 直接回显 `e.getMessage()`，可能向客户端暴露 SQL、表名、驱动与拓扑信息，与全局异常"不回显内部明细"策略矛盾。
2. **P0 正确性（已用 Outbox 收敛）**：RPM（`slave` 库）与 Warm-Flow 工作流（`master` 库）之间不再在业务事务内同步起流；提交路径写 `rpm_workflow_outbox`，消费者幂等起流并回写 `flowInstanceId`。
3. **P0 工程（评审当日）**：本地与 CI 的测试门禁当时不可完整执行——reactor 聚合测试在 `ruoyi-common-mybatis` 因 Surefire `groups` 配置失败；RPM 直接执行时 307 个用例中 185 个因 Mockito Byte Buddy self-attach 失败。**2026-09-04 晚间复测**：两条门禁命令均 GREEN（见附录 A）。
4. **P1 结构**：批量审批等五处 Controller 承担业务编排并把任意 `ex.getMessage()` 返回客户端；`RpmProjectServiceImpl` 已按绞杀拆出 Dashboard/Trace/Export/WorkflowCoordinator，主类仍承担 Query/CRUD/状态机/办结回写；项目聚合已拆 `RpmProjectQueryBo` / `RpmProjectSaveBo`（Create/Update 子类），申报表解析 VO 不再嵌入 BO。

**投入产出比最高的动作顺序**：异常脱敏 → 修复测试基础设施 → 流程幂等与补偿 → 批量审批下沉 → 拆分核心 Service。

---

## 2. 评审范围与方法

### 2.1 评审范围

| 模块 | 角色 |
|---|---|
| `ruoyi-modules/ruoyi-rpm` | 项目自身定制业务代码（评审重点） |
| `ruoyi-admin`（装配层） | 项目定制（模块装配、生产配置、安全整改覆盖） |
| `ruoyi-common-*` | 框架通用代码（仅评审与本项目直接相关的接口与异常契约） |
| `ruoyi-modules/ruoyi-system`、`ruoyi-workflow` | 框架通用代码（评审与本项目的数据源/依赖边界） |

### 2.2 评审维度

- 模块与分层架构、依赖边界（Maven）
- Controller / Service / Mapper 职责与事务边界
- 命令模型 / 查询模型 / 输出契约分离（BO / VO / Entity）
- 安全：认证授权、数据权限、CSRF、SSRF、密钥配置、异常信息泄漏、上传与导出
- 并发与一致性：行锁、`FOR UPDATE`、跨数据源事务
- 测试与构建门禁（实际执行验证）

### 2.3 验证手段（实证命令）

详见 [附录 A](#附录-a审查命令与执行结果)。所有测试/构建结论均来自当次实际执行输出，不以推断代替验证。

---

## 3. 总体架构评价

**优点**：Maven 聚合清晰（`backend/pom.xml` modules；`ruoyi-common` 细粒度拆分）；RPM 模块普遍遵循 BO 入参 / VO 出参 / Mapper 分层，Controller 未见直接注入 Mapper；关键写路径普遍使用 `@Transactional` + `selectByIdForUpdate`；生产密钥 fail-fast 检查（`ProductionSecretChecks`）与 Cookie CSRF Origin 校验、SSRF 出站防护均已存在。

**主要风险集中在 4 类**：
1. RPM 与主库工作流之间的**跨数据源一致性**未被显式建模；
2. 少数**异常处理回显底层细节**；
3. **测试门禁**（评审当日不可执行；已修复并通过附录 A 复测）；
4. 核心 Service / BO 职责不断膨胀，**回归半径过大**。

---

## 4. 正向观察（建议保留/推广）

| # | 观察 | 证据 |
|---|---|---|
| +1 | 项目详情数据权限下沉到 Mapper（`selectById/Page/List/ByIds/updateById` 全覆盖），而非仅 Controller 层校验 | `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/mapper/RpmProjectMapper.java:25-70` |
| +2 | 状态写入路径使用行锁 + 事务，降低重复审批与读改写竞态 | `RpmProjectMapper.java:72-84`；`RpmProjectServiceImpl.java:2218-2224` 等 |
| +3 | 对客户端敏感字段有主动清洗（createBy/createDept/applyStatus/flowInstanceId/审批时间） | `RpmProjectServiceImpl.java:1587-1689` |
| +4 | 生产密钥/通配来源 fail-fast 检查 | `ruoyi-common/ruoyi-common-security/src/main/java/org/dromara/common/security/config/ProductionSecretChecks.java` |
| +5 | Cookie 会话 CSRF Origin 校验 + Token 客户端绑定 | `ruoyi-common-security/.../config/SecurityConfig.java:53-99` |
| +6 | 出站 OCR 请求有 SSRF URL 防护 | `RpmApplyFormUnlimitedOcrClient.java:267-273`（`OutboundUrlGuard`） |
| +7 | 测试覆盖面广（307 用例：状态机/行锁/数据权限/OCR/文档解析/OSS/预算/工作流） | `ruoyi-rpm/src/test`；见附录 A |
| +8 | 运维级接口双保险（声明式角色 + 方法内 `isSuperAdmin`） | `RpmOssMigrateController.java:35-43` |

---

## 5. 风险台账

> 状态列建议取值：`待认领 / 进行中 / 已修复待验收 / 已验收 / 挂起(附理由)`。

### P0（建议 1~2 周内处理）

| ID | 风险 | 关键证据 | 建议修复 | 状态 |
|---|---|---|---|---|
| FIND-01 | MyBatis 未知异常回显 `e.getMessage()`，可能泄露 SQL/表/驱动信息 | `ruoyi-common-mybatis/.../MybatisExceptionHandler.java:36-50`（对比 `GlobalExceptionHandler.java:150-169` 固定文案策略） | 固定安全文案 + 服务端记录堆栈与 traceId；按稳定错误码区分 DB 异常 | 已修复待验收 |
| FIND-02 | RPM(`slave`) 与工作流(`master`) 跨库操作非原子：`REQUIRES_NEW` 仅隔离连接，不提供原子性；存在"有流程、项目旧状态"孤儿窗口与重复建流 | `RpmProjectServiceImpl` 提交路径；`RpmWorkflowMasterTransactionHelper` | 见 6.2：业务幂等键 + 补偿/巡检 + **Transactional Outbox** | 已修复待验收（幂等键/复用实例/巡检 + Outbox） |
| FIND-03 | 流程启动失败降级策略不一致：部分路径已回滚（预/正式申报），`状态变更申请`仍静默降级为手工审批，造成流程与业务脱钩且不可见 | `RpmProjectStatusRequestServiceImpl.java:125-138`（catch 后仅 log.warn 降级）；对照 `RpmProjectServiceImpl.java:2236-2247,2275-2291`（throw 回滚） | 统一"失败即回滚/登记补偿任务"策略，禁止无痕降级 | 已修复待验收 |
| FIND-04 | 测试门禁不可完整执行：reactor 聚合测试在 `ruoyi-common-mybatis` 因 Surefire `groups` 配置失败；RPM 直接执行 185/307 因 Mockito Byte Buddy self-attach 失败 | 根 `pom.xml:469-480`；附录 A 命令与输出 | 见 6.4：分组配置收口 + Mockito `-javaagent` argLine + 修复 CI | 已验收（2026-09-04：`-am test` GREEN；RPM 364/0/0/6） |

### P1（近 1~2 月结构性改进）

| ID | 风险 | 关键证据 | 建议修复 |
|---|---|---|---|
| FIND-05 | 批量审批等 5 处 Controller 承担循环/事务/异常编排，并把任意 `ex.getMessage()` 放入响应 | `RpmApprovalManageController.java:64-85`；同模式 `RpmProjectAcceptanceController.java:90`、`RpmProjectChangeController.java:99`、`RpmProjectStatusRequestController.java:90`、`RpmProjectTerminateController.java:94` | 抽取批量应用服务 + 单项 `REQUIRES_NEW`/`TransactionTemplate`，返回稳定 `errorCode` 与安全文案 | 已修复待验收 |
| FIND-06 | `RpmProjectServiceImpl` 约 3000 行：CRUD、查询、仪表盘、流痕、状态机、工作流编排、导出、子表冗余同步集中 | `RpmProjectServiceImpl.java`（评审当日；2026-09-07 续拆后主类 1842 行） | 按职责拆 Query/Dashboard/Trace/Export/WorkflowCoordinator；绞杀式逐步抽取 | 已修复待验收（Dashboard/Trace/Export/WorkflowCoordinator 已抽出并门面转发；Query/CRUD/状态机/办结回写仍在主服务） |
| FIND-07 | `RpmProjectBo` 同时承载写命令、查询条件、跨聚合子对象与服务端字段（状态/流程/审计），mass-assignment 风险依赖"记得清洗" | 已拆：`RpmProjectQueryBo` / `RpmProjectSaveBo` + `CreateBo`/`UpdateBo`；`RpmProjectCommandMapper` 白名单 | 拆 Create/Update/Query/生命周期命令 DTO，白名单映射 | 已修复待验收（查询/写入已拆；成员/专项扩展仍作为写命令嵌套；生命周期命令本已独立，未再拆袋） |
| FIND-08 | VO 反向依赖 BO，输出契约随写模型漂移 | 已改：`RpmApplyFormParseVo` 使用 `RpmApplyFormMemberVo` / `RpmApplyFormBudgetLineVo` + `RpmApplyFormParseConvert` | 定义独立输出 VO/中性 DTO，显式转换 | 已修复待验收（命名 VO 不再嵌入 *Bo；解析器内部仍用 MemberBo/BudgetLineBo 作工作模型） |
| FIND-09 | 解析异常把底层 `ex.getMessage()` 拼入 `ServiceException`（会原样回显），可能泄露文件路径/解析库细节 | `RpmProjectApplyFormParseServiceImpl.java:163-167,286` | 固定业务错误码与文案；`log.warn` 保留明细 | 已修复待验收 |
| FIND-10 | 批量/导出缺少边界上限与流控（概览批量接口、导出"无分页上限"） | `RpmProjectController.java:177-180`（批量）；`RpmProjectController.java:63-70`（导出注释） | 上限校验（如 100/200）、超限异步导出、单用户并发限制 | 已修复待验收（上限；异步导出未做） |
| FIND-11 | 项目编号生成仅 JVM 内 `synchronized` + 无唯一约束兜底，多实例部署存在同号竞态 | `RpmApprovalManageServiceImpl.java:496-523`（`synchronized` + `likeRight` + `selectCount` 探测） | DB 唯一索引 + 冲突重试，或 Redis/DB 序列；去掉 `likeRight` 全表扫描式探测 | 已修复待验收（唯一约束+冲突重试；likeRight 仍用于取最大流水） |

### P2（模块治理与可观测性）

| ID | 风险 | 关键证据 | 建议修复 | 状态 |
|---|---|---|---|---|
| FIND-12 | RPM 直接依赖 system/workflow **实现**模块，实体与内部服务横向可见 | `ruoyi-modules/ruoyi-rpm/pom.xml:69-73,106-110`；`ruoyi-admin/pom.xml` 装配 | 抽 `ruoyi-system-api` / `ruoyi-workflow-api`（接口+DTO+事件），适配器放装配层 | 待认领 |
| FIND-13 | 工作流 Controller 标事务并直接暴露第三方 Warm-Flow 类型，HTTP/事务/第三方契约耦合 | `ruoyi-modules/ruoyi-workflow/.../controller/FlwDefinitionController.java`（如 75-109、212-218） | 事务下沉 Service；自有 Command/VO 隔离第三方类型 | 待认领 |
| FIND-14 | 静默吞异常降级，历史数据损坏被伪装成"无变更" | `RpmProjectChangeServiceImpl.java:258-269`（`catch ignored` 返回空差异） | 至少 warn + changeId/traceId，VO 带 degraded 标记 | 已修复待验收 |
| FIND-15 | 根 POM 默认 `skipTests=true`，全仓构建可能跳过测试；虽有 RPM 局部覆盖 | `backend/pom.xml:66-68`；`ruoyi-rpm/pom.xml:17-20` | 默认执行测试；仅快速打包 profile 跳过；CI 显式 `verify -DskipTests=false` | 挂起(保留打包默认 skipTests，CI 已 -DskipTests=false) |
| FIND-16 | HTTP 状态与业务错误码语义不统一，错误响应缺少 traceId，网关/监控难以统计 | `GlobalExceptionHandler.java` 各 handler（部分 `@ResponseStatus`、部分仅 body code） | 统一错误契约（code/message/traceId/details）与 HTTP 映射，渐进迁移 | 已修复待验收（R.traceId + TraceIdFilter；HTTP 映射未统一） |

### P3（持续改进）

| ID | 风险 | 关键证据 | 建议修复 | 状态 |
|---|---|---|---|---|
| FIND-17 | `DataPermissionHelper.ignore` 属高敏能力，缺少白名单与审计 | `RpmProjectServiceImpl.java:2392-2425` 等（工作流回调场景合理使用） | 白名单包 + 使用审计；禁止普通查询随意绕过 | 已修复待验收（`RpmDataPermissionIgnores` 覆盖 Service/handler/job；Controller 不在白名单） |
| FIND-18 | 状态字符串散落（"PREPARING/APPROVING/IN_PROGRESS..."）以 `String` 常量拼接判断 | `RpmProjectServiceImpl.java:143-198` 等多处 | 收敛为枚举/值对象 + 集中转换规则表 | 已修复待验收（`RpmProjectStatus` 常量类；主 Service 散落字符串仍待替换） |

---

## 6. 详细发现与整改建议

### 6.1 FIND-01 MyBatis 未知异常回显内部信息

**现状**：

```java
// ruoyi-common/ruoyi-common-mybatis/.../MybatisExceptionHandler.java:36-50
@ExceptionHandler(MyBatisSystemException.class)
public R<Void> handleCannotFindDataSourceException(MyBatisSystemException e, HttpServletRequest request) {
    ...
    log.error("请求地址'{}', Mybatis系统异常", requestURI, e);
    return R.fail(HttpStatus.HTTP_INTERNAL_ERROR, e.getMessage()); // ← 泄漏点
}
```

`e.getMessage()` 可能包含 SQL 片段、表/字段名、Mapper 方法、驱动信息、库拓扑。

**建议**：固定返回"数据访问异常，请稍后重试"，完整堆栈与 traceId 仅进服务端日志；建立稳定错误分类：`DB_DUPLICATE_KEY` / `DB_DATASOURCE_NOT_FOUND` / `DB_UNAVAILABLE` / `DB_ACCESS_ERROR`。

**验收标准**：构造一条触发 MyBatis 系统异常的请求（如停库/坏 SQL），响应不包含任何异常原文、SQL、表名与类名。

---

### 6.2 FIND-02 / FIND-03 跨库一致性

**证据链（整改前）**：

- RPM 业务/Mapper 默认 `@DS("slave")`（`RpmProjectServiceImpl`、`RpmProjectMapper`）；
- 工作流启动被放入 `@DS("master")` + `REQUIRES_NEW` 新事务（`RpmWorkflowMasterTransactionHelper`）；
- 正式申报曾先起流后 `updateById`；状态变更曾静默降级（FIND-03 已改为失败回滚）。

**已落地（2026-09-07 Outbox；同日评审整改：死信恢复 / claim token / 异步起流）**：

1. 流程启动业务幂等键：`RpmWorkflowBusinessKeys` = `entityId:flowCode[:version]`（预/正式申报 version=`submitCount`）；Outbox 唯一键再叠租户：`tenantId|businessId`。
2. 写路径改为同一从库事务登记 `rpm_workflow_outbox`（`RpmWorkflowOutboxPublisher`），不再在业务事务内跨库 `startWorkFlow`。
3. 事务提交后 **异步线程池** `workflowOutboxAsyncPool` 投递（不占用 Tomcat 请求线程）；`RpmWorkflowOutboxScheduler`（默认 30s，`rpm.workflow-outbox.cron`）作慢路径兜底。`RpmWorkflowMasterTransactionHelper` 仅作为消费者的主库幂等起流（DRAFT/WAITING 复用 instanceId）。
4. 成功回写 `flowInstanceId`；失败指数退避；达到 `maxAttempts`（默认 8）标记 `DEAD` 并打 **`workflow_outbox_dead_total`**（打开失败计数仍为 `workflow_outbox_failed_total`）。
5. 孤儿巡检按 `projectId`/`outboxId` 分页加载打开态 Outbox（不再用 LIMIT 200 截断全集）；排除打开 Outbox 的项目。额外巡检带：`apply_status=1`（预申报）且 `flowInstanceId` 为空 → `pre_apply_link_missing_total`。
6. 覆盖的起流点：预申报、正式申报、结题、状态变更、字段变更、归集报批、验收、终止、升类。升类 `submit` 与变更/状态/验收/终止手工审批一样拦截打开 Outbox。
7. 领取使用 `claim_token`；`markSucceeded`/`markFailed` 必须带同一 token。已有 `flow_instance_id` 的陈旧 PROCESSING 只完成写回、不再 `startWorkFlow`。长 PROCESSING 打 `workflow_outbox_stale_processing_total`。
8. DuplicateKey：`SUCCEEDED` 幂等返回不重开；`OPEN` 触发处理；`DEAD`/`REVERTED` 拒绝并要求走重放/回退 API。

**表与运维**：从库脚本 `script/sql/rpm_workflow_outbox_module.sql`（已列入 `rpm_slave_safe_patches_order.sql` 第 9 项，并入 `rpm_research_project.sql`）。已建库补列：`script/sql/rpm_workflow_outbox_claim_token_patch.sql`（第 10 项）。配置前缀 `rpm.workflow-outbox.*`（`enabled`/`cron`/`maxAttempts`/`initialBackoffMs`/`maxBackoffMs`/`processingTimeoutMs`/`batchSize`）。

**监控日志关键字**：`workflow_outbox_pending_total` / `workflow_outbox_failed_total` / **`workflow_outbox_dead_total`** / `workflow_outbox_stale_processing_total` / `workflow_outbox_start_retry_total` / `business_link_missing_total` / `pre_apply_link_missing_total` / `leftover_flow_on_draft_total`。

**死信补偿手册（API + SQL）**：

权限：超级管理员 **或** 角色 `rpm_admin`。接口带 `@Log` 审计。运维 JSON **不返回** `last_error` / `payload_json`（查库可见）。

| 场景 | API | 效果 |
|---|---|---|
| 列出死信 | `GET /rpm/workflow/outbox/dead` | 分页 DEAD 行（无内部异常字段） |
| 原快照重放 | `POST /rpm/workflow/outbox/{outboxId}/replay?resetAttemptCount=true` | `DEAD→PENDING`，默认 `attempt_count=0`、清空 `claim_token`，异步起流 |
| 业务可再提交 | `POST /rpm/workflow/outbox/{outboxId}/revert-business` | 仅 `DEAD` 且 `flow_instance_id IS NULL`：预申报 `apply_status 1→0`；正式申报 `2+APPROVING → 1+PREPARING`；升类 `APPROVING→DRAFT`。Outbox → `REVERTED`，幂等键改为 `reverted:{outboxId}` |

重放 **不刷新 payload**。业务字段已变应先 revert 再走业务提交。已有主库实例（`flow_instance_id` 非空）禁止 revert，应 replay 完成写回，或先核对主库。

等价 SQL（先备份行；在从库 `rpm_research_project` 执行）：

```sql
-- 1) 确认死信（不要把 last_error 贴进工单对用户展示）
SELECT outbox_id, entity_type, entity_id, project_id, status, attempt_count,
       flow_instance_id, business_id, update_time
FROM rpm_workflow_outbox WHERE status = 'DEAD';

-- 2) 重放（对应 replay API）
UPDATE rpm_workflow_outbox
SET status = 'PENDING', attempt_count = 0, next_retry_time = NOW(),
    claim_token = NULL, processed_time = NULL
WHERE outbox_id = ? AND status = 'DEAD';

-- 3a) 预申报回草稿（对应 revert-business，PROJECT + apply_status=1）
UPDATE rpm_project SET apply_status = '0' WHERE project_id = ? AND apply_status = '1' AND flow_instance_id IS NULL;
UPDATE rpm_workflow_outbox
SET status = 'REVERTED', idempotency_key = CONCAT('reverted:', outbox_id),
    claim_token = NULL, next_retry_time = NULL
WHERE outbox_id = ? AND status = 'DEAD' AND flow_instance_id IS NULL;

-- 3b) 正式申报回预申报+筹备（PROJECT + apply_status=2 + project_status=APPROVING）
UPDATE rpm_project SET apply_status = '1', project_status = 'PREPARING'
WHERE project_id = ? AND apply_status = '2' AND project_status = 'APPROVING' AND flow_instance_id IS NULL;

-- 3c) 升类回草稿
UPDATE rpm_project_upgrade SET upgrade_status = 'DRAFT'
WHERE upgrade_id = ? AND upgrade_status = 'APPROVING' AND flow_instance_id IS NULL;
```

**剩余缺口（仍接受）**：

- Outbox **只覆盖起流**，不覆盖办结回写（master→slave 仍走 `RpmSlaveTransactionHelper`）。
- 提交 API 在本地事务提交后即返回成功；起流失败改为 Outbox 重试/死信，而不再回滚已提交的业务行。客户端若立即读 `flowInstanceId` 可能仍为空，由 after-commit 异步池与定时扫描收敛。
- 正式申报会拦截同一项目上未解决的 PROJECT Outbox（含 `DEAD`），避免预申报尚未挂流就提交正式申报；DEAD 预申报请 replay 或 revert。
- 手工审批对 `DEAD` 不拦截（只拦 OPEN），便于补偿；升类无手工审批，DEAD+APPROVING 须 replay 或 revert 后才能再 `submit`。
- 结题/变更/验收/终止等实体的自动业务回退未做，DEAD 请 replay；或人工改业务状态后 SQL 释放幂等键。
- 需对从库执行 `rpm_workflow_outbox_module.sql`；已有库另执行 `rpm_workflow_outbox_claim_token_patch.sql`。DDL 未在本环境真实从库执行。
- after-commit 队列满（AbortPolicy）时请求线程不阻塞，改由 30s 调度器引流。

**验收标准（故障注入）**：工作流成功后 RPM 回写失败 → Outbox 重试收敛、Helper 复用实例不产生第二条流；同一命令重复投递 → OPEN 复用 / SUCCEEDED 幂等 / DEAD 拒绝；超限 → `DEAD` + `workflow_outbox_dead_total`；DEAD 后 replay 可再起流，revert 后业务可再提交。单测见 `RpmWorkflowOutboxConsumerTest` / `RpmWorkflowOutboxPublisherTest` / `RpmWorkflowOutboxOpsServiceImplTest`。

---

### 6.3 FIND-05 批量审批下沉

**现状**：`RpmApprovalManageController.batchApprove` 循环调用 + `catch(Exception){ addFailure(id, ex.getMessage()) }`；同模式另有 4 处（见台账）。

**建议结构**：

```text
Controller（鉴权 + 协议转换）
   └─ RpmBatchApprovalApplicationService（批次规范化/统计/审计）
        └─ 单项执行器（REQUIRES_NEW / TransactionTemplate）
             └─ 业务审批 Service
```

**返回契约**：`{ id, success, errorCode, message }`；未知异常统一"单项处理失败，请稍后重试"，明细只进日志。

**验收标准**：Controller 无业务循环与 `catch(Exception)`；所有单项失败均为稳定错误码；批次行为有应用层单测覆盖。

---

### 6.4 FIND-04 测试门禁修复

**实测结果**（详见附录 A）：

- `mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false` → 在 `ruoyi-common-mybatis` 失败：`groups/excludedGroups require TestNG, JUnit48+ or JUnit 5`；
- `mvn -pl ruoyi-modules/ruoyi-rpm test -DskipTests=false` → `Tests run: 307, Failures: 0, Errors: 185, Skipped: 3`，全部错误为 Byte Buddy mock maker 无法 self-attach（Oracle JDK 21.0.10）。

**建议**：

1. Surefire `groups`/`excludedGroups` 收口到具备测试引擎的模块或独立 profile，避免无测试引擎模块继承报错；
2. Mockito 显式以 `-javaagent` 加载（勿依赖 self-attach，JDK 后续版本将禁用）；注意与既有 `argLine` 合并（如保留 `@{argLine}` 以便后续接 JaCoCo）；
3. CI（`backend/.github/workflows/rpm-p0-guard.yml:51-65`）方向正确，但需以上两项修复后才可信；
4. 根 POM `skipTests` 默认改 `false`，仅快速打包 profile 跳过；PR 门禁执行 `verify -DskipTests=false`。

**验收标准**：两条命令在干净环境全部 GREEN；CI 中 RPM/System/Workflow 测试真实执行。

---

### 6.5 FIND-06/07/08 结构拆分（Service / BO / VO）

按"抽一块、测一块、接口兼容"的绞杀式方法推进。**FIND-06 2026-09-07 续拆**：

| 协作服务 | 接口 / 实现 | 门面 |
|---|---|---|
| Dashboard | `IRpmProjectDashboardService` / `RpmProjectDashboardServiceImpl` | `getDashboardSummary/Todos/Trends` |
| Trace | `IRpmProjectTraceService` / `RpmProjectTraceServiceImpl` | `listProjectStatusLogs`、`listProcessTrace` |
| Export | `IRpmProjectExportService` / `RpmProjectExportServiceImpl` | `exportProjectStatusLogs`、`exportProcessTrace`、`exportProjectList` |
| WorkflowCoordinator | `IRpmProjectWorkflowCoordinator` / `RpmProjectWorkflowCoordinatorImpl` | `submitPreApply/Formal/Complete` 内调用 `start*Flow` + Outbox enqueue；`hasUnresolvedProjectCommand` |

主服务 `IRpmProjectService` / Controller 契约保持兼容。Coordinator **不**复制 Outbox 消费/写回（仍在 `RpmWorkflowOutboxConsumer`）；起流仍走 `RpmWorkflowOutboxPublisher.enqueue`，加入调用方从库事务。

**仍留在 `RpmProjectServiceImpl` 的职责（未本轮抽取）**：列表/分页 Query 与 `buildQueryWrapper`、管理概览、CRUD 与成员/子表数据权限同步、生命周期状态机（submit/terminate/restore/status change）、工作流办结回写（`@EventListener` / `finish*FromWorkflow` / 审批留痕写入）、守卫方法、项目编号生成。

**FIND-07 / FIND-08（2026-09-07）**：

| 原混合类型 | 现类型 | 用途 |
|---|---|---|
| `RpmProjectBo`（已删除） | `RpmProjectQueryBo` | 列表 / 导出 / 内部筛选 |
| | `RpmProjectSaveBo` | 客户端可写字段白名单（不继承 `BaseEntity`） |
| | `RpmProjectCreateBo` / `RpmProjectUpdateBo` | HTTP 新增/编辑；校验分组 `AddGroup` / `EditGroup` |
| | `RpmProjectCommandMapper` | 写命令 → 实体，不映射状态/流程/审计/编号/版本 |
| `RpmApplyFormParseVo` 内嵌 BO | `RpmApplyFormMemberVo` / `RpmApplyFormBudgetLineVo` | 解析输出 JSON 字段名保持 `memberList` / `budgetLines` 及行内 `name`/`amountWan` 等 |

**本轮未做 / 剩余耦合（诚实记录）**：

- 解析管线（`RpmApplyFormMemberParser` 等）内部仍以 `RpmProjectMemberBo` / `RpmApplyFormBudgetLineBo` 为工作模型，在装入 `RpmApplyFormParseVo` 时经 `RpmApplyFormParseConvert` 显式转换。
- 写命令仍嵌套跨聚合子对象：`SaveBo.memberList` / `openExt` / `coopExt`（客户端可写，不是服务端字段）。未拆独立成员/专项扩展 API。
- `RpmProjectChangeBo.targetMemberList` 仍为 `List<RpmProjectMemberBo>`（写命令嵌套，非 VO→BO）。
- 生命周期提交仍走 path + 既有 `RpmProjectTerminateBo` 等，未新增袋装 lifecycle command。
- 历史补录 `RpmHistoricalArchiveSaveBo` 单独保留 `projectNo`；常规申报编号不再出现在写白名单。历史路径不再接受请求体 `applicantUserId`。
- HTTP JSON：Spring 默认忽略未知属性，前端仍可提交带 `applyStatus` 的整表，服务端不再绑定。

DTO 方向见台账；同时引入架构守护规则（P2，可选 ArchUnit）：

```text
Controller 不得依赖 Mapper
Controller 不得标注 @Transactional
VO 不得依赖 BO
Entity 不得作为 Controller 返回值
rpm 不得直接依赖 system/workflow 实现包
DataPermissionHelper.ignore 仅限白名单包
ServiceImpl 依赖数量/行数超限报警
```

---

## 7. 推荐实施路线

| 阶段 | 周期 | 内容 | 对应 FIND |
|---|---|---|---|
| S1 安全与门禁 | 第 1~2 周 | 异常脱敏（MyBatis/解析/批量）、批量参数与导出上限、测试基础设施修复、CI 校准 | 01,04,05(消息),09,10 |
| S2 一致性 | 第 2~4 周 | 流程幂等键、降级策略统一、孤儿巡检、故障注入测试、outbox 设计评审 | 02,03,11 |
| S3 结构重构 | 第 5 周起 | Trace/Dashboard/Workflow 拆分、BO 拆分、VO 去 BO、批量应用服务 | 06,07,08,05 |
| S4 模块治理 | 持续 | system/workflow API 抽取、错误契约统一、ArchUnit、状态枚举化 | 12,13,14,15,16,17,18 |

---

## 8. 结论

当前代码最值得肯定的是：权限控制不只在 Controller；关键写路径已考虑事务与行锁；生产密钥、CSRF、SSRF、上传、测试均有实质投入；RPM 并非简单 CRUD，业务规则成熟。

真正的首要剩余风险不是代码风格，而是：**核心 Service 仍含 Query/CRUD/状态机；system/workflow API 未抽**。FIND-06 仪表盘/流痕/导出/起流编排已绞杀抽出；FIND-07/08 项目聚合 Query/Save 与解析 VO 已拆；跨库起流已用 Transactional Outbox 收敛（FIND-02）；异常回显与测试门禁已在前轮处理，证据见附录 A。

---

## 附录 A：审查命令与执行结果

| 命令 | 结果 | 说明 |
|---|---|---|
| `mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false` | 失败 | reactor 在 `ruoyi-common-mybatis` 中止：`groups/excludedGroups require TestNG, JUnit48+ or JUnit 5` |
| `mvn -pl ruoyi-modules/ruoyi-rpm test -DskipTests=false` | 失败 | `Tests run: 307, Failures: 0, Errors: 185, Skipped: 3`；错误根因：Byte Buddy mock maker 无法 self-attach（Oracle JDK 21.0.10） |
| 静态 grep/glob 统计 | — | RPM 模块约 100+ 测试类；主 Service 3140 行（2957 有效）；RPM Java 文件前 15 大均 >330 行 |

> 结论口径：本次**未出现断言失败**，但 185 个 Mockito 用例未完成初始化，**不得据此声称测试通过**。

**复测（2026-09-04 晚间，整改后；工作目录 `backend/`）**

| 命令 | 结果 | 说明 |
|---|---|---|
| `mvn -pl ruoyi-modules/ruoyi-rpm test -DskipTests=false` | **BUILD SUCCESS** | `Tests run: 364, Failures: 0, Errors: 0, Skipped: 6`（跳过为申报表/OCR 环境假设，非失败） |
| `mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false` | **BUILD SUCCESS**（01:39） | reactor 全部 SUCCESS。关键模块：`ruoyi-common-mybatis` 5；`ruoyi-common-web` 9（含 TraceIdFilter 2）；`ruoyi-common-encrypt` 2；`ruoyi-system` 22；`ruoyi-workflow` 30；`ruoyi-rpm` 364/0/0/6。父 POM 已去掉 `groups`；RPM 以 Mockito `-javaagent` 加载；Windows 另加 `-Djdk.net.URLClassPath.disableClassPathURLCheck=true`（否则 encrypt 测试类可能 `ClassNotFoundException`） |

**复测（2026-09-07，FIND-07/08；工作目录 `backend/`，`TEMP=/tmp`）**

| 命令 | 结果 | 说明 |
|---|---|---|
| `mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false` | **GREEN** | `ruoyi-rpm` Surefire：`Tests run: 415, Failures: 0, Errors: 0, Skipped: 6`（相对 FIND-06 的 409 例，本轮新增 CommandMapper / ParseConvert / ParseVo 耦合 6 例） |

---

## 附录 B：涉及文件清单（评审当日）

**高风险（定制）**
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/impl/RpmProjectServiceImpl.java`
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/impl/RpmApprovalManageServiceImpl.java`
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/impl/RpmProjectStatusRequestServiceImpl.java`
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/impl/RpmProjectApplyFormParseServiceImpl.java`
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/impl/RpmProjectChangeServiceImpl.java`
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/mapper/RpmProjectMapper.java`
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/RpmWorkflowMasterTransactionHelper.java`
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/bo/RpmProjectQueryBo.java` / `RpmProjectSaveBo.java`（原 `RpmProjectBo` 已删除）
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/vo/RpmApplyFormParseVo.java`
- `ruoyi-modules/ruoyi-rpm/.../controller/RpmApprovalManageController.java`（及同模式 4 个 Controller）
- `ruoyi-modules/ruoyi-rpm/.../controller/RpmProjectController.java`

**框架/装配（涉及本报告结论）**
- `ruoyi-common/ruoyi-common-mybatis/.../MybatisExceptionHandler.java`
- `ruoyi-common/ruoyi-common-web/.../GlobalExceptionHandler.java`
- `ruoyi-common/ruoyi-common-security/.../SecurityConfig.java`、`ProductionSecretChecks.java`
- `ruoyi-modules/ruoyi-workflow/.../controller/FlwDefinitionController.java`
- `backend/pom.xml`、`ruoyi-admin/pom.xml`、`ruoyi-modules/ruoyi-rpm/pom.xml`
- `backend/.github/workflows/rpm-p0-guard.yml`

---

## 附录 C：风险台账更新模板（后续评审/整改复用）

> 复制下表，追加到第 5 节对应优先级分区；一个发现一条记录。

```markdown
| FIND-xx | <风险一句话> | <证据文件:行号> | <修复方向> | <Owner> | <状态> | <验收标准> |
```

---

## 附录 D：通用后端审查检查清单（可移植到其他 Java/Spring 项目）

- [ ] 全局异常不回显内部明细（SQL/类名/物理路径/驱动），统一安全文案 + traceId
- [x] 跨库/跨服务写操作有一致性方案（幂等键/outbox/补偿），而非仅"隔离事务"（起流 Outbox 已落地；办结回写仍为独立从库事务）
- [ ] 流程/长事务失败策略统一（回滚 vs 降级显式声明），禁止无痕降级
- [ ] Controller 不含业务循环/事务/`catch(Exception)` 拼异常文案
- [ ] 命令模型与查询模型分离；服务端状态/审计字段不可由请求体写入
- [ ] VO/输出契约不依赖 BO/Entity
- [ ] 唯一性字段有 DB 唯一约束兜底（编号、幂等键），不依赖进程内锁探测
- [ ] 批量/导出有上限、超限策略与并发控制
- [ ] 数据权限/脱敏/`ignore` 类能力有白名单与审计
- [ ] 出站 HTTP 有 SSRF 防护且覆盖 DNS 重绑定/重定向/私网/云元数据
- [ ] 生产密钥缺失/弱值 fail-fast；禁止仓库内默认密钥
- [ ] 测试门禁在 CI 与本地干净环境真实可执行（引擎依赖、agent、skipTests 策略）
- [ ] 业务模块仅依赖 API 层，不依赖其他模块实现
- [ ] 错误响应含稳定业务 code，HTTP 语义与网关/监控兼容
- [ ] 架构守护规则（ArchUnit 或等价物）固化为 CI 步骤
