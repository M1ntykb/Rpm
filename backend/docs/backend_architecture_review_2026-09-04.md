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
| 总体结论 | 基础质量良好；跨库原子性已有最小 Outbox（须执行 DDL 后联调）；核心类/BO 已绞杀拆分但仍膨胀；测试门禁可执行 |
| 本轮整改 | 2026-09-04：S1/P0 落地。2026-09-07：FIND-18 主 Service 状态常量、FIND-02 Outbox 最小实现、FIND-06 Trace/Export/Coordinator、FIND-07/08 查询与解析 VO 切片、FIND-12/13 API/事务增量、FIND-16 HTTP/body.code 对照表。FIND-15 **保持**默认 skipTests=true，新增 `-Pci-tests`。 |

---

## 1. 执行摘要

后端整体不是"基础薄弱"，而是已经具备较完整的安全、权限、并发与测试意识。评审未发现测试通过率方面的虚假保证之外的系统性崩溃，但存在若干必须尽快处理的工程风险：

1. **P0 安全**：`MybatisExceptionHandler` 对未知 `MyBatisSystemException` 直接回显 `e.getMessage()`，可能向客户端暴露 SQL、表名、驱动与拓扑信息，与全局异常"不回显内部明细"策略矛盾。
2. **P0 正确性**：RPM（`slave` 库）与 Warm-Flow 工作流（`master` 库）之间依赖 `REQUIRES_NEW` 隔离事务，**不是跨库原子性**；正式申报等路径存在"流程已建、业务未更新"的孤儿窗口与重复建流风险。
3. **P0 工程（评审当日）**：本地与 CI 的测试门禁当时不可完整执行——reactor 聚合测试在 `ruoyi-common-mybatis` 因 Surefire `groups` 配置失败；RPM 直接执行时 307 个用例中 185 个因 Mockito Byte Buddy self-attach 失败。**2026-09-04 晚间复测**：两条门禁命令均 GREEN（见附录 A）。
4. **P1 结构**：批量审批等五处 Controller 承担业务编排并把任意 `ex.getMessage()` 返回客户端；`RpmProjectServiceImpl` 约 3000 行；`RpmProjectBo` 同时承载写命令、查询条件与跨聚合子对象。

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
| FIND-02 | RPM(`slave`) 与工作流(`master`) 跨库操作非原子：`REQUIRES_NEW` 仅隔离连接，不提供原子性；存在"有流程、项目旧状态"孤儿窗口与重复建流 | `RpmProjectServiceImpl.java:2250-2292`（先起流后更新）；`RpmWorkflowMasterTransactionHelper.java:27-30` | 见 6.2：业务幂等键 + 补偿/巡检，中期上 outbox | 已修复待验收（幂等键/复用/巡检 + 最小 Outbox；非生产完备，DDL 未在 live 执行） |
| FIND-03 | 流程启动失败降级策略不一致：部分路径已回滚（预/正式申报），`状态变更申请`仍静默降级为手工审批，造成流程与业务脱钩且不可见 | `RpmProjectStatusRequestServiceImpl.java:125-138`（catch 后仅 log.warn 降级）；对照 `RpmProjectServiceImpl.java:2236-2247,2275-2291`（throw 回滚） | 统一"失败即回滚/登记补偿任务"策略，禁止无痕降级 | 已修复待验收 |
| FIND-04 | 测试门禁不可完整执行：reactor 聚合测试在 `ruoyi-common-mybatis` 因 Surefire `groups` 配置失败；RPM 直接执行 185/307 因 Mockito Byte Buddy self-attach 失败 | 根 `pom.xml:469-480`；附录 A 命令与输出 | 见 6.4：分组配置收口 + Mockito `-javaagent` argLine + 修复 CI | 已验收（2026-09-04：`-am test` GREEN；RPM 364/0/0/6） |

### P1（近 1~2 月结构性改进）

