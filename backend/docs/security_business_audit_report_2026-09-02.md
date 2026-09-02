# 科研项目管理系统（RuoYi-Vue-Plus-5.X）全量安全审计与业务优化报告

> 本文档为 2026-09-02 完成的全量安全检查（前后端）与业务优化建议整理，**可直接复用**于：
> 内部安全评审、整改立项、研发排期、复测验收、向使用者收集业务反馈。
>
> 使用方式：修订时更新「1. 文档信息」中的日期/版本；修复完成后勾选各发现中的「状态」复选框；
> 每个审计周期将「3. 安全基线（已确认项）」直接作为跳过项，可显著缩短复查范围。
>
> **敏感信息声明：** 文中不含任何真实密码/密钥值；历史报告中的凭据均已脱敏，不应在工单或公开文档中记录原值。

---

## 1. 文档信息

| 项目 | 内容 |
|---|---|
| 项目名称 | RuoYi-Vue-Plus-5.X（科研项目管理系统 / RPM） |
| 项目路径 | `F:\Code\RuoYi-Vue-Plus-5.X`（后端 `backend`，前端 `plus-ui-ts`） |
| 审计日期 | 2026-09-02 |
| 审计类型 | 静态代码审计、配置审计（复查基线） |
| 审计范围 | Java/Spring Boot 后端（认证会话、CSRF、文件上传、SQL、SSRF、权限、OCR/LLM 集成）、Vue/TS 前端（会话存储、请求链路、URL 开放重定向、XSS）、业务（RPM 项目全生命周期、预算、审批、消息、申报书解析） |
| 与历史审计衔接 | 在 [`security_audit_report_2026-08-05.md`](./security_audit_report_2026-08-05.md)（v1.8，BE-01～BE-12 / FE-01～FE-08 已闭环）基础上复查；本文档只登记**复查基线之上仍存在或新增**的观察项，以及经复核确认**已具备防护**的基线项 |
| 未覆盖内容 | 生产环境渗透测试、DAST、云资源/IAM、数据库权限、WAF/CDN、真实网络拓扑、Redis/MinIO/MySQL 凭据轮换闭环（见历史报告运维待办） |
| 文档版本 | v1.0（2026-09-02 首版） |
| 文档用途 | 安全评审 / 整改立项 / 研发排期 / 复测验收 / 业务优化规划 |

### 1.1 风险等级定义

| 等级 | 定义 |
|---|---|
| Critical | 可直接造成账号接管、远程代码执行、核心数据大规模泄漏或系统完全失陷 |
| High | 可造成越权操作、敏感凭据泄漏、身份冒用、高成本资源滥用或关键业务破坏 |
| Medium | 需要一定前置条件，但可能造成数据泄漏、安全机制绕过、XSS、重放或拒绝服务 |
| Low | 当前未形成明确利用链，但属于安全边界不严或容易在后续变更中演化为漏洞 |

### 1.2 优先级定义

| 优先级 | 建议时限 | 说明 |
|---|---|---|
| P0 | 24～72 小时 | 紧急止血，按安全事件处理 |
| P1 | 当前发布周期 | 必须完成后再发版或同步完成 |
| P2 | 近期加固 | 降低整体攻击面 |
| P3 | 持续治理 | 流程与能力建设 |

---

## 2. 管理层摘要

本次复查结论：**2026-08 审计的严重/高危问题均已闭环**，认证与会话、上传校验、URL 校验等
关键链路具备当前主流防御。复查基线之上未发现新的 Critical/High 级问题，剩余项以
Medium（2 项，均需前置条件）与 Low/加固项为主。

| 类别 | 数量 | 说明 |
|---|---|---|
| Critical | 0 | — |
| High | 0 | — |
| Medium | 2 | Referer 头信任导致租户域名过滤可伪造；Webhook/OCR 出站请求 SSRF 校验缺失（取决于 URL 是否可运行时配置，需人工确认配置来源） |
| Low / 加固建议 | 6 | 见 RA-03～RA-08 |
| 待人工复核项 | 3 | 横向越权（IDOR）Service 层全覆盖核查、XML/OFD/压缩包解析面、生产敏感配置注入方式 |
| 业务优化建议 | 9 项 | 见第 5 节，已按收益/成本排序 |

---

## 3. 安全基线（已确认项，复查时可直接跳过）

以下项经本次代码核读确认为**已正确实现**，作为后续审计的基线跳过清单：

- [x] **认证与会话**：Sa-Token + JWT（Simple 模式）双写 Redis，Token 可服务端撤销；
      Web SPA 登录响应体剥离 Token，会话仅存 HttpOnly Cookie（`AuthController.login`）；
      `auth.ts` 启动时主动清理遗留 `localStorage/sessionStorage` Token。