| ID | 风险 | 关键证据 | 建议修复 |
|---|---|---|---|
| FIND-05 | 批量审批等 5 处 Controller 承担循环/事务/异常编排，并把任意 `ex.getMessage()` 放入响应 | `RpmApprovalManageController.java:64-85`；同模式 `RpmProjectAcceptanceController.java:90`、`RpmProjectChangeController.java:99`、`RpmProjectStatusRequestController.java:90`、`RpmProjectTerminateController.java:94` | 抽取批量应用服务 + 单项 `REQUIRES_NEW`/`TransactionTemplate`，返回稳定 `errorCode` 与安全文案 | 已修复待验收 |
| FIND-06 | `RpmProjectServiceImpl` 约 3000 行：CRUD、查询、仪表盘、流痕、状态机、工作流编排、导出、子表冗余同步集中 | `RpmProjectServiceImpl.java`（常量区 134-213；命令 1586-1694；状态机/工作流 2218-2508） | 按职责拆 Query/Dashboard/Trace/Export/WorkflowCoordinator；绞杀式逐步抽取 | 已修复待验收（Dashboard + Trace + Export + WorkflowCoordinator 抽出并门面转发） |
| FIND-07 | `RpmProjectBo` 同时承载写命令、查询条件、跨聚合子对象与服务端字段（状态/流程/审计），mass-assignment 风险依赖"记得清洗" | `RpmProjectBo.java:38-40,84-92,103-130,137-143` | 拆 Create/Update/Query/生命周期命令 DTO，白名单映射 | 增量落地（QueryBo + 列表/导出 API；Create/Update 未拆） |
| FIND-08 | VO 反向依赖 BO，输出契约随写模型漂移 | `RpmApplyFormParseVo.java:66-69`（`List<RpmProjectMemberBo>`/`List<RpmApplyFormBudgetLineBo>`） | 定义独立输出 VO/中性 DTO，显式转换 | 增量落地（ParseVo 成员/预算行改 VO） |
| FIND-09 | 解析异常把底层 `ex.getMessage()` 拼入 `ServiceException`（会原样回显），可能泄露文件路径/解析库细节 | `RpmProjectApplyFormParseServiceImpl.java:163-167,286` | 固定业务错误码与文案；`log.warn` 保留明细 | 已修复待验收 |
| FIND-10 | 批量/导出缺少边界上限与流控（概览批量接口、导出"无分页上限"） | `RpmProjectController.java:177-180`（批量）；`RpmProjectController.java:63-70`（导出注释） | 上限校验（如 100/200）、超限异步导出、单用户并发限制 | 已修复待验收（上限；异步导出未做） |
| FIND-11 | 项目编号生成仅 JVM 内 `synchronized` + 无唯一约束兜底，多实例部署存在同号竞态 | `RpmApprovalManageServiceImpl.java:496-523`（`synchronized` + `likeRight` + `selectCount` 探测） | DB 唯一索引 + 冲突重试，或 Redis/DB 序列；去掉 `likeRight` 全表扫描式探测 | 已修复待验收（唯一约束+冲突重试；likeRight 仍用于取最大流水） |

### P2（模块治理与可观测性）

| ID | 风险 | 关键证据 | 建议修复 | 状态 |
|---|---|---|---|---|
| FIND-12 | RPM 直接依赖 system/workflow **实现**模块，实体与内部服务横向可见 | `ruoyi-modules/ruoyi-rpm/pom.xml:69-73,106-110`；`ruoyi-admin/pom.xml` 装配 | 抽 `ruoyi-system-api` / `ruoyi-workflow-api`（接口+DTO+事件），适配器放装配层 | 增量（审批终止走 `WorkflowService`；仍依赖 workflow 实现模块） |
| FIND-13 | 工作流 Controller 标事务并直接暴露第三方 Warm-Flow 类型，HTTP/事务/第三方契约耦合 | `ruoyi-modules/ruoyi-workflow/.../controller/FlwDefinitionController.java`（如 75-109、212-218） | 事务下沉 Service；自有 Command/VO 隔离第三方类型 | 增量（事务已下沉；HTTP 仍暴露 Warm-Flow 类型） |
| FIND-14 | 静默吞异常降级，历史数据损坏被伪装成"无变更" | `RpmProjectChangeServiceImpl.java:258-269`（`catch ignored` 返回空差异） | 至少 warn + changeId/traceId，VO 带 degraded 标记 | 已修复待验收 |
| FIND-15 | 根 POM 默认 `skipTests=true`，全仓构建可能跳过测试；虽有 RPM 局部覆盖 | `backend/pom.xml:66-68`；`ruoyi-rpm/pom.xml:17-20` | 默认执行测试；仅快速打包 profile 跳过；CI 显式 `verify -DskipTests=false` | 已决策：保持默认 skipTests=true；CI 用 `-DskipTests=false` 或 `-Pci-tests` |
| FIND-16 | HTTP 状态与业务错误码语义不统一，错误响应缺少 traceId，网关/监控难以统计 | `GlobalExceptionHandler.java` 各 handler（部分 `@ResponseStatus`、部分仅 body code） | 统一错误契约（code/message/traceId/details）与 HTTP 映射，渐进迁移 | 已修复待验收（R.traceId + `ErrorHttpMapping`；JSON API 保持 HTTP 200，校验失败 body.code 仍 500） |