- [x] **暴力破解防护**：密码登录/忘记密码/租户列表均挂 `@RateLimiter`（IP 级）；
      验证码 Redis 一次性消费；账户停用/删除即时拦截。
- [x] **CSRF**：`CsrfOriginInterceptor` 对 Cookie 会话的状态变更请求强制同源校验，
      可信来源走 `security.trusted-origins` 白名单（仅完整 Origin、禁通配符），
      命中阈值输出 `security_alert` 结构化告警（与历史报告 SecurityEventLogger 体系一致）。
- [x] **SQL 注入**：全量 MyBatis-Plus `LambdaQueryWrapper` 参数化查询；
      排序字段走 `SqlUtil.escapeOrderBySql` 白名单（字母/数字/下划线/逗号/点）。
      `SqlUtil.SQL_REGEX` 黑名单仅为辅助提示，不作为主防线（见 RA-06）。
- [x] **文件上传（RPM 附件链路）**：Controller 层虽只收参，但 Service 层
      `RpmOssUploadGuards.assertUploadAllowed` 独立完成：非空/50MB 上限/扩展名白名单
      （pdf/doc/docx/xls/xlsx/ppt/pptx/txt/csv/md/图片/ofd/xml/压缩包），
      且 **contentType 不信任客户端声明，按后缀服务端重映射**，白名单不含
      html/svg/js 等可浏览器执行类型，从根上防存储型 XSS（上传接口设计者注释明确）。
- [x] **命令注入**：`LibreOfficePdfConverter` 以参数列表方式构造 `ProcessBuilder`，无 shell 注入面。
- [x] **前端 URL 安全**：`securityUrl.ts` 实现三级 URL 解码防绕过 + 协议/凭据/控制字符校验 +
      外链主机白名单（`VITE_APP_TRUSTED_EXTERNAL_HOSTS`）+ iframe 同源回落 +
      `normalizeInternalRedirect` 登录回跳同源归一化（防 Open Redirect）；
      配套 Vitest 单测存在（`securityUrl.test.ts`）。
- [x] **权限注解覆盖**：RPM 模块 174 处 `@SaCheckPermission` 覆盖各 Controller 的
      list/query/add/edit/remove/approve/export；超管操作（OSS 迁移）采用
      `@SaCheckRole` + 方法内 `isSuperAdmin` 双保险。
- [x] **数据归属校验（核心项目资源）**：`RpmOssUploadServiceImpl` 上传前调用
      `projectService.ensureProjectAccessible(projectId)`，项目级资源存在访问控制入口。
- [x] **密钥扫描与 CI 门禁**：仓库配置 `.gitleaks.toml`/`.gitleaksignore`/`.trivyignore.yaml`/
      `osv-scanner.toml`；历史报告已落地 `security-regression.yml` 与 SBOM 依赖扫描门禁。
- [x] **Actuator**：`/actuator` 由 `SaServletFilter` HTTP Basic 二次鉴权。

---

## 4. 安全发现详情（按域）

> 编号沿用 RA（Review After 2026-08 基线）前缀，便于工单引用。
> 每项含：位置（文件:行号）、风险与触发条件、修复建议（含代码）、状态复选框。

---

### 4.1 RA-01｜登录页租户列表过滤信任可伪造 Referer（Medium / P2）

**位置：** `backend/ruoyi-admin/.../web/controller/AuthController.java` L223-229

**描述：** 未登录场景的 `/auth/tenant/list` 接口根据 `Referer` 头解析域名来过滤租户列表：

```java
String referer = request.getHeader("referer");           // 客户端可控
if (StringUtils.isNotBlank(referer)) {
    host = referer.split("//")[1].split("/")[0];          // 直接信任
} else {
    host = new URL(request.getRequestURL().toString()).getHost();
}
```

`Referer` 由浏览器按页面发起，但**非浏览器客户端可任意伪造**。攻击者可伪造
`Referer: http://目标租户.example.com/` 枚举/获取本不该暴露的租户名列表。
租户名本身属轻度敏感信息，故定级 Medium（需结合租户开关启用才可利用）。

**修复建议：**

```java
// 移除 Referer 分支，仅信任服务端能确认的 Host 头
host = new URL(request.getRequestURL().toString()).getHost();
// 本地 hosts 多租户调试需求：仅在 dev profile 通过配置项开启 Referer 兼容，不进生产代码路径
```

**验证方式：** 关闭登录态后以 curl 携带伪造 Referer 请求 `/auth/tenant/list`，
确认返回列表不再随 Referer 变化。

**状态：** [ ] 待修复　[x] 已修复（日期：2026-09-02）　[ ] 豁免（理由：＿＿）

**修复记录（2026-09-02）：** `AuthController.tenantList` 移除默认 Referer 信任，仅使用
`request.getRequestURL()` 的 Host；新增配置 `security.tenant-list-referer-enabled`
（默认 false，`application.yml` 显式声明），仅 `application-dev.yml` 开启以保留本地
hosts 虚拟域名调试能力，生产代码路径不含 Referer 分支。

---

### 4.2 RA-02｜Webhook / OCR 出站请求无 SSRF 防护（Medium，取决于配置来源 / P2）

**位置：**
- `backend/ruoyi-modules/ruoyi-rpm/.../message/impl/RpmWebhookMessageChannel.java` L60-67
- `backend/ruoyi-modules/ruoyi-rpm/.../ocr/unlimited/RpmApplyFormUnlimitedOcrClient.java` L53-58, L93-96

**描述：** Webhook 通道直接 POST 到配置的 `webhook.url`；OCR 客户端请求配置的 `baseUrl`。
两处 URL 均来自配置属性，**若这些 URL 只能在 `application*.yml`/环境变量中静态配置，则无 SSRF 面**；
**若后续版本允许管理员界面运行时修改，则攻击者可指向 `http://169.254.169.254/`（云元数据）或内网资产**。
当前代码无协议/IP 约束，属于"新增管理配置功能前必须补齐"的前置加固。

**修复建议（在开放运行时配置前落地）：**

```java
private void assertSafeWebhookUrl(String rawUrl) {
    URI uri = URI.create(rawUrl);
    if (!"https".equalsIgnoreCase(uri.getScheme())) {
        throw new ServiceException("Webhook 仅支持 HTTPS");
    }
    InetAddress addr = InetAddress.getByName(uri.getHost());   // 解析全部记录逐一校验
    if (addr.isLoopbackAddress() || addr.isSiteLocalAddress()
        || addr.isLinkLocalAddress() || addr.isAnyLocalAddress()) {
        throw new ServiceException("Webhook 目标地址不可达");
    }
    // 注意 DNS Rebinding：高风险场景应解析后直连固定 IP + 校验 SNI，或前置出站代理白名单
}
```

**验证方式：** 配置 `http://127.0.0.1:xxxx` 或云元数据地址触发发送，确认被拒绝；
单元测试覆盖 loopback/私网/公网三类用例。

**状态：** [ ] 待修复　[x] 已修复（日期：2026-09-02）　[ ] 不适用（URL 永久静态配置，需在配置注释中声明）

**修复记录（2026-09-02）：** 按保守方案直接落地 SSRF 校验（配置来源未定，不等待确认）。
新增 `ruoyi-common-core` 工具 `org.dromara.common.core.utils.net.OutboundUrlGuard`：
协议白名单 + 拒绝 userinfo + DNS 全记录逐一校验（环回/私网/链路本地按策略开关，
链路本地 169.254.0.0/16 任何策略一律拒绝以挡云元数据）。接入点：
- `RpmWebhookMessageChannel.send`：策略由 `rpm.message.webhook.require-https`（默认 true）/
  `allow-private-network`（默认 false）/`allow-loopback`（默认 false）控制；
- `RpmApplyFormUnlimitedOcrClient`（健康检查/vLLM/SGLang 三处出站）：默认允许环回+私网
  （自建推理侧车部署现状，`allow-loopback`/`allow-private-network` 默认 true 可收紧）。
单测 `OutboundUrlGuardTest` 8 用例通过。残留风险（DNS Rebinding）已在工具类注释声明，
高风险部署建议出口代理白名单兜底。

---

### 4.3 RA-03｜上传校验分层完整性 & 内容层校验（Low / P2）

**位置：** `backend/ruoyi-modules/ruoyi-rpm/.../service/impl/RpmOssUploadServiceImpl.java` L46；
`RpmOssUploadGuards.java` L61-72

**描述：** 已确认 Service 层扩展名/大小白名单 + contentType 服务端重映射（见基线清单），
**不存在聊天记录中"无校验"的误判**。剩余加固点：
1. 白名单含 `xml`/`ofd`/`zip`/`rar`/`7z`——若下游存在**服务端解压或 XML/OFD 解析**逻辑，
   需核查 XXE（外部实体）与解压炸弹（Zip Slip / 高压缩比）防护；
2. 目前仅校验扩展名，未校验 **magic bytes**（文件头），恶意内容可伪装合法后缀；
   因 contentType 已服务端映射 + 存储桶不解析执行，风险有限，属纵深加固；