### P3（持续改进）

| ID | 风险 | 关键证据 | 建议修复 | 状态 |
|---|---|---|---|---|
| FIND-17 | `DataPermissionHelper.ignore` 属高敏能力，缺少白名单与审计 | `RpmProjectServiceImpl.java:2392-2425` 等（工作流回调场景合理使用） | 白名单包 + 使用审计；禁止普通查询随意绕过 | 已修复待验收（`RpmDataPermissionIgnores` 覆盖 Service/handler/job；Controller 不在白名单） |
| FIND-18 | 状态字符串散落（"PREPARING/APPROVING/IN_PROGRESS..."）以 `String` 常量拼接判断 | `RpmProjectServiceImpl.java:143-198` 等多处 | 收敛为枚举/值对象 + 集中转换规则表 | 已修复待验收（主 Service + 孤儿巡检已换 `RpmProjectStatus`；其它类仍有字面量） |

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

**证据链**：

- RPM 业务/Mapper 默认 `@DS("slave")`（`RpmProjectServiceImpl.java:137-141`、`RpmProjectMapper.java:22-23`）；
- 工作流启动被放入 `@DS("master")` + `REQUIRES_NEW` 新事务（`RpmWorkflowMasterTransactionHelper.java:27-30`）；
- 正式申报 `submitFormalApply` 先 `startProjectApprovalFlow(p)` 后 `updateById`（`RpmProjectServiceImpl.java:2275-2283`）；
- 状态变更申请 `submitByBo` 在工作流启动失败时**仅降级手工审批**（`RpmProjectStatusRequestServiceImpl.java:125-138`）；
- 预/正式申报路径已改为失败回滚（`RpmProjectServiceImpl.java:2236-2247, 2277-2282`）——三种路径三种策略。

**短中期方案（建议按序落地）**：

1. 流程启动定义业务幂等键：`tenantId + projectId + flowCode + applyStage + businessVersion`；
2. 统一降级策略：**失败即回滚并登记补偿任务**，禁止无痕手工降级（除非业务显式声明双轨模式）；
3. 对"已建流但业务未关联/重复流"增加定时巡检与告警；
4. 中期引入 **Transactional Outbox**：
   - RPM 本地事务写 `rpm_workflow_outbox`；
   - 消费者幂等起流；
   - 成功回写 `flowInstanceId`；失败指数退避重试；超阈值人工补偿。

**验收标准（故障注入集成测试）**：工作流成功后 RPM 更新失败 → 不产生孤儿流；同一命令重复投递 → 不产生第二条流；回写失败 → 可重试收敛。

**建议监控指标**：`workflow_outbox_pending_total` / `failed_total` / `start_retry_total` / `orphan_instance_total` / `business_link_missing_total`。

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

按"抽一块、测一块、接口兼容"的绞杀式方法推进，先抽边界最清晰的 Query 类，再拆工作流协调与聚合写入。DTO 方向见台账；同时引入架构守护规则（P2，可选 ArchUnit）：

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

真正的首要剩余风险不是代码风格，而是：**跨库仍非原子（幂等键/巡检已落地，Outbox 未做）；核心 Service/BO 职责仍然膨胀；BO/VO 未拆、system/workflow API 未抽。** 异常回显与测试门禁已在本轮处理，证据见附录 A。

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
| `mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false` | **BUILD SUCCESS**（01:39） | reactor 全部 SUCCESS。关键模块：`ruoyi-common-mybatis` 5；`ruoyi-common-web` 9（含 TraceIdFilter 2）；`ruoyi-common-encrypt` 2；`ruoyi-system` 22；`ruoyi-workflow` 30；`ruoyi-rpm` 364/0/0/6 |

**复测（2026-09-07，FIND 待办落地后；工作目录 `backend/`）**

| 命令 | 结果 | 说明 |
|---|---|---|
| `mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false` | **BUILD SUCCESS** | `ruoyi-rpm` `Tests run: 376, Failures: 0, Errors: 0, Skipped: 6`；`ruoyi-common-web` 17（含 GlobalExceptionHandler 8） |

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
- `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/domain/bo/RpmProjectBo.java`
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
- [ ] 跨库/跨服务写操作有一致性方案（幂等键/outbox/补偿），而非仅"隔离事务"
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