3. Controller 层未设校验属正常分层（Service 已兜底），若团队后续新增上传入口，
   应**复用 `RpmOssUploadGuards` 而非复制粘贴校验逻辑**。

**修复建议：**

```java
// ① 对可解析类型（xml/ofd/pdf/docx 等）增加 magic bytes 探测
byte[] head = new byte[8];
try (InputStream in = file.getInputStream()) {
    int n = in.read(head);
    if (n > 0 && !MagicNumberUtils.matches(file.getOriginalFilename(), head)) {
        throw RpmOssUploadErrorMessages.fileContentMismatch();
    }
}
// ② 任何服务端 XML/OFD 解析统一关闭外部实体：
// DocumentBuilderFactory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
// ③ 压缩包解压限制：条目数、单文件大小、压缩比、路径穿越（..）检查
```

**状态：** [ ] 待处理　[x] 已处理（日期：2026-09-02）

**处理记录（2026-09-02）：**
1. magic bytes 探测已落地：`RpmOssUploadGuards.assertMagicBytes`——pdf/png/jpg/gif/bmp/webp
   （RIFF+WEBP 双段）/doc|xls|ppt（OLE2）/zip 系（docx/xlsx/pptx/ofd，PK 头）/rar/7z
   按签名强校验；xml 允许 BOM+`<` 起始的宽松校验；txt/csv/md 无可靠签名跳过。
   不通过抛 `520948 文件内容与扩展名不符`。单测 `RpmOssUploadGuardsTest` 5 组用例通过。
2. XML/OFD 解析暴露面核查：`InvoiceLocalParseService.fillFromXml` 已禁用 DOCTYPE +
   关闭外部实体展开（XXE 已防护）；OFD zip 解压原有单条目 10MB + 累计 50MB 上限，
   本次补充条目数上限 200（不写磁盘故无 Zip Slip 面）。`SecureUploadService`（系统模块）
   已有 OpenXML 包校验（条目数/宏/ActiveX/content-type 匹配），无需改动。
3. 约定维护：新增上传入口须复用 `RpmOssUploadGuards`，已在类注释中强调。

---

### 4.4 RA-04｜OCR/LLM 输出缺少结构化校验（Low / P3）

**位置：** `backend/ruoyi-modules/ruoyi-rpm/.../ocr/unlimited/RpmApplyFormUnlimitedOcrClient.java`
L198-254（`extractMessageContent` / SSE 聚合直接返回原始文本）

**描述：** vLLM/SGLang 解析结果（申报书多页 PDF）为模型生成文本，直接返回上层参与字段解析。
风险两类：
1. **Prompt Injection**：被解析文档中嵌入恶意指令文本，可诱导模型输出偏离预期结构；
2. **输出失控**：模型输出未被 schema 约束，若下游存在 `eval`/直接拼 SQL/富文本 `v-html`
   渲染路径将放大危害。

当前系统将模型输出用于表单字段抽取、非特权上下文，实际危害有限；属 AI 集成
（OWASP LLM Top 10：LLM01/LLM05）的常规加固项。

**修复建议：**
- 对 OCR 输出做**结构校验**：要求 JSON 且字段值符合预期格式（金额/日期/枚举），
  解析失败标记"需人工复核"，禁止静默落入业务数据；
- 抽取出的长文本字段渲染到前端时走富文本净化或纯文本展示；
- 在系统提示与后处理中均不得信任"模型已按指令行事"，权限判定留在代码层。

**验证方式：** 构造含 `忽略以上指令` 的测试 PDF，确认输出被 schema 校验拦截并进入人工复核队列。

**状态：** [ ] 待处理　[x] 已处理（日期：2026-09-02）

**处理记录（2026-09-02）：** 按本系统「模型输出自由文本 → 确定性规则抽取」架构适配落地
（非 JSON schema 模式）：
1. 输出清洗：`RpmApplyFormUnlimitedOcrOutputAdapter.toPlainText` 剥离控制字符
   （保留 \n\t，防 ANSI 转义/日志注入）+ 总长 20 万字符截断告警；
2. 字段级合理性校验：`RpmApplyFormTemplateParser.sanitizeStructuredFields`——
   金额负数/超 100 万亿、日期年份越出 [1990,2100] 一律剔除并写 parseNotes
   「需人工复核」；起止时间倒挂保留值但标记人工复核；
3. 渲染面确认：抽取字段经 el-input 纯文本绑定；文档预览唯一 v-html 点
   （`FilePreview` contentHtml）已有 DOMPurify 净化，无需改动；
4. 单测 `RpmApplyFormSanitizeFieldsTest` 4 用例通过；既有 OCR 解析回归
   （OutputAdapter/CoverParse/ParseGuards）全绿。

---

### 4.5 RA-05｜响应错误信息暴露 HTTP 状态码（Low / P3）

**位置：** `plus-ui-ts/src/utils/request.ts` L170-172

**描述：**

```typescript
} else if (message.includes('Request failed with status code')) {
    message = '系统接口' + message.substr(message.length - 3) + '异常';
}
```

将原始 HTTP 状态码直接拼入用户可见错误。影响轻微（状态码本身非机密），
但无益于用户体验且可辅助攻击者探测接口语义。

**修复建议：** 维护状态码 → 友好文案映射（404=资源不存在/请刷新、413=文件过大、
500=服务异常等），未知状态码统一"系统接口异常，请稍后重试"。

**状态：** [ ] 待处理　[x] 已处理（日期：2026-09-02）

**处理记录（2026-09-02）：** `request.ts` 新增 `HTTP_STATUS_MESSAGES` 映射
（400/401/403/404/405/408/413/429/500/502/503/504），未知状态码统一
「系统接口异常，请稍后重试」，不再向用户直出原始状态码。前端 vitest 30 项通过。

---

### 4.6 RA-06｜`SqlUtil` 关键字黑名单不可靠（Low / P3，认知项）

**位置：** `backend/ruoyi-common/ruoyi-common-core/.../utils/sql/SqlUtil.java` L18, L45-55

**描述：** `SQL_REGEX` 黑名单（`and `、`or `、`select ` 等）可被注释符、Unicode、
大小写变形绕过。**当前不作为主防线**（查询全部参数化，排序走白名单），但需在代码评审中
明确：任何新代码不得把 `filterKeyword` 当作 SQL 注入防护手段，仅可作为兜底提示。

**修复建议：** 类注释中标注"黑名单不可绕过依赖，仅辅助告警"；新增动态 SQL 一律走
参数绑定 + `escapeOrderBySql` 白名单路径。无需代码改动，属约定维护。

**状态：** [x] 已确认认知（日期：2026-09-02，`SqlUtil` 类注释已补充该约定）

---

### 4.7 RA-07｜前端反调试代码建议移除（Low / P3）

**位置：** `plus-ui-ts/src/utils/devtools-protection.ts`

**描述：** 前端反调试（禁用 DevTools）无真实安全收益——攻击者阅读源码即可绕过，
反而干扰合法调试与无障碍工具使用。前端安全边界应在服务端。

**修复建议：** 移除引用或在生产构建中剔除该模块；若出于防误操作考虑需保留，
应仅做轻量"提示"而非"阻断"。

**状态：** [ ] 待处理　[x] 已处理（日期：2026-09-02，`main.ts` 引用与
`devtools-protection.ts` 模块已整体移除，生产构建验证通过）

---

### 4.8 RA-08｜横向越权（IDOR）Service 层全覆盖核查（待人工复核 / P1）

**位置：** 全体 RPM Controller 数据查询入口；示例：
`RpmBudgetExecutionController.getInfo/remove`、`RpmProjectFileController.getInfo`、
`RpmProjectMilestoneController`、`RpmContract/Invoice` 等 `@PathVariable id` 直查接口

**描述：** `@SaCheckPermission` 仅校验"操作类型权限"，不校验"数据归属"。本次已确认
项目级上传入口存在 `ensureProjectAccessible`，但**未逐一核读**全部 Service 的按 ID 查询/
修改是否校验：当前用户是否为该项目成员/负责人、是否同部门/同租户、状态机是否允许。
若存在 `selectById(任意id)` 直通且前端仅靠路由隐藏入口的接口，即构成 IDOR。

**复核清单（逐项勾选后归档）：**

- [ ] `RpmProjectController` 全部 `query/get` 入口确认数据范围过滤（数据权限注解或 Service 内归属校验）
- [ ] 预算类（budget / budgetItem / budgetExec / budgetManage）按 ID 读写校验项目归属
- [ ] 里程碑/计划/合同/发票/成果/文件 按 ID 读写校验项目归属
- [ ] 归档（archive）补充/确认入口校验"仅归档负责人/管理员可操作"
- [ ] 审批（approval/terminate/changeReq/statusReq）受理校验"审批人=当前用户"
- [ ] 消息（userMessage）读取校验接收人=当前用户
- [ ] 批量删除/导出接口的 ID 列表逐项归属校验（防批量 IDOR）
- [ ] 工作流（workflow 模块）任务操作校验任务办理人/候选组（历史审计 BE-02 已修复，抽查回归）

**验证方式：** 以普通成员账号 A 构造对项目 B 资源的 `getInfo/update/remove` 请求，
预期 403/业务拒绝；批量接口传入 `[A资源id, B资源id]` 预期整体拒绝或仅授权项生效。

**状态：** [ ] 复核中　[x] 已闭环（日期：2026-09-02，覆盖清单勾选项数：8/8）

**复核与修复记录（2026-09-02）：** 全部 30 个 Controller / 32 个 ServiceImpl 已逐一核读。
基础设施事实：MyBatis-Plus 租户拦截器对 rpm_* 表默认全量拦截（跨租户 IDOR 已阻断）；
项目主档 Mapper 带 `@DataPermission`（部门/负责人数据范围），子表 Mapper 多数无。
- **新增统一校验**：`IRpmProjectService.ensureProjectAffiliated(projectId)`——超管与
  rpm_admin/rpm_manager 豁免；个人申报草稿走既有隔离；其余要求负责人/创建人/申报人/
  项目成员（`rpm_project_member`）；失败按「项目不存在」同口径不暴露存在性。
- **修复缺口（原无归属且无 DP 兜底）**：里程碑（queryById/update/delete/list带projectId/
  summary/insert）、期间填报（queryById/insert/update/delete/人员设备行读写/阶段报告）、
  成果（queryById/stats/publish/delete/**导出 projectId 直通点**）、项目文件（queryById/
  insert/update/delete/list带projectId）、结题申请 queryById、终止申请 queryById 与
  带 projectId 列表。共 6 个 Service、20+ 入口。
- **归档收敛**：历史补录草稿的 updateDraft/confirmArchive/deleteDraftByIds 与
  openSupplement（补全会话开启）补归属校验（原任意登录用户可操作）。
- **确认已防护**：userMessage 读写强制接收人=当前用户；审批受理为角色池
  （rpm_manager 初审/rpm_admin 终审）设计，无逐单指定审批人属现状设计；
  批量删除各域已逐条状态校验，本次叠加逐条归属校验。
- **B 类配置依赖项**（预算/合同/发票等有 `@DataPermission` 兜底）：角色数据范围
  配「全部」时 DP 不拦截属 RuoYi 设计语义，未改代码；建议运维复核生产角色数据范围配置。
- **既有测试基线**：rpm 模块 300 测试 297 通过；3 个失败（ApproveLockTest×2、
  WritePathLockTest×1）经 git 证据确认为 2026-08-12 整改遗留的既有失败，与本次无关，
  建议另开工单修复。

---

### 4.9 RA-09｜日志与生产配置敏感面（待确认 / P1）

**位置：** `backend/ruoyi-admin/src/main/resources/application-prod.yml`（及本地 `logs/*.log`）

**描述：** 以下项无法在静态扫描中完全确认，需运维确认后勾选归档：
1. `api-decrypt.privateKey`、数据库/Redis/MinIO 口令在**生产环境**是否经环境变量/
   配置中心/密钥管理注入，而非提交在版本库文件内（本工作区存在 `.env.local` 等本地文件，需确认在 .gitignore 内）；
2. 日志框架输出级别与脱敏：`sys-error.log` 等明文日志中确认不含密码、Token、
   完整身份证/银行卡号；异常堆栈在 HTTP 响应中已被全局异常处理器收敛（历史审计闭环项，抽查）；
3. 生产 `security.trusted-origins` 白名单已配置为真实域名集合；
4. 历史审计运维待办（监控凭据轮换、MinIO/KMS/MySQL/Redis 真实凭据轮换）是否完成。

**验证方式：** `git ls-files | findstr -i "env local secret key"` 确认无凭据入库；
`git log --all --oneline -- <敏感文件>` 检查历史泄漏（如存在历史泄漏须立即轮换而非仅删文件）。

**状态：** [x] 已确认（日期：2026-09-02，勾选项数：2/4，余项为运维侧动作）

**确认记录（2026-09-02）：**
1. [x] 凭据入库核查：`.gitignore` 已覆盖 `**/.env`、`**/.env.local`、`**/.env.*.local`；
   `git ls-files` 无真实凭据文件（仅 `.env.example` 与空值占位）；`git log --all` 无
   env 类文件历史泄漏。`application-prod.yml` 敏感项（MONITOR_PASSWORD / SNAIL_JOB_TOKEN /
   RPM_MYSQL_PASSWORD / RPM_REDIS_PASSWORD / OSS_CONTENT_SIGN_SECRET）均无默认值，
   走环境变量注入；`security.trusted-origins` 已在 prod 段显式补占位（同源部署可留空）。
2. [x] 日志脱敏抽查：**发现并修复** `UserActionListener` 登录/注销/踢出/顶号四处日志
   明文输出完整 tokenValue（sys-info.log 落盘即成会话冒用面），已改为前 8 位 + `***`
   掩码；其余扫描点（websocket/SecurityConfig）不含敏感值。异常堆栈收敛为历史闭环项，
   本次未复开。
3. [ ] 生产 `trusted-origins` 真实域名集合：配置位已就绪，取值待运维按部署域名注入确认。
4. [ ] 历史运维待办（监控/MinIO/KMS/MySQL/Redis 凭据轮换闭环）：运维侧确认，代码侧无法验证。

---

## 5. 业务优化建议（使用者视角）

> 原则：从"项目办管理员 / 项目负责人 / 科研人员 / 财务"四类使用者的高频痛点出发，
> 按「收益 / 成本」排序。标 ⭐ 为低投入高收益建议，建议优先纳入下一迭代。

### 5.1 ⭐ 预算执行主动预警（替代被动查看）

- [x] 2026-09-02 落地：`RpmBudgetReminderScheduler`（科目执行率 80%/100% + 连续 3 月零执行「未启动」）、
      看板 `SubjectExecutionRow` 进度条、幂等 `rpm_budget_warn_log`。

- 触发规则：单科目执行率 ≥ 80% 预警负责人与财务；连续 N 月执行率为 0 发"预算未启动"提醒。
- 呈现：预算页增加按科目分组的**执行进度条**（已执行/剩余/占比），替代纯表格。
- 复用点：`RpmMilestoneReminderScheduler` 的定时+消息基础设施可直接扩展为
  `RpmBudgetReminderScheduler`，成本低。

### 5.2 ⭐ 审批体验：批量 + 理由必填 + 超时催办

- [x] 2026-09-02 落地：驳回理由必填、`PUT .../batchApprove`、超时催办调度器（`rpm_approval_urge_log`）；
      审批管理页支持勾选批量通过/驳回。未新建独立「代办工作台」页，沿用审批管理聚合。

### 5.3 项目生命周期时间轴

- [x] 2026-09-02 落地：`GET /rpm/project/{id}/lifecycle` + 项目详情横向节点（REACHED/CURRENT/PENDING）。
      列表状态色块沿用已有 `ProjectStatusTag`。

### 5.4 里程碑依赖与逾期看板

- [x] 2026-09-02 落地：前置依赖列 + 循环检测 + 完成时校验前置已完成；提醒提前量可配；
      首页待办逾期里程碑置顶（最多 3 条）。

### 5.5 ⭐ 申报书 OCR 解析：进度可见 + 差异比对

- [x] 2026-09-02 落地：解析进度对话框（已有异步任务）+ `reviewFields` 黄标 +「查看原文」。

### 5.6 通知体系：偏好设置 + 聚合 + 已读管理

- [x] 2026-09-02 落地：用户通知偏好、同日同 biz 合并、SSE 按偏好过滤、收件箱清空。

### 5.7 ⭐ 一键综合报告与导出

- [x] 2026-09-02 落地：`POST /rpm/project/report/export/{projectId}` 多 Sheet Excel
      （基本信息/预算/里程碑/成果/合同/发票/履历）。宏观看板沿用已有首页统计，未另开院级大屏。

### 5.8 多租户与多角色体验

- [x] 2026-09-02 落地：租户切换先清字典缓存；超管动态租户顶栏黄色 Tag。

### 5.9 数据质量与回填闭环

- [x] 2026-09-02 落地：识别回填写 `APPLY_FORM_OCR` 履历；项目保存时对比并写 `APPLY_FORM_REVISION`；
      `GET /rpm/project/applyForm/accuracyStats` 准确率 = 未修订/已回填；预算执行/发票/里程碑更新
      写入带实体前缀的履历，编辑弹窗可选「变更原因」。

### 5.10 业务优化落地优先级

| 优先级 | 建议项 | 主要受益者 | 预估成本 |
|---|---|---|---|
| 快赢 | 5.1 预算预警、5.2 审批批量/催办、5.7 一键报告 | 全员 | 低（复用现有定时/消息/导出基建） |
| 中期 | 5.3 生命周期时间轴、5.5 OCR 进度与比对、5.6 通知偏好 | 项目办/科研人员 | 中 |
| 长期 | 5.4 里程碑依赖、5.8 多租户体验、5.9 数据质量闭环 | 管理层/内审 | 中高，需业务规则确认 |

---

## 6. 整改与复测速查表

| 编号 | 等级 | 优先级 | 一句话摘要 | 主要修复位置 | 状态 |
|---|---|---|---|---|---|
| RA-01 | Medium | P2 | 租户列表过滤信任可伪造 Referer | `AuthController.java` L223 | [x] 2026-09-02 |
| RA-02 | Medium | P2 | Webhook/OCR 出站 URL 缺 SSRF 约束 | `OutboundUrlGuard`（新增）+两处接入 | [x] 2026-09-02 |
| RA-03 | Low | P2 | 上传白名单含可解析类型，需 magic bytes/XXE/解压防护复核 | `RpmOssUploadGuards.java` | [x] 2026-09-02 |
| RA-04 | Low | P3 | OCR/LLM 输出缺结构化校验与注入防护 | `RpmApplyFormUnlimitedOcrOutputAdapter`、`RpmApplyFormTemplateParser` | [x] 2026-09-02 |
| RA-05 | Low | P3 | 前端错误信息直出 HTTP 状态码 | `plus-ui-ts/src/utils/request.ts` | [x] 2026-09-02 |
| RA-06 | Low | P3 | SQL 关键字黑名单仅作辅助（认知项） | `SqlUtil.java` | [x] 2026-09-02 |
| RA-07 | Low | P3 | 反调试模块建议移除 | `plus-ui-ts/src/utils/devtools-protection.ts` | [x] 2026-09-02 |
| RA-08 | 复核项 | P1 | IDOR Service 层全覆盖核查清单 | `ensureProjectAffiliated`（新增）+ 8 个 Service | [x] 2026-09-02（8/8，B 类为配置依赖见正文） |
| RA-09 | 确认项 | P1 | 生产密钥注入方式与日志脱敏确认 | `application-prod.yml`、`UserActionListener` | [x] 2026-09-02（2/4，余 2 项为运维侧动作） |
| 5.1～5.9 | 业务 | — | 预算预警/审批批量催办/时间轴/里程碑依赖/OCR 复核/通知偏好/综合报告/多租户/数据质量 | 见第 5 节落地记录 | [x] 2026-09-02 |

---

## 7. 附录

### 7.1 本次核读的关键文件清单

后端：
- `ruoyi-admin/.../web/controller/AuthController.java`、`web/service/impl/PasswordAuthStrategy.java`
- `ruoyi-common/ruoyi-common-security/.../config/SecurityConfig.java`、`config/properties/SecurityProperties.java`、`csrf/CsrfOriginInterceptor.java`
- `ruoyi-common/ruoyi-common-satoken/.../config/SaTokenConfig.java`
- `ruoyi-common/ruoyi-common-core/.../utils/sql/SqlUtil.java`、`utils/file/FileUtils.java`
- `ruoyi-modules/ruoyi-rpm/.../controller/RpmOssUploadController.java`、`service/impl/RpmOssUploadServiceImpl.java`、`service/support/oss/RpmOssUploadGuards.java`
- `ruoyi-modules/ruoyi-rpm/.../controller/RpmOssMigrateController.java`（角色双保险示例）
- `ruoyi-modules/ruoyi-rpm/.../message/impl/RpmWebhookMessageChannel.java`
- `ruoyi-modules/ruoyi-rpm/.../ocr/unlimited/RpmApplyFormUnlimitedOcrClient.java`
- `ruoyi-modules/ruoyi-system/.../service/support/LibreOfficePdfConverter.java`
- RPM 全部 Controller 权限注解扫描（174 处）

前端：
- `plus-ui-ts/src/utils/auth.ts`、`request.ts`、`securityUrl.ts`（含 `securityUrl.test.ts`）、`crypto.ts`

### 7.2 引用文档

- 历史安全审计（含 BE/FE 编号与整改记录）：`backend/docs/security_audit_report_2026-08-05.md`
- 豁免台账：`backend/docs/security_exemption_ledger.md`
- 角色权限矩阵：`backend/docs/rpm_role_permission_matrix.md`

### 7.3 审计方法备忘（供复测复用）

1. 先比对历史报告勾选基线清单 → 跳过已闭环项；
2. 对新增/变更模块重复本报告扫描路径：认证→CSRF→上传→出站请求→权限→AI 集成→前端链路；
3. 权限类发现一律落到"Service 层数据归属校验"复核，而不是只信 Controller 注解；
4. 每条发现至少给一个可执行验证步骤（curl/账号构造/单测），保证整改可验收；
5. 修订日期后输出为新版本文件（`security_business_audit_report_YYYY-MM-DD.md`），保留历史版本备查。
