# RuoYi-Vue-Plus-5.X 项目安全漏洞审计报告

> 本材料根据 2026 年 8 月 5 日完成的静态代码审计结果整理，可直接作为内部安全评审、整改立项、研发排期和复测验收材料使用。
>
> **敏感信息声明：** 报告中的密码、密钥等敏感值均已脱敏，不应在工单或公开文档中记录原值。

---

## 1. 文档信息

| 项目 | 内容 |
|---|---|
| 项目名称 | RuoYi-Vue-Plus-5.X |
| 项目路径 | `F:\Code\RuoYi-Vue-Plus-5.X` |
| 审计日期 | 2026-08-05 |
| 审计类型 | 静态代码审计、配置审计、前端依赖 SCA、后端显式依赖核查 |
| 审计范围 | Java/Spring Boot 后端、Vue/TypeScript 前端、Nginx/Docker 配置、认证授权、文件处理、凭据管理及第三方依赖 |
| 未覆盖内容 | 生产环境渗透测试、DAST、云资源/IAM、数据库权限、WAF/CDN、真实网络拓扑 |
| 风险状态 | 后端 BE-01～BE-12 与前端 FE-01～FE-08 已完成代码整改；BE-05/BE-06 历史凭据轮换及生产 TLS、Cookie、CORS/Origin 白名单仍需运维闭环 |
| 文档版本 | v1.8（2026-08-13：后端剩余验收——生产启动失败检查、CORS 精确来源与响应头测试、停用/改密踢会话、`/demo` 源码门禁；此前 v1.7 完成依赖验收） |
| 最新整改复测 | 2026-08-13 |
| 文档用途 | 安全评审 / 整改立项 / 研发排期 / 复测验收 |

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

本次审计确认项目至少存在：

| 类别 | 数量/状态 |
|---|---|
| 严重漏洞 | 1 |
| 高危问题 | 8 |
| 中低危缺陷 | 多项 |
| 前端依赖告警 | 整改后生产依赖 `npm audit --omit=dev --audit-level=high` = **0**（原 109 含开发/传递噪声） |
| 后端 Spring Boot | 已升级至 **3.5.14**（修复 GHSA-wwpq-f5c3-7hvx） |

### 2.1 立即处理项

1. 忘记密码接口缺少账号所有权验证，可能导致任意账号接管。
2. 工作流实例接口缺少功能权限和资源归属校验，可能导致跨用户读取、修改、撤销、删除流程。
3. 生产应用直接包含多个无权限 Demo Controller。
4. 生产监控凭据硬编码在受 Git 跟踪的 Maven 配置中。
5. Bearer Token 存储在 `localStorage`，并被拼入 iframe 和 WebSocket URL。
6. 用户原始密码被明文写入 `sessionStorage`。
7. 工作区存在 MinIO/KMS、MySQL、Redis 等基础设施凭据。
8. 短信、邮箱验证码发送接口缺少多维限流，登录验证码可以重复使用。

> **处置原则：** 账号接管、工作流越权和生产凭据泄漏建议按 **P0 紧急事件** 处理，而不是按一般代码优化处理。

### 2.2 整改与复测结论（截至 2026-08-12）

| 项目 | 结论 |
|---|---|
| 后端代码整改 | BE-01～BE-12 已完成对应代码、配置和 SQL 修复 |
| 编译验证 | `ruoyi-admin`、`ruoyi-workflow`、`ruoyi-system` 及其依赖模块编译成功，Maven Reactor 共 30 个模块 `BUILD SUCCESS` |
| 自动化测试 | 安全回归测试累计 68 项全部通过（验证码一次性/并发消费、忘记密码所有权、工作流同租户/跨租户/批量 ID 越权、参与者只读通道、任务级 IDOR、安全事件告警等） |
| 安全告警 | 新增统一 `SecurityEventLogger`：限流命中、验证码消费失败、密码重置拒绝、登录锁定、CSRF 拦截均输出结构化 `security_event`，窗口达阈值输出 ERROR 级 `security_alert` 供日志平台告警 |
| CI 门禁 | 新增 `security-regression.yml`（后端安全测试 + 前端 Vitest + Gitleaks 秘密扫描阻断）；`security-dependency-scan.yml` 增加前后端 CycloneDX SBOM 产物 |
| 差异质量检查 | `git diff --check -- backend` 通过；根 POM 未发现连续问号乱码 |
| 业务规则已确认 | BE-02 参与者只读通道：只读三入口放行任务参与者（待办/转办/委托/抄送/历史办理/协作），写操作仍限发起人与管理通道；角色绑定见 `script/sql/rpm_workflow_instance_read_permission_patch.sql` |
| 运维待闭环 | 轮换历史监控、MinIO/KMS、MySQL、Redis 等真实凭据，并配置生产环境密钥和 CORS 白名单 |
| 前端安全整改 | FE-01～FE-08 已完成：Web 使用 HttpOnly Cookie，会话 Token 不再进入 Web Storage、iframe/WebSocket URL 或 SSE Header，外链/iframe/redirect 统一实施安全 URL 策略 |
| 本轮新增验证 | URL 安全 Vitest 30 项通过；CSRF JUnit 4 项通过；定向 ESLint、前端生产构建及后端 30 模块聚合编译通过 |
| 验证限制 | 全量 `vue-tsc --noEmit` 仍受仓库既有类型基线错误阻断，本轮安全整改文件未出现在报错列表中 |
| 前端联动 | 验证码发送接口已由 GET 改为 POST；忘记密码请求必须携带验证码目标、渠道、验证码和客户端标识 |

---

## 3. 审计范围与方法

### 3.1 后端审计范围

- 登录、注册、忘记密码和验证码流程
- Sa-Token 全局认证与接口权限注解
- 资源归属和对象级授权
- 工作流实例及审批操作
- SQL 拼接和 MyBatis/MyBatis-Plus 使用
- 文件上传、头像上传、OSS 下载和签名 URL
- XSS、CORS、Swagger、Actuator 和监控配置
- Java 反序列化、命令执行、XML、ZIP 等高风险处理
- Maven 显式依赖版本
- Docker、Nginx 和 `.env` 配置

### 3.2 前端审计范围

- Token、密码和身份信息的浏览器存储
- iframe、WebSocket 和 URL 参数
- `v-html`、DOMPurify 和富文本展示
- 外链、菜单 URL 和登录 redirect
- 文件预览与下载
- CSP 配置和动态代码执行
- `package-lock.json` 依赖风险

---

## 4. 发现项索引

| 编号 | 标题 | 等级 | 优先级 | 方向 | 整改状态 |
|---|---|---|---|---|---|
| BE-01 | 忘记密码接口缺少账号所有权验证 | Critical | P0 | 后端 | ✅ 后端已修复 |
| BE-02 | 工作流实例接口缺少权限和资源归属校验 | High | P0 | 后端 | ✅ 已修复（2026-08-12 参与者只读规则经业务确认落地） |
| BE-03 | 生产应用包含无权限 Demo Controller | High | P0 | 后端 / DevOps | ✅ 后端已修复 |
| BE-04 | 短信和邮箱验证码接口可被批量滥用 | High | P1 | 后端 | ✅ 后端已修复 |
| BE-05 | 生产监控凭据硬编码在 Git 跟踪文件中 | High | P0 | DevOps / 安全 | 🔶 代码已修复，待轮换历史凭据 |
| BE-06 | 工作区存在基础设施凭据 | High | P0/P1 | DevOps / 安全 | 🔶 配置已修复，待轮换历史凭据 |
| BE-07 | 短信和邮箱登录验证码可重复使用 | Medium-High | P1 | 后端 | ✅ 后端已修复 |
| BE-08 | OSS 内容签名存在公开固定兜底密钥 | Medium | P1 | 后端 | ✅ 代码已修复，待配置生产密钥 |
| BE-09 | 通用 OSS 上传校验不足 | Medium | P1 | 后端 | ✅ 后端已修复并测试 |
| BE-10 | 头像上传仅检查扩展名 | Medium | P1 | 后端 | ✅ 后端已修复并测试 |
| BE-11 | XSS 过滤机制覆盖和处理方式不足 | Medium | P2 | 后端 | ✅ 后端已修复并测试 |
| BE-12 | CORS 默认配置过于开放 | Medium | P2 | 后端 | ✅ 代码已修复，待配置生产白名单 |
| FE-01 | Bearer Token 长期存储在 localStorage | High | P1 | 前端 | ✅ 代码已修复，生产 Cookie/TLS 待验证 |
| FE-02 | 用户原始密码明文存储在 sessionStorage | High | P0/P1 | 前端 | ✅ 已修复 |
| FE-03 | Token 被拼入 iframe URL | High | P0 | 前后端 | ✅ 已修复，历史日志待清理 |
| FE-04 | Token 被拼入 WebSocket 握手 URL | High | P0 | 前后端 | ✅ 已采用 HttpOnly Cookie + Origin 校验修复 |
| FE-05 | CSP 允许不安全脚本执行 | Medium | P2 | 前端 / 运维 | ✅ 已移除 `unsafe-eval`，nonce/`unsafe-inline` 待加固 |
| FE-06 | 动态 iframe 缺少协议、来源白名单和 sandbox | Medium-Low | P2 | 前端 | ✅ 已修复 |
| FE-07 | 外部菜单 URL 校验不严格 | Low-Medium | P2 | 前端 | ✅ 已修复，生产外链白名单待配置 |
| FE-08 | 登录 redirect 缺少站内白名单 | Low | P3 | 前端 | ✅ 已修复 |
| INF-01 | 默认 Nginx 仅监听 HTTP | Medium→High* | P1/P2 | 运维 | ✅ 配置已就绪，生产待启用证书 |

\* 无上游 TLS 终止时应按 High 处理。

---

## 5. 后端漏洞及高危问题

### BE-01 忘记密码接口缺少账号所有权验证

| 项目 | 内容 |
|---|---|
| 风险等级 | Critical |
| 整改优先级 | P0 |


**整改状态（2026-08-05）**：✅ 后端修复完成

**已实施修复**

- 忘记密码请求新增并强制校验 `clientId`、`verificationTarget`、`verificationType`、`verificationCode`。
- 重置目标必须与账号实际绑定的手机号或邮箱一致，验证码用途必须为 `reset-password`。
- 验证码绑定租户、客户端、用途、渠道和目标摘要，并通过 Redis CAS 原子消费。
- 密码修改成功后调用 `LoginHelper.kickoutSysUser(userId)`，按 `userType:userId` 踢出全部存量会话（不再误踢数字 userId）。
- 账号不存在、绑定目标不匹配或验证码错误时统一返回通用失败信息，降低账号枚举风险。

**验证结果**

- 相关模块编译通过；Redis 原子消费和会话踢出 API 已完成编译验证。
- 前端仍需按本文“前端联动”说明调整请求字段和验证码发送方式。

**涉及文件**

- `backend/ruoyi-admin/src/main/java/org/dromara/web/controller/AuthController.java:167-172`
- `backend/ruoyi-admin/src/main/java/org/dromara/web/service/SysRegisterService.java:81-111`

**审计时问题描述（整改前）**

`/forgotPassword` 接口调用 `resetPassword()` 后，根据租户和用户名查找用户，并直接将密码修改为调用方提交的新密码。

当前校验仅包括：

- 新密码和确认密码是否一致
- 在图片验证码启用时校验通用图片验证码

当前未验证：

- 用户旧密码
- 用户绑定手机号
- 用户绑定邮箱
- 短信或邮件验证码
- 一次性密码重置令牌
- 其他能够证明账号所有权的信息

当图片验证码功能关闭时，代码甚至不会执行验证码校验。

**潜在攻击场景**

攻击者获得或猜测租户 ID 和用户名后：

1. 获取或绕过通用图片验证码
2. 调用忘记密码接口
3. 提交攻击者指定的新密码
4. 使用新密码登录目标账户

若目标是管理员或高权限业务人员，将直接导致系统管理权限或关键业务权限被接管。

**影响**

- 普通用户账号接管
- 管理员账号接管
- 敏感数据泄漏
- 审批、流程、用户、角色和配置被篡改
- 可能进一步获取数据库、对象存储或其他基础设施权限

**整改建议**

1. 在安全重构完成前临时关闭该接口。
2. 重置密码必须验证账号已绑定的手机号或邮箱。
3. 使用高熵一次性重置令牌：
   - 5～15 分钟有效
   - 仅允许使用一次
   - 服务端仅保存令牌摘要
   - 绑定租户、用户、用途和客户端
   - 使用后原子删除
4. 图片验证码只能作为自动化攻击防护，不能作为账号所有权证明。
5. 重置成功后吊销该用户所有 Token、Refresh Token 和 Session。
6. 对外统一返回“如果账号存在，重置信息已发送”，避免用户枚举。
7. 增加密码重置审计日志及异常频率告警。

**验收标准**

- [x] 未通过绑定手机号、邮箱或合法重置令牌时，无法修改密码
- [x] 同一重置令牌第二次使用失败
- [x] 重置密码后旧 Token 全部失效
- [x] 不存在通过错误响应枚举用户名的差异
- [x] 对暴力请求和批量账号重置尝试有明确限流和告警（发送多维限流 + 验证码消费失败/重置拒绝均输出 `security_event` 并在窗口达阈值后输出 `security_alert`；接入具体告警平台为运维动作）

---

### BE-02 工作流实例接口缺少权限和资源归属校验

| 项目 | 内容 |
|---|---|
| 风险等级 | High |
| 整改优先级 | P0 |


**整改状态（2026-08-12）**：✅ 修复完成，参与者只读规则已经业务确认并落地

**已实施修复**

- 控制器增加实例列表、查询、删除、修改和变量操作等细粒度权限。
- 服务层对详情、列表、删除、撤销、历史、变量、作废、激活/挂起和终止等操作执行资源归属校验。
- 批量删除逐条校验全部 ID，混入不存在或无权实例时整批拒绝。
- 已同步 MySQL、PostgreSQL、Oracle、SQL Server 初始化 SQL，并新增 MySQL 幂等升级脚本。

**参与者授权规则（2026-08-12 与业务确认后实施）**

- 读写断言拆分：写操作（删除/撤销/作废/激活/变量修改/终止）维持 `assertInstanceAccess`（仅发起人/超管/租户管理员/`workflow:instance:manage`）；只读入口（`getInfo`、`flowHisTaskList`、`instanceVariable`）改用 `assertInstanceReadAccess`，额外放行任务参与者。
- 参与者认定（新增 `FlowParticipantChecker`）：待办办理人（flow_user 审批/转办/委托）+ 抄送人（type=4）+ 历史办理人 `flow_his_task.approver` + 协作人 `collaborator`；引擎完成任务后删除 flow_user 行，历史侧必须查 flow_his_task；参与者通道不跨越租户边界。
- 权限注解层：新增幂等 SQL 补丁 `script/sql/rpm_workflow_instance_read_permission_patch.sql`，为 `rpm_specialist`/`rpm_manager`/`rpm_admin` 补绑 `workflow:instance:query`（11823）与 `workflow:instance:variable`（11826）；服务层断言仍是最终防线。已于 2026-08-12 在开发库与远程库（172.16.17.102）`ry_vue_5.x` 执行并验证：连带补齐了此前未落地的 BE-02 菜单补丁（11621 perms 更正 + 11823～11827 菜单创建），并将 `workflow:instance:manage`（11827）授予 `rpm_admin` 以恢复管理员的全局流程视图；写类按钮（11824/11825）未授予任何业务角色。其他环境按同一补丁重放即可。
- 次生修复 1：`getTask/{taskId}` 任务级 IDOR——`FlwTaskServiceImpl.selectById` 新增 `assertTaskReadAccess`（管理通道 `workflow:task:monitor` / 发起人 / 参与者），此前任意登录用户可按 taskId 遍历读取任务详情。
- 次生修复 2：审批管理"正式申报手工驳回"必然 403——操作者（负责人/科研管理员）并非发起人，`RpmApprovalManageServiceImpl` 改走新增的内部终止通道 `terminateInstanceInternal`（调用方已完成自身角色校验，javadoc 明确禁止控制器直调）。

**涉及文件**

- `backend/ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwInstanceController.java:36-184`

**审计时问题描述（整改前）**

该控制器包含多个高敏感度接口，但未发现 `@SaCheckPermission`。涉及功能包括：

- 查询运行中的流程实例
- 查询已完成的流程实例
- 根据业务 ID 查询流程详情
- 删除运行中流程
- 删除历史流程
- 撤销流程
- 激活或挂起流程
- 获取流程变量
- 修改流程变量
- 作废流程

服务调用处也未体现调用人和目标流程的归属校验。

**潜在攻击场景**

普通登录用户通过枚举 `businessId`、`instanceId` 或批量 ID 参数，可能访问或修改其他用户、其他部门或其他业务实体的流程数据。

**影响**

- 跨用户、跨部门数据泄漏
- 修改审批变量
- 撤销或作废他人流程
- 删除流程记录
- 破坏审批完整性
- 造成业务状态和数据库状态不一致

**整改建议**

1. 为每个接口添加细粒度功能权限。
2. 服务层执行资源级授权，不能只依赖控制器注解。
3. 授权条件至少覆盖：
   - 流程发起人
   - 当前任务参与人
   - 候选用户或候选组
   - 业务实体所有者
   - 部门和数据权限
   - 流程管理员
4. 批量操作逐条检查，不允许只检查第一条记录。
5. 读取和修改流程变量需要单独权限。
6. 删除、作废、撤销和变量修改应记录操作前后值。

**验收标准**

- [x] 普通用户不能读取或操作不属于自己的流程（当前按发起人归属）
- [x] 直接修改 ID 不能绕过权限
- [x] 管理员权限必须由明确权限项授予
- [x] 服务层单元测试覆盖同租户越权、跨租户越权和批量 ID 越权（`FlwInstanceServiceAuthTest`，2026-08-12 通过）
- [x] 所有高风险流程操作均可在审计日志中追溯（Controller 操作日志 + 2026-08-12 新增流程变量修改前后值 `workflow_variable_updated` 审计事件；日志平台侧保留与检索验证为运维动作）
- [x] 任务参与者只读访问其参与流程的规则已经业务确认并实现（只读三入口放行参与者，写操作仍限发起人/管理通道；`FlowParticipantCheckerTest` 6 项 + `FlwTaskServiceAuthTest` 5 项 + 实例授权测试合计 30 项通过）
- [x] 任务详情接口（getTask）已增加办理人/管理人校验，消除任务级 IDOR

---

### BE-03 生产应用包含无权限 Demo Controller

| 项目 | 内容 |
|---|---|
| 风险等级 | High |
| 整改优先级 | P0 |


**整改状态（2026-08-05）**：✅ 后端修复完成

**已实施修复**

- `ruoyi-admin` 默认依赖中移除 `ruoyi-demo`。
- 新增 Maven `demo` profile，仅在显式使用 `-Pdemo` 时加载 Demo 模块。
- 删除默认应用配置中的 Demo Swagger 扫描分组。

**验证结果**

- 未启用 `demo` profile 的目标模块编译成功。
- 建议生产发布流水线增加产物检查和 `/demo/**` 404 冒烟测试，防止后续误引入。

**涉及文件**

- 生产依赖入口：`backend/ruoyi-admin/pom.xml:73-77`
- 典型 Demo Controller：
  - `backend/ruoyi-modules/ruoyi-demo/src/main/java/org/dromara/demo/controller/MailSendController.java:20-66`
  - `backend/ruoyi-modules/ruoyi-demo/src/main/java/org/dromara/demo/controller/SmsController.java:22-79`

**审计时问题描述（整改前）**

生产应用直接依赖 `ruoyi-demo`。多个 Demo Controller 没有功能权限注解，可触发：

- 邮件发送
- 短信发送
- 短信黑名单修改
- Redis 操作
- 消息队列操作
- 分布式锁操作
- WebSocket 消息发布
- Excel 示例处理

**影响**

- 邮件、短信通道滥用
- 第三方服务费用损失
- Redis、队列和锁资源消耗
- 业务消息注入
- 生产环境暴露原本仅供开发演示的高权限能力

**整改建议**

- 从生产 profile 和生产构建中完全移除 `ruoyi-demo`
- 不得仅通过隐藏前端菜单解决
- 演示模块应发布为独立开发发行包
- 如确需保留，必须同时配置：非生产环境条件、管理员权限、强限流、网络访问限制、完整审计日志

**验收标准**

- [x] 默认生产构建不再依赖 `ruoyi-demo`
- [x] 默认构建不注册 `/demo/**` Controller
- [x] CI 增加检查，禁止生产依赖重新引入 Demo 模块
- [x] CI/单测扫描非 demo 模块源码，禁止出现 `/demo` 映射或 `org.dromara.demo` 包（2026-08-13）
- [ ] 生产部署对 `/demo/**` 完成 404 冒烟（待运维在真实入口验证）

---

### BE-04 短信和邮箱验证码接口可被批量滥用

| 项目 | 内容 |
|---|---|
| 风险等级 | High |
| 整改优先级 | P1 |


**整改状态（2026-08-05）**：✅ 后端修复完成

**已实施修复**

- 短信和邮件发送接口由 GET 改为 POST，避免浏览器预取或缓存触发发送。
- 对目标、来源 IP 和租户实施 Redis 多维发送限流。
- 仅向数据库中已绑定的手机号或邮箱发送；目标不存在时返回通用成功，降低账号枚举风险。
- 短信或邮件实际发送成功后才写入验证码缓存。
- 对外统一供应商失败信息，不暴露短信供应商原始错误。

**后续建议**

- 将限流命中、批量探测和供应商异常接入安全告警平台，并结合生产容量调整阈值。

**涉及文件**

- `backend/ruoyi-admin/src/main/java/org/dromara/web/controller/CaptchaController.java:54-106`

**审计时问题描述（整改前）**

验证码限流仅以手机号或邮箱作为限流键。攻击者可不断切换目标地址绕过限制。

此外，发送动作使用 GET 请求，不符合无副作用请求语义，容易受到预取、缓存、重复请求和自动化工具影响。

**影响**

- 短信或邮件轰炸
- 验证码服务费用损失
- 服务商封禁
- 邮件域名信誉下降
- Redis 中生成大量验证码记录
- 利用系统骚扰第三方

**整改建议**

- 改为 POST
- 同时实施目标、IP、设备、租户、网段、全局预算限流
- 增加小时和每日发送上限
- 达到风险阈值后增加行为验证码
- 对异常 IP、短时间大量不同目标和服务商失败率建立告警
- 不向前端返回第三方服务商的原始错误对象或敏感错误信息

**验收标准**

- [x] 同一 IP 轮换手机号不能无限发送
- [x] 目标、来源 IP 和租户均有发送预算
- [x] 达到阈值后请求被拒绝并产生安全告警（拒绝 + `verification_send_rate_limited` 事件/告警日志已落地；告警平台对接为运维动作）
- [x] GET 请求不能触发短信或邮件发送

---

### BE-05 生产监控凭据硬编码在 Git 跟踪文件中

| 项目 | 内容 |
|---|---|
| 风险等级 | High |
| 整改优先级 | P0 |


**整改状态（2026-08-05）**：🔶 代码与配置修复完成，历史凭据轮换待运维执行

**已实施修复**

- 删除 Maven local/dev/prod profile 中硬编码的监控账号密码。
- 管理端、SnailJob 和 Monitor Admin 配置统一改为读取 `MONITOR_USERNAME`、`MONITOR_PASSWORD`。
- `MONITOR_PASSWORD` 不提供固定默认值。

**必须执行的运维动作**

- 立即轮换所有曾出现在仓库、构建日志、镜像或部署文件中的监控真实凭据。
- 限制监控入口网络访问范围，并验证旧凭据无法继续登录。

**涉及文件**

- `backend/pom.xml:90-96`
- `backend/ruoyi-extend/ruoyi-monitor-admin/src/main/resources/application.yml:12-17`
- `backend/ruoyi-admin/src/main/resources/application-prod.yml:4-15`

**审计时问题描述（整改前）**

生产 Maven profile 包含固定监控用户名和密码，并可能通过资源过滤进入最终配置。

由于原值已经出现在受 Git 跟踪的文件中，应将该凭据视为已经泄露。

**影响**

攻击者获得代码、构建产物、备份或 Git 历史后，可能登录生产监控后台，获取：

- 应用状态
- 实例信息
- 环境和配置元数据
- 日志或运行指标
- 进一步攻击系统所需的信息

**整改建议**

- 立即轮换凭据
- 从 Maven 配置删除秘密值
- 使用 Secret Manager、环境变量或容器 Secret
- 生产环境秘密缺失时启动失败
- 监控入口配置网络白名单、MFA 或统一身份认证
- 检查 Git 历史、构建产物和日志中的泄漏痕迹

**验收标准**

- [x] 当前受跟踪配置中已移除硬编码监控凭据
- [ ] 使用旧凭据无法登录（待运维轮换后验证）
- [x] 缺少生产密码时不再回退到固定默认密码
- [x] 生产 profile 下监控密码、SnailJob Token、主库/Redis 密码为空，或使用开发 JWT 默认值时启动失败（2026-08-13）
- [ ] 监控入口不能从不可信网络直接访问（待部署环境验证）

---

### BE-06 工作区存在基础设施凭据

| 项目 | 内容 |
|---|---|
| 风险等级 | High |
| 整改优先级 | P0/P1 |


**整改状态（2026-08-05）**：🔶 仓库配置修复完成，历史凭据轮换待运维执行

**已实施修复**

- `.env.example` 改为占位值，Compose 中 MinIO Root 用户名和密码改为必填环境变量。
- 新增 `backend/.dockerignore`，避免 `.env` 等敏感文件进入镜像构建上下文。
- 保留用户实际 `.env`，未擅自覆盖或删除本地部署配置。

**必须执行的运维动作**

- 轮换历史 MinIO、KMS、MySQL、Redis 及其他真实凭据，并检查 Git 历史、镜像层、CI 日志和制品缓存。
- 建议在 CI 增加秘密扫描阻断；删除当前文件中的明文值不能使旧凭据自动失效。

**涉及文件**

- `backend/docker/minio-sse/.env:3-5`
- `backend/docker/rpm-stack/.env:2-12`

**审计时问题描述（整改前）**

文件包含 MinIO/KMS、MySQL 和 Redis 等基础设施凭据。虽然当前未被 Git 跟踪，并受到 `.gitignore` 保护，但仍可能通过以下途径泄漏：

- 开发机备份
- 压缩包
- 构建上下文
- Docker 镜像层
- 聊天或工单附件
- 恶意软件或本地低权限用户

**整改建议**

- 轮换所有相关凭据
- 仓库只保留 `.env.example`
- 实际值通过 Secret Manager 或容器 Secret 注入
- 检查 Dockerfile，确保 `.env` 不进入镜像层
- 在 CI 和开发提交阶段运行秘密扫描

**验收标准**

- [ ] 相关基础设施凭据已全部轮换（待运维执行）
- [x] 本轮涉及的示例和 Compose 配置已改为占位值或必填环境变量
- [x] 已新增 `backend/.dockerignore` 排除 `.env`
- [x] CI 秘密扫描对新增泄漏可阻断（2026-08-12 新增 Gitleaks 工作树扫描，命中即失败阻断；历史凭据轮换后可扩展为增量提交扫描）

---

### BE-07 短信和邮箱登录验证码可重复使用

| 项目 | 内容 |
|---|---|
| 风险等级 | Medium-High |
| 整改优先级 | P1 |


**整改状态（2026-08-05）**：✅ 后端修复完成

**已实施修复**

- 新增统一 `VerificationCodeService`，验证码绑定租户、客户端、用途、渠道和目标摘要。
- 登录用途与密码重置用途隔离，禁止跨用途复用。
- 验证成功时使用 Redis `compareAndSet(expected, null)` 原子消费验证码。
- 并发请求只有一个请求可以成功消费相同验证码。

**验证结果**

- Redis CAS 调用已通过完整目标编译验证。

**涉及文件**

- `backend/ruoyi-admin/src/main/java/org/dromara/web/service/impl/SmsAuthStrategy.java:81-87`
- `backend/ruoyi-admin/src/main/java/org/dromara/web/service/impl/EmailAuthStrategy.java:81-87`

**审计时问题描述（整改前）**

验证码校验成功后没有删除 Redis 中的验证码，同一个验证码在过期前可以重复使用。

**整改建议**

- 使用 Redis `GETDEL` 或 Lua 脚本进行原子消费
- 验证码键绑定租户、用户、目标、用途和客户端 ID
- 限制验证失败次数
- 验证成功或失败达到阈值后立即删除验证码

**验收标准**

- [x] 验证码第一次成功后第二次使用必然失败
- [x] 并发提交同一验证码时只有一个请求可以成功

---

### BE-08 OSS 内容签名存在公开固定兜底密钥

| 项目 | 内容 |
|---|---|
| 风险等级 | Medium |
| 整改优先级 | P1 |


**整改状态（2026-08-05）**：✅ 代码修复完成，生产密钥待部署配置

**已实施修复**

- 删除公开固定兜底密钥，不再复用 JWT 密钥。
- 使用专用 `OSS_CONTENT_SIGN_SECRET`；浏览器代理启用时启动校验密钥至少 32 字节。
- 签名默认有效期 600 秒，服务端强制上限 900 秒。
- 签名比较改为常量时间比较。
- 不再信任请求中的 `Host` 或 `X-Forwarded-Host`；未配置基础 URL 时返回相对路径。

**部署要求**

- 生产环境必须设置高熵 `OSS_CONTENT_SIGN_SECRET`；`OSS_CONTENT_URL_TTL_SECONDS` 可选，但超过 900 秒会被服务端限制。

**涉及文件**

- `backend/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/OssContentAccessService.java:23-74`

**审计时问题描述（整改前）**

当专用 OSS 签名密钥和 JWT 密钥都缺失时，系统使用代码中公开的固定字符串作为签名密钥，且默认签名有效期长达 24 小时。

**影响**

在系统使用兜底值的环境中，攻击者可以自行生成合法签名，尝试访问可枚举的 OSS 对象。

**整改建议**

- 删除固定兜底值
- 密钥缺失时启动失败
- 使用独立、随机、至少 32 字节的密钥
- 不复用 JWT 密钥
- 将默认有效期缩短至 5～15 分钟
- 使用常量时间比较签名
- 将租户、用户和访问用途纳入签名

**验收标准**

- [x] 浏览器代理启用且缺少合格 OSS 签名密钥时应用启动失败
- [x] 默认签名有效期不超过 15 分钟
- [x] 已删除公开固定兜底密钥

---

### BE-09 通用 OSS 上传校验不足

| 项目 | 内容 |
|---|---|
| 风险等级 | Medium |
| 整改优先级 | P1 |


**整改状态（2026-08-05）**：✅ 后端修复完成并通过自动化测试

**已实施修复**

- 通用上传最大 50 MB，实施扩展名白名单、服务端 MIME 判定和文件头魔数校验。
- 默认拒绝 SVG、HTML、JavaScript 和可执行类型。
- 文本文件执行全量流式主动内容扫描，并处理跨缓冲区的脚本、事件属性和危险协议。
- OpenXML 文件检查 ZIP 结构、内容类型、主文档部件、宏、VBA、ActiveX、嵌入对象、条目数量和元数据大小。
- OSS 上传使用服务端验证后的后缀和 Content-Type。

**验证结果**

- 自动化覆盖伪造 PNG、512 字节后脚本、伪装 DOCX、合法最小 DOCX、SVG/HTML 扩展名拒绝等场景。

**涉及文件**

- `backend/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysOssServiceImpl.java:535-581`
- `backend/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/controller/system/SysOssController.java:65-79`

**审计时问题描述（整改前）**

上传逻辑信任客户端后缀和 `Content-Type`，未进行魔数检测，也缺少业务级文件大小限制。使用 `file.getBytes()` 会将完整文件读入 JVM 堆。

**风险**

- 伪装文件上传
- SVG/HTML 存储型 XSS
- 恶意可执行文件托管
- 大文件导致内存压力
- 压缩炸弹和恶意文档
- 对象存储被滥用

**整改建议**

- 使用流式上传
- 限制单文件和用户每日上传大小
- 检查文件魔数和实际 MIME
- 高风险类型默认拒绝
- 图片安全重编码
- 用户文件使用独立域名，避免继承主站 Cookie
- 接入病毒扫描和异步内容审核

**验收标准**

- [x] 伪造扩展名和 MIME 的文件不能上传
- [x] 超大文件被拒绝
- [x] 高风险类型（如 SVG/HTML/可执行文件）默认拒绝

---

### BE-10 头像上传仅检查扩展名

| 项目 | 内容 |
|---|---|
| 风险等级 | Medium |
| 整改优先级 | P1 |


**整改状态（2026-08-05）**：✅ 后端修复完成并通过自动化测试

**已实施修复**

- 头像最大 5 MB，仅接受 JPEG、PNG。
- 使用 ImageIO 实际解码并验证图片尺寸，最大边长 4096、最大 1600 万像素。
- 上传前安全重编码，移除元数据和非必要主动内容。

**验证结果**

- 自动化测试确认有效 PNG 可以重编码，伪造图片、SVG、HTML 和非法内容会被拒绝。

**涉及文件**

- `backend/ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/controller/system/SysProfileController.java:114-142`

**整改建议**

- 实际解码图片
- 限制文件大小、宽高、像素数和动图帧数
- 重编码为 JPEG、PNG 或 WebP
- 移除 EXIF 等元数据
- 拒绝 SVG 和无法正常解码的文件

**验收标准**

- [x] 超大图片、超高分辨率图片和恶意 SVG 被拒绝
- [x] 上传后内容为安全重编码结果，不含可执行主动内容

---

### BE-11 XSS 过滤机制覆盖和处理方式不足

| 项目 | 内容 |
|---|---|
| 风险等级 | Medium / 条件性风险 |
| 整改优先级 | P2 |


**整改状态（2026-08-05）**：✅ 后端修复完成并通过自动化测试

**已实施修复**

- XSS Filter 不再跳过 GET、DELETE 请求。
- 不再对完整 JSON Body 执行全局字符串清洗，避免破坏 JSON 结构。
- 引入 OWASP Java HTML Sanitizer，对公告新增和更新内容实施富文本白名单清洗。
- 仅允许受控标签、属性以及 `https`、`mailto` URL 协议；拒绝脚本、事件属性、SVG、样式和危险 URL。
- `xss.excludeUrls` 已改为空列表，公告接口不再绕过 XSS Filter。

**验证结果**

- 自动化测试确认脚本、事件属性和 HTTP URL 被移除，HTTPS URL 可按白名单保留。

**涉及文件**

- `backend/ruoyi-common/ruoyi-common-web/src/main/java/org/dromara/common/web/filter/XssFilter.java:45-52`
- `backend/ruoyi-common/ruoyi-common-web/src/main/java/org/dromara/common/web/filter/XssHttpServletRequestWrapper.java:35-98`
- `backend/ruoyi-admin/src/main/resources/application.yml:214-220`

**审计时问题描述（整改前）**

- GET 和 DELETE 请求不经过过滤
- 公告富文本接口被排除
- Hutool 清标签方法不等同于严格富文本白名单
- 直接处理完整 JSON 字符串可能破坏正常数据，也无法可靠覆盖所有 XSS 场景

**整改建议**

- 普通文本依靠输入校验和上下文输出编码
- 富文本使用 OWASP Java HTML Sanitizer 等白名单方案
- 明确允许的标签、属性和 URL 协议
- 不对完整 JSON 原文做全局字符串清洗
- 前后端分别实施消毒，不能只依赖其中一端

**验收标准**

- [x] 恶意 HTML、SVG 和富文本 payload 无法执行脚本
- [x] 富文本白名单对标签、属性和协议有明确约束

---

### BE-12 CORS 默认配置过于开放

| 项目 | 内容 |
|---|---|
| 风险等级 | Medium |
| 整改优先级 | P2 |


**整改状态（2026-08-05）**：✅ 代码修复完成，生产来源白名单待部署配置

**已实施修复**

- 默认允许来源为空，即未配置时拒绝跨域请求。
- 丢弃 `*` 来源配置，并保留凭据模式下的明确来源白名单。
- 允许方法收敛为 GET、POST、PUT、DELETE、OPTIONS。
- 请求头收敛为 Authorization、Content-Type、Accept、X-Requested-With、clientid、encrypt-key、tenant-id。
- 生产环境通过 `CORS_ALLOWED_ORIGINS` 配置真实前端来源。
- 2026-08-13：CORS 仅接受精确 http(s) Origin（`addAllowedOrigin`）；配置 `*` 或通配模式时启动失败；增加 CORS 响应头单测。

**部署要求**

- 部署前设置 `CORS_ALLOWED_ORIGINS` 并验证未授权来源无法携带凭据访问；不得使用 `*`。

**涉及文件**

- `backend/ruoyi-common/ruoyi-common-web/src/main/java/org/dromara/common/web/config/ResourcesConfig.java:31-80`

**审计时问题描述（整改前）**

默认配置允许通配来源、携带凭据、所有请求头、所有方法和全路径。

虽然当前生产 profile 已覆盖为具体域名，但系统安全性不应依赖环境配置恰好正确。

**整改建议**

- 默认拒绝跨域
- 生产环境缺少白名单时启动失败
- 按业务接口限制 Method 和 Header
- 仅允许精确域名和受控子域
- 增加自动化测试验证最终生效的 CORS 响应头

**验收标准**

- [x] CORS 不允许未授权来源携带凭据访问
- [x] 缺少生产白名单时默认拒绝跨域，不回退到 `*`
- [x] 配置 `*` 或通配来源时启动失败（空列表仍允许同源 `/prod-api` 部署）
- [x] 自动化测试验证未授权 Origin 不会得到 `Access-Control-Allow-Origin`

---

### 后端整改联动与部署要求

#### 前端接口联动

- 短信验证码接口改为 `POST /resource/sms/code`，主要参数为 `phonenumber`、`tenantId`、`clientId`、`purpose`。
- 邮件验证码接口改为 `POST /resource/email/code`，主要参数为 `email`、`tenantId`、`clientId`、`purpose`。
- 发送密码重置验证码时必须使用 `purpose=reset-password`。
- 忘记密码请求必须包含 `clientId`、`verificationTarget`、`verificationType`、`verificationCode`；其中 `verificationType` 仅允许 `sms` 或 `email`。

#### 生产环境变量

| 环境变量 | 要求 |
|---|---|
| `MONITOR_USERNAME` | 监控账号；建议生产环境显式设置 |
| `MONITOR_PASSWORD` | 必须使用独立高强度密码，不提供固定默认值 |
| `MINIO_ROOT_USER` | 必填，不得使用示例值 |
| `MINIO_ROOT_PASSWORD` | 必填，使用高强度随机值 |
| `MINIO_KMS_SECRET_KEY` | 按部署方案配置并妥善保管 |
| `OSS_CONTENT_SIGN_SECRET` | 浏览器代理启用时必填，至少 32 字节高熵随机值 |
| `OSS_CONTENT_URL_TTL_SECONDS` | 可选，默认 600 秒，服务端上限 900 秒 |
| `CORS_ALLOWED_ORIGINS` | 生产前端真实来源白名单，不允许使用 `*` |
| `AUTH_COOKIE_SECURE` | 生产 HTTPS 必须设置为 `true`；仅本地 HTTP 开发环境允许关闭 |
| `SECURITY_TRUSTED_ORIGINS` | 仅跨域 Cookie SPA 场景配置完整 Origin，逗号分隔，禁止 `*`；同源可留空 |
| `WEBSOCKET_ALLOWED_ORIGINS` | 跨域 WebSocket 的精确 Origin 白名单，禁止 `*`；同源部署可留空 |
| `VITE_APP_TRUSTED_EXTERNAL_HOSTS` | 前端构建变量，逗号分隔 HTTPS 外链/iframe 主机白名单；默认空列表拒绝外部主机 |

#### 凭据轮换

> 删除当前仓库中的明文配置不能使历史凭据失效。必须轮换曾出现在 Git 历史、镜像、构建日志、CI 制品或部署文件中的监控、MinIO/KMS、MySQL、Redis 等真实凭据。

---

## 6. 前端漏洞及高危问题

> **本轮整改状态（2026-08-12）：** FE-01～FE-08 已完成代码整改与定向复测。浏览器端认证已迁移到同源 HttpOnly Cookie，会话 Token 不再进入 Web Storage、iframe URL、WebSocket URL 或 SSE 请求头；安全 URL、iframe、外链和登录回跳策略已统一收口。生产环境仍需完成 HTTPS、Cookie、CORS/Origin 白名单和历史 Token 日志清理验证。

### FE-01 Bearer Token 长期存储在 localStorage

| 项目 | 内容 |
|---|---|
| 风险等级 | High |
| 整改优先级 | P1 |
| 整改状态 | ✅ 代码已完成并通过定向复测（2026-08-12）；生产 Cookie/TLS 待部署验证 |

**涉及文件**

- `plus-ui-ts/src/utils/auth.ts`
- `plus-ui-ts/src/store/modules/user.ts`
- `plus-ui-ts/src/utils/request.ts`
- `plus-ui-ts/src/api/login.ts`
- `backend/ruoyi-admin/src/main/java/org/dromara/web/controller/AuthController.java`
- `backend/ruoyi-common/ruoyi-common-satoken/src/main/resources/common-satoken.yml`

**问题描述**

原实现将长期 Bearer Token 保存在 `localStorage`，同源 XSS、恶意扩展或被攻陷的第三方脚本可读取并外传 Token。

**已实施整改**

- Web SPA 改用同源 HttpOnly Cookie 会话，前端 JavaScript 不再持久化、读取或注入 access token。
- 登录请求通过 `X-Session-Mode: cookie` 明确选择 Cookie 会话；Cookie 模式的登录响应不再返回 access token 或 refresh token。
- Cookie 设置为 `HttpOnly`、`SameSite=Lax`、`Path=/` 和会话级 Cookie；生产默认 `Secure=true`。
- Axios 开启 `withCredentials`；前端只保留内存认证状态，并在启动时清理旧版 `localStorage.Admin-Token` 和 `sessionStorage.Admin-Token`。
- 后端继续支持 Authorization Bearer Header，供移动端和第三方 API 客户端使用，不要求其迁移到浏览器 Cookie 模式。
- Cookie 认证的状态变更请求增加 Origin/Referer 校验，登录入口也纳入 Login CSRF 防护。

**验收标准**

- [x] `localStorage`、`sessionStorage` 和 IndexedDB 中不存在 Web 端长期认证 Token
- [x] 前端 JavaScript 无法读取 HttpOnly 会话 Token
- [x] Cookie 认证的状态变更请求执行 Origin/Referer 校验
- [ ] 生产环境已在全链路 HTTPS 下验证 `AUTH_COOKIE_SECURE=true`、登录、刷新、注销和多标签页行为

---

### FE-02 用户原始密码明文存储在 sessionStorage

| 项目 | 内容 |
|---|---|
| 风险等级 | High |
| 整改优先级 | P0/P1 |
| 整改状态 | ✅ 已完成并通过定向扫描（2026-08-12） |

**涉及文件**

- `plus-ui-ts/src/views/login.vue`

**问题描述**

原“记住我”逻辑将用户原始密码写入 `sessionStorage`。密码在会话期间可被任意同源脚本读取，并可能因跨站复用产生超出本系统的影响。

**已实施整改**

- 删除密码保存与读取回填逻辑，仅主动清理旧版 `sessionStorage.password`。
- 登录表单保留标准 `autocomplete="username"` 和 `autocomplete="current-password"`，交由浏览器密码管理器处理。

**验收标准**

- [x] 登录前后浏览器存储中均不存在用户原始密码
- [x] 刷新页面不通过 JavaScript 自动回填已持久化密码
- [x] 定向代码扫描未发现密码写入浏览器存储的调用

---

### FE-03 Token 被拼入 iframe URL

| 项目 | 内容 |
|---|---|
| 风险等级 | High |
| 整改优先级 | P0 |
| 整改状态 | ✅ 代码已完成并通过定向扫描（2026-08-12）；历史日志清理待运维闭环 |

**涉及文件**

- `plus-ui-ts/src/components/Process/flowChart.vue`
- `plus-ui-ts/src/views/workflow/processDefinition/design.vue`

**风险**

Token 进入 URL 后可能被浏览器历史、Nginx/网关/APM 访问日志、错误报告、Referer、截图和运维记录持久化。

**已实施整改**

- Warm Flow iframe URL 不再附加 Token 或 clientid。
- 同源 iframe 依赖 HttpOnly Cookie 完成认证，前端脚本无法读取或复制会话 Token。
- iframe 增加最小化 `sandbox` 和 `referrerpolicy="strict-origin-when-cross-origin"`。

**验收标准**

- [x] iframe URL 中不存在 Token 或 clientid
- [x] iframe 使用同源 HttpOnly Cookie，不由 JavaScript 注入认证凭据
- [ ] 已清理并核查整改前浏览器历史、Nginx、网关、WAF 和 APM 中可能留存的 Token

---

### FE-04 Token 被拼入 WebSocket 握手 URL

| 项目 | 内容 |
|---|---|
| 风险等级 | High |
| 整改优先级 | P0 |
| 整改状态 | ✅ 已采用 HttpOnly Cookie + 精确 Origin 校验完成整改（2026-08-12） |

**涉及文件**

- `plus-ui-ts/src/utils/websocket.ts`
- `backend/ruoyi-common/ruoyi-common-websocket/src/main/java/org/dromara/common/websocket/config/WebSocketConfig.java`
- WebSocket 握手拦截器及 `application.yml` 配置

**风险**

WebSocket URL 通常会被代理、网关、服务端、APM 和网络诊断组件记录。长期 Token 一旦进入握手 URL，应按可能已经泄漏处理。

**已实施整改**

- WebSocket URL 不再携带 Token 或 clientid，浏览器同源连接使用 HttpOnly Cookie 认证。
- 后端仍允许非浏览器客户端通过 Bearer Header 认证。
- 握手身份从服务端会话 Token extra 中取得 clientid，不再信任 URL/Header 中重复传入的 clientid。
- WebSocket Origin 使用精确白名单；空白名单采用 Spring 默认同源策略，显式配置 `*` 会在启动阶段失败。
- 本轮未采用一次性 WebSocket Ticket；当前方案以同源 HttpOnly Cookie 和严格 Origin 校验消除 URL Token 暴露风险。

**验收标准**

- [x] WebSocket URL 中不存在 Token 或 clientid
- [x] WebSocket 握手执行同源或精确 Origin 白名单校验
- [x] 通配 Origin `*` 被禁止
- [ ] 跨域部署时已使用 `WEBSOCKET_ALLOWED_ORIGINS` 配置并验证每个可信 Origin

---

### FE-05 CSP 允许不安全脚本执行

| 项目 | 内容 |
|---|---|
| 风险等级 | Medium |
| 整改优先级 | P2 |
| 整改状态 | ✅ 已移除 `unsafe-eval` 与字符串 timer（2026-08-12）；`unsafe-inline`/nonce 属后续纵深加固 |

**涉及文件**

- `backend/docker/rpm-stack/nginx.conf`
- `backend/script/docker/nginx/conf/nginx.conf`
- `plus-ui-ts/src/layout/components/Settings/index.vue`

**已实施整改**

- 两份 Nginx CSP 的 `script-src` 已移除 `'unsafe-eval'`。
- 字符串形式的 `setTimeout` 已替换为函数回调。
- 当前 CSP 仍保留 `'unsafe-inline'`；建议后续通过 Report-Only 观测后迁移到 nonce/hash 策略。

**验收标准**

- [x] CSP 不再依赖 `unsafe-eval`
- [x] 字符串形式的 `setTimeout` / `setInterval` 已消除
- [ ] CSP 已完成 nonce/hash 化并移除 `unsafe-inline`

---

### FE-06 动态 iframe 缺少协议、来源白名单和 sandbox

| 项目 | 内容 |
|---|---|
| 风险等级 | Medium-Low |
| 整改优先级 | P2 |
| 整改状态 | ✅ 已完成并通过 URL 安全测试（2026-08-12） |

**涉及文件**

- `plus-ui-ts/src/utils/securityUrl.ts`
- `plus-ui-ts/src/components/iFrame/index.vue`
- `plus-ui-ts/src/layout/components/InnerLink/index.vue`
- Warm Flow iframe 组件

**已实施整改**

- 统一使用 `new URL()` 解析 iframe 地址，站内路径允许加载；外部地址仅允许 HTTPS。
- 外部主机必须命中 `VITE_APP_TRUSTED_EXTERNAL_HOSTS` 显式白名单，默认空列表即默认拒绝外部主机。
- 拒绝 `javascript:`、`data:`、`file:`、协议相对 URL、URL 凭据、控制字符和编码绕过。
- iframe 增加 `sandbox` 和 `referrerpolicy`，按当前业务所需能力最小化授权。

**验收标准**

- [x] iframe 使用来源白名单和 sandbox/referrer policy
- [x] 非白名单外部域名和非 HTTPS 地址无法加载
- [ ] 生产构建已配置并核验所需的 `VITE_APP_TRUSTED_EXTERNAL_HOSTS`

---

### FE-07 外部菜单 URL 校验不严格

| 项目 | 内容 |
|---|---|
| 风险等级 | Low-Medium |
| 整改优先级 | P2 |
| 整改状态 | ✅ 已完成并通过 URL 安全测试（2026-08-12）；生产白名单待配置 |

**涉及文件**

- `plus-ui-ts/src/utils/securityUrl.ts`
- `plus-ui-ts/src/layout/components/Sidebar/Link.vue`
- 其他外链和内链入口组件

**已实施整改**

- 外链统一进行严格 URL 解析，仅允许 HTTPS、无 URL 凭据且命中显式主机白名单的地址。
- 默认白名单为空，除当前同主机 HTTPS 地址外，外部主机默认拒绝。
- 新窗口统一使用 `noopener,noreferrer`，阻断 `window.opener` 和 Referer 泄漏。
- 拒绝协议相对 URL、编码绕过、主机后缀欺骗和未显式允许的子域。

**验收标准**

- [x] 外链只允许 HTTPS 和受信域名
- [x] 新窗口显式设置 `noopener,noreferrer`
- [x] `javascript:`、`data:`、协议相对 URL、凭据和主机绕过均被拒绝
- [ ] 生产构建已配置并核验所需的 `VITE_APP_TRUSTED_EXTERNAL_HOSTS`

---

### FE-08 登录 redirect 缺少站内白名单

| 项目 | 内容 |
|---|---|
| 风险等级 | Low |
| 整改优先级 | P3 |
| 整改状态 | ✅ 已完成并通过 30 项 URL 安全测试（2026-08-12） |

**涉及文件**

- `plus-ui-ts/src/utils/securityUrl.ts`
- `plus-ui-ts/src/views/login.vue`

**已实施整改**

- 登录回跳参数统一规范化为同源站内路径。
- 拒绝绝对 URL、协议相对 URL、反斜杠、控制字符、URL 凭据和多重编码绕过；异常输入回退到首页。
- URL 单元测试覆盖绝对 URL、协议相对地址、编码绕过、凭据、子域和主机后缀绕过等 30 个用例。

**验收标准**

- [x] 登录 redirect 只能跳转同源站内路径
- [x] 绝对 URL、双斜杠、反斜杠和编码绕过均无效
- [x] URL 安全测试 30 项全部通过

---

## 7. 部署与基础设施安全问题

### INF-01 默认 Nginx 仅监听 HTTP

| 项目 | 内容 |
|---|---|
| 风险等级 | 条件性 Medium；无上游 TLS 时应提升为 High |
| 整改优先级 | P1/P2 |
| 整改状态 | ✅ 代码侧已完成（2026-08-05）；生产需挂载证书并启用 `nginx.ssl.conf`，或确认上游 TLS 终止 |

**涉及文件**

- `backend/docker/rpm-stack/nginx.conf`（默认 HTTP + `X-Forwarded-Proto` / WebSocket 升级）
- `backend/docker/rpm-stack/nginx.ssl.conf`（本机 TLS 终止：80→308→443，HSTS，WSS）
- `backend/docker/rpm-stack/docker-compose.yml` / `Dockerfile.web` / `cert/README.md`
- `backend/script/docker/nginx/conf/nginx.conf`（官方栈 HTTPS 启用步骤与转发头）
- `backend/docs/rpm_docker_stack_guide.md`（启用说明）

**风险说明**

静态配置默认仅监听 80 端口，无法确认实际生产环境前方是否有 CDN、负载均衡或网关完成 HTTPS 终止。

如果不存在可信的 HTTPS 终止，则：

- 登录密码可能明文传输
- Bearer Token 可能明文传输
- API 响应可能被窃听和篡改
- WebSocket 连接可能被劫持

**已落地整改**

- 提供可切换的 `nginx.ssl.conf`：HTTP 仅 308 跳转，TLS1.2/1.3，HSTS，`X-Forwarded-Proto=https`
- 默认 `nginx.conf` 正确传递 `$forwarded_proto`，CSP `connect-src` 允许 `ws:`/`wss:`
- Compose / Dockerfile 预留 443 与证书目录；私钥已加入 `.gitignore`
- Vite 开发服务器默认绑定 `127.0.0.1`（局域网联调设 `VITE_DEV_HOST=0.0.0.0`）

**验收标准**

- [x] 仓库具备可启用的 HTTPS/WSS Nginx 配置与文档
- [ ] 生产环境确认存在可信 HTTPS 终止（本机证书或上游网关）
- [ ] WebSocket 使用 WSS
- [ ] 无明文传输认证凭据

---

## 8. 第三方依赖安全风险

> **整改状态（2026-08-13）：** 关键依赖已升级；生产依赖 `npm audit --omit=dev --audit-level=high`（官方 registry）= **0**；Spring Boot → **3.5.16**；Maven 传递树已用 OSV 扫描 CycloneDX SBOM，未豁免 Critical/High = 0。

### 8.1 前端依赖审计结果

**审计对象：** `plus-ui-ts/package.json`（仓库约定不提交 lock；以 `npm install` 解析）

**整改前（含开发/传递噪声）：** Critical 1 / High 47 / Moderate 48 / Low 13，合计 109

**整改后（生产依赖 high+）：** 0

#### 重点依赖

| 组件 | 原版本 | 现版本 | 状态 |
|---|---:|---:|---|
| Vitest | 3.2.4 | 3.2.7 | ✅ |
| Vite | 6.4.1 | 6.4.3 | ✅（含 GHSA-p9ff / GHSA-fx2h） |
| Axios | 1.13.1 | 1.19.0 | ✅（≥1.15.2 覆盖所列 GHSA） |
| js-cookie | 3.0.5 | （已移除，源码未使用） | ✅ |
| ECharts | 5.6.0 | 6.1.0 | ✅（`build:prod` 通过） |
| DOMPurify | 3.4.11 | 3.4.13 | ✅ |
| lodash / lodash-es / postcss | 传递旧版 | overrides → 4.18.1 / 8.5.25 | ✅ |

#### 相关公告编号

| 组件 | 公告 |
|---|---|
| Vitest | `GHSA-5xrq-8626-4rwp` |
| Vite | `GHSA-p9ff-h696-f583`、`GHSA-fx2h-pf6j-xcff` |
| Axios | `GHSA-43fc-jf86-j433`、`GHSA-pf86-5x62-jrwf`、`GHSA-6chq-wfr3-2hj9`、`GHSA-q8qp-cvcw-x6jj` |
| js-cookie | `GHSA-qjx8-664m-686j` |
| ECharts | `GHSA-fgmj-fm8m-jvvx` |
| DOMPurify | `GHSA-c2j3-45gr-mqc4` |

### 8.2 后端依赖风险

**主要版本声明：** `backend/pom.xml`

#### Spring Boot（已升级）

| 项目 | 内容 |
|---|---|
| 公告 | `GHSA-wwpq-f5c3-7hvx` / CVE-2026-40973 |
| 原版本 | 3.5.9 |
| 现版本 | **3.5.16**（3.5.x 最终 OSS 补丁）✅ |
| Spring Boot Admin | 3.5.5 → **3.5.10**（与 Boot 3.5 同代） |
| 依赖解析 | `mvn -Pprod -pl ruoyi-admin -am validate` BUILD SUCCESS；Enforcer 通过 |

3.5.x 已于 2026-06-30 OSS EOL，升级到 4.x 不在本轮范围，见豁免 EXM-005。

#### Fastjson 1.2.83

已从 `dependencyManagement` 删除。生产依赖树（`ruoyi-admin -Pprod`）中 **不存在** `com.alibaba:fastjson`。`maven-enforcer-plugin` 以 `bannedDependencies` 禁止传递再引入。JSON 统一走 Jackson（`ruoyi-common-json`）。

#### 本轮后端传递依赖升级（2026-08-13）

| 组件 | 原版本 | 现版本 |
|---|---|---|
| Netty BOM | 4.1.132.Final（Boot 3.5.14） | **4.1.136.Final** |
| Jackson BOM | 2.21.2 | **2.21.5** |
| BouncyCastle | 1.80 | **1.84** |
| warm-flow | 1.8.4 | **1.8.5** |
| commons-lang3 | 3.17.0 | **3.18.0** |
| POI | 5.3.0 | **5.4.1** |
| httpcore5 | 5.3.6 | **5.4.3** |
| postgresql JDBC | 42.7.10/42.7.11 | **42.7.12** |
| fory-core（Redis 直依，未使用） | 0.13.1 | **已删除** |

SnailJob 传递的 `fory-core` 0.13.0 见豁免 EXM-001。

### 8.3 CI 与工具

**已增强：** `.github/workflows/security-dependency-scan.yml`

- 后端 OWASP dependency-check（CVSS≥9 阻断；GitHub secret `NVD_API_KEY` 可选）
- Spring Boot ≥3.5.16 地板断言
- Maven Enforcer：Java 21、Maven ≥3.8、禁止 `com.alibaba:fastjson`
- 前端 Vite/Vitest/Axios/ECharts/DOMPurify 地板断言 + 禁止重新引入 `js-cookie`
- `npm audit --omit=dev --audit-level=high` 阻断
- 全量 audit JSON 作为 artifact 留存

**已补充（2026-08-12）：** CycloneDX SBOM（后端 `cyclonedx-maven-plugin:makeAggregateBom` + 前端 `cdxgen`，artifact 保留 90 天）、Gitleaks 工作树秘密扫描（`security-regression.yml`，命中即阻断）

**已补充（2026-08-13）：** OSV Scanner 扫描后端 SBOM + `sca_high_gate.py` 对未豁免 Critical/High 阻断；Trivy SBOM 扫描（CRITICAL,HIGH）；豁免到期见 `osv-scanner.toml` / `.trivyignore.yaml` / `backend/docs/security_exemption_ledger.md`

**仍建议补充：** SAST、DAST、授权渗透测试（超出依赖验收）

**建议阻断规则**

- 存在 Critical 生产依赖时禁止发布
- 存在可达 High 漏洞且无批准豁免时禁止发布
- 新增秘密泄漏时立即阻断
- 所有豁免必须记录负责人、原因和到期时间

---

## 9. 已确认的良好安全实践

项目中已经存在以下安全措施，应予以保留：

- 用户密码使用 BCrypt
- 存在登录失败计数、锁定和验证码机制
- 存在租户状态检查
- Sa-Token 提供全局认证及客户端 ID 约束
- 生产环境关闭 Swagger
- 生产 Actuator 仅暴露 `health` 和 `info`
- 生产 CORS 已覆盖为具体域名
- JWT/API 私钥支持环境变量注入
- RPM 上传存在项目访问权、后缀和 50MB 限制
- OSS 下载存在资源归属校验
- 文件预览中的 `v-html` 已通过 DOMPurify 消毒
- ZIP 解析具有单文件和累计大小限制
- XML 解析禁止 DOCTYPE 和外部实体
- LibreOffice 调用使用参数列表形式的 `ProcessBuilder`，未发现 Shell 拼接
- 未发现明确的用户输入直接拼接 SQL 路径
- 未发现通用 Java `ObjectInputStream/readObject` 入口

**文件预览相关安全实现参考**

- `plus-ui-ts/src/components/FilePreview/index.vue:38-39`
- `plus-ui-ts/src/utils/filePreview.ts:54-76`
- `plus-ui-ts/src/views/system/oss/filePreview.vue:94-106`

---

## 10. 分阶段整改计划

### 10.1 P0：立即止血（建议 24～72 小时内）

| 编号 | 整改项 | 负责方向 | 状态 |
|---|---|---|---|
| BE-01 | 关闭或重构忘记密码接口 | 后端、产品、测试 | ✅ 后端已完成 |
| BE-02 | 工作流接口增加功能权限和资源归属校验 | 后端、业务 | ✅ 已完成（2026-08-12 参与者只读规则经业务确认落地） |
| BE-03 | 生产构建移除 Demo 模块 | 后端、DevOps | ✅ 已完成（含 CI 依赖图门禁） |
| BE-05 | 轮换生产监控凭据 | DevOps、安全 | 🔶 代码已清理，凭据轮换待执行 |
| BE-06 | 轮换基础设施凭据 | DevOps、安全 | 🔶 配置已清理，凭据轮换待执行 |
| FE-02 | 删除明文密码浏览器存储 | 前端 | ✅ 已完成 |
| FE-03 | 移除 iframe URL 中的 Token | 前后端 | ✅ 已完成，历史日志待清理 |
| FE-04 | 移除 WebSocket URL 中的 Token | 前后端 | ✅ 已完成（HttpOnly Cookie + Origin 校验） |

### 10.2 P1：当前发布周期完成

| 整改项 | 状态 |
|---|---|
| 验证码多维限流 | ✅ 已完成 |
| 验证码原子消费 | ✅ 已完成 |
| 调整 Token 存储架构 | ✅ 代码已完成，生产 Cookie/TLS 待验证 |
| 删除 OSS 固定兜底密钥 | ✅ 已完成，生产密钥待配置 |
| 完善 OSS 和头像上传校验 | ✅ 已完成并通过测试 |
| 升级 Spring Boot、Vitest、Vite、Axios 等关键依赖 | ✅ 2026-08-05 |
| 确认生产环境 HTTPS/WSS | 🔶 配置已就绪，生产待启用证书/确认上游 TLS |

### 10.3 P2：近期安全加固

| 整改项 | 状态 |
|---|---|
| 收紧 CSP | 🔶 已移除 `unsafe-eval`；nonce/`unsafe-inline` 后续加固 |
| 将 CORS 改为默认拒绝 | ✅ 已完成，生产白名单待配置 |
| 重构后端 XSS 防护 | ✅ 已完成并通过测试 |
| 增加 iframe 和外部 URL 白名单 | ✅ 已完成，生产外链白名单待配置 |
| 增加安全日志和异常告警 | ✅ 2026-08-12（统一 `SecurityEventLogger`：`security_event`/`security_alert` 结构化日志，覆盖验证码限流与消费失败、密码重置拒绝、登录锁定、CSRF 拦截；接入告警平台为运维动作） |
| 将安全测试纳入发布流程 | ✅ 2026-08-12（`security-regression.yml`：PR/push 自动运行后端安全测试与前端 Vitest，失败阻断） |

### 10.4 P3：持续治理

| 整改项 | 状态 |
|---|---|
| 建立 SBOM | ✅ 2026-08-12（CI 每周生成后端 `cyclonedx-maven-plugin` 与前端 `cdxgen` CycloneDX SBOM 并保存 90 天产物） |
| 定期执行 SCA、SAST 和 DAST | 🔶 SCA 已由 Enforcer + OSV/Trivy SBOM 门禁 + dependency-check + npm audit 覆盖；SAST/DAST 待建设 |
| 定期开展授权渗透测试 | ⬜ |
| 建立秘密轮换和泄漏响应流程 | 🔶 CI 已阻断新增泄漏（Gitleaks）；轮换与响应流程待运维建立 |
| 建立安全豁免到期机制 | ✅ 2026-08-13（台账 + `osv-scanner.toml` `ignoreUntil` + `.trivyignore.yaml` `expired_at`；到期后门禁重新失败） |
| 对认证、工作流和文件上传增加持续安全回归测试 | ✅ 2026-08-12（上传/XSS + 认证 + 工作流越权 + CSRF + 安全事件告警，累计 51 项并纳入 CI） |

---

## 11. 安全复测验收清单

### 11.1 后端验收

> 标记说明：`[x]` 表示已通过代码审查、编译或自动化测试确认；`[ ]` 表示仍需业务、运维或部署环境闭环。

- [x] 不持有绑定邮箱、手机号或合法重置验证码时无法修改密码
- [x] 密码重置成功后旧 Token/Session 全部失效
- [x] 工作流实例查询和写操作均执行发起人或管理员归属校验
- [x] 修改流程 ID、业务 ID 不能绕过当前归属策略访问其他用户数据
- [x] 任务参与者访问非本人发起流程的授权边界已由业务确认
- [x] 默认生产构建不再引入 `ruoyi-demo`
- [x] 非 demo 模块源码与 CI 门禁确认不暴露 `/demo/**`（`assert_no_demo_mappings.py` + `ProdDemoMappingExclusionTest`）
- [ ] 生产部署对 `/demo/**` 完成 404 冒烟验证
- [ ] 旧监控凭据和旧基础设施凭据全部失效
- [x] 验证码成功使用后不能重复使用，并发消费只有一次成功
- [x] 轮换不同手机号或邮箱时仍受目标、IP 和租户预算限制
- [x] 浏览器代理启用时，OSS 缺少合格签名密钥会启动失败
- [x] 伪造扩展名和 MIME 的文件不能上传
- [x] 超大图片、超高分辨率图片和恶意 SVG 被拒绝
- [x] 公告富文本通过明确 HTML 白名单清洗
- [x] CORS 默认拒绝未授权来源携带凭据访问
- [x] 生产 profile 对空秘密、开发 JWT 默认值、CORS/Origin `*`、`AUTH_COOKIE_SECURE=false` 启动失败
- [x] 停用用户、管理员改密与忘记密码重置会使存量会话失效（按 `userType:userId` 踢出）
- [x] 不同客户端 ID 之间的 Token 交叉使用被拒绝
- [ ] 生产环境已配置并验证 `OSS_CONTENT_SIGN_SECRET`、`CORS_ALLOWED_ORIGINS` 等环境变量
- [x] Controller 高风险流程操作已统一接入操作日志，流程变量修改不保存请求数据（2026-08-12 起变量前后值由 `workflow_variable_updated` 安全事件补充记录）
- [ ] 生产环境日志保留、检索和告警验证（代码侧 `security_event`/`security_alert` 已就绪，待日志平台配置）
### 11.2 前端验收

- [x] 浏览器存储中不存在用户密码
- [x] `localStorage` 中不存在长期 Bearer Token
- [x] iframe URL 中不存在 Token
- [x] WebSocket URL 中不存在 Token
- [x] 外链只允许 HTTPS 和受信域名
- [x] 新窗口显式设置 `noopener,noreferrer`
- [x] iframe 使用来源白名单和最小化 sandbox
- [x] 登录 redirect 只能跳转站内路径
- [x] CSP 不再依赖 `unsafe-eval`
- [x] 恶意 HTML、SVG 和富文本 payload 无法执行脚本（后端既有 8 项上传/XSS 安全测试通过）
- [ ] 生产 HTTPS 下已验证 HttpOnly/Secure Cookie、登录、注销和多标签页行为
- [ ] 生产已配置并验证 `SECURITY_TRUSTED_ORIGINS`、`WEBSOCKET_ALLOWED_ORIGINS` 和 `VITE_APP_TRUSTED_EXTERNAL_HOSTS`
- [ ] 整改前浏览器历史、Nginx、网关、WAF 和 APM 中可能留存的 URL Token 已完成清理或失效处置

### 11.3 依赖验收

- [x] Spring Boot 升级至不低于 3.5.14 的兼容安全版本（**3.5.16**，3.5.x 最终 OSS 补丁）
- [x] Vitest 升级至不低于 3.2.6（3.2.7）
- [x] Vite、Axios、ECharts、DOMPurify 完成升级；js-cookie 已删除
- [x] 生产依赖 `npm audit --omit=dev --audit-level=high` 无 High+（2026-08-13 官方 registry 复测 = 0）
- [x] 完整 Maven 传递依赖树 SCA 无未豁免 Critical（2026-08-13：CycloneDX 聚合 SBOM + OSV Scanner，未豁免 Critical/High = 0；唯一 Critical 为 SnailJob 传递 Fory，见 EXM-001）
- [x] 所有历史 High 风险均完成修复或具有正式风险接受记录（见 `backend/docs/security_exemption_ledger.md`）
- [x] 生成 CycloneDX SBOM 并随发布产物保存（2026-08-12：CI 生成后端聚合 SBOM 与前端 SBOM，artifact 保留 90 天）

---

## 12. 建议增加的安全测试用例

### 12.1 认证测试

- 任意账号忘记密码测试
- 重置令牌重放测试
- 并发消费同一验证码
- 旧 Token 在改密后继续访问
- 禁用用户的存量 Token
- 不同客户端 ID 之间的 Token 交叉使用

### 12.2 越权测试

- 普通用户读取他人流程
- 修改他人流程变量
- 批量 ID 中混入无权限资源
- 同租户横向越权
- 跨租户越权
- 仅隐藏菜单但直接调用 API

### 12.3 文件安全测试

- `.jpg` 后缀的 HTML/SVG
- 超大文件
- 超大像素图片
- 多帧动图
- 压缩炸弹
- 双扩展名
- 客户端伪造 `Content-Type`
- 上传后通过主站域名执行主动内容

### 12.4 前端安全测试

- XSS 后读取 Token 和密码
- 菜单地址使用 `javascript:`、`data:` 和协议相对 URL
- iframe 指向非白名单域名
- 登录 redirect 使用绝对 URL、双斜杠和编码绕过
- 检查浏览器历史、Nginx 日志和 APM 中是否出现 Token

### 12.5 本轮已新增并执行的后端安全测试

新增测试文件：

- `backend/ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/support/NoticeContentSanitizerTest.java`
- `backend/ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/support/oss/SecureUploadServiceTest.java`

已覆盖：

- 公告脚本和事件属性移除
- HTTP URL 移除、HTTPS URL 白名单保留
- 伪造 PNG 拒绝
- 文件前 512 字节之后的脚本内容拒绝
- 普通 ZIP 伪装 DOCX 拒绝
- 最小合法 DOCX 包通过
- SVG/HTML 扩展名拒绝
- 有效 PNG 头像安全重编码

执行结果：`Tests run: 8, Failures: 0, Errors: 0, Skipped: 0`，Maven `BUILD SUCCESS`。

~~仍建议补充：密码重置、验证码并发消费、工作流同租户/跨租户越权和批量 ID 越权测试。~~（已于 2026-08-12 补齐，见 12.7）

### 12.7 第二阶段安全回归测试与告警落地（2026-08-12）

**新增统一安全事件组件**

- `backend/ruoyi-common/ruoyi-common-security/src/main/java/org/dromara/common/security/event/SecurityEventLogger.java`
- 覆盖事件：验证码发送限流命中（`verification_send_rate_limited`）、验证码消费失败（`verification_consume_failed`）、密码重置拒绝（`password_reset_rejected`）、登录锁定（`login_locked`）、CSRF 来源拦截（`csrf_origin_rejected`）、流程变量修改前后值审计（`workflow_variable_updated`）
- 同一事件类型在滑动窗口内达到阈值后输出一次 ERROR 级 `security_alert`，供 ELK/Loki/SLS 等日志平台按关键字配置告警

**新增测试文件**

- `backend/ruoyi-common/ruoyi-common-security/src/test/java/org/dromara/common/security/event/SecurityEventLoggerTest.java`（5 项：结构化日志、日志注入清洗、阈值告警唯一触发、窗口过期重置、事件类型隔离）
- `backend/ruoyi-modules/ruoyi-workflow/src/test/java/org/dromara/workflow/service/impl/FlwInstanceServiceAuthTest.java`（13 项：本人读取、同租户横向越权、跨租户越权、`workflow:instance:manage` 授权、租户管理员边界、超管跨租户、空实例、批量混入他人实例整批拒绝、批量 ID 数量不一致拒绝、业务 ID 批量删除校验、列表归属约束）
- `backend/ruoyi-admin/src/test/java/org/dromara/web/service/VerificationCodeServiceTest.java`（9 项：空码拒绝、重放失败、8 线程并发消费仅一次成功、租户/客户端/用途/渠道/目标五维绑键、失败安全事件、用途白名单、三维限流预算）
- `backend/ruoyi-admin/src/test/java/org/dromara/web/service/SysRegisterServiceTest.java`（5 项：用户不存在拒绝、绑定目标不匹配拒绝且不消费验证码、验证码错误拒绝、确认密码前置校验、成功后 BCrypt 落库并 `kickout` 全会话）

**执行结果（2026-08-12）**

| 范围 | 结果 |
|---|---|
| 后端安全回归测试 | 68 项通过、0 失败（`FlwInstanceServiceAuthTest` 19、`FlwTaskServiceAuthTest` 5、`FlowParticipantCheckerTest` 6、`VerificationCodeServiceTest` 9、`SysRegisterServiceTest` 5、`SecurityEventLoggerTest` 5、`CsrfOriginValidatorTest` 4、`SecureUploadServiceTest` 6、`SysUserOssPathBuilderTest` 7、`NoticeContentSanitizerTest` 2） |
| 前端 Vitest | `npm run test:unit`：30 项通过 |
| 受影响模块编译 | `ruoyi-admin`、`ruoyi-workflow`、`ruoyi-common-security` 及上游 30 模块 `BUILD SUCCESS` |
| CI | 新增 `.github/workflows/security-regression.yml`（后端测试 + 前端 Vitest + Gitleaks 阻断）；`security-dependency-scan.yml` 新增前后端 CycloneDX SBOM 产物 |

---

### 12.6 本轮前端与认证安全复测（2026-08-12）

| 验证项 | 结果 |
|---|---|
| URL 安全单元测试 | `securityUrl.test.ts`：1 个测试文件通过，30 个测试通过 |
| CSRF Origin 校验测试 | `CsrfOriginValidatorTest`：4 通过、0 失败、0 错误、0 跳过 |
| 前端定向 ESLint | 本轮安全整改涉及的 API、认证、iframe、外链、redirect、SSE/WebSocket 文件全部通过 |
| 前端生产构建 | `npm run build:prod` 通过，Vite 完成 3378 个模块转换 |
| 后端聚合编译 | Maven Reactor 30/30 模块 `SUCCESS`，`BUILD SUCCESS` |
| 全量前端类型检查 | `vue-tsc --noEmit` 受仓库既有类型基线错误阻断；本轮安全整改文件未出现在错误列表中 |
| 敏感模式扫描 | 未发现 URL Token、密码浏览器存储、SSE Bearer Header 或 Nginx `unsafe-eval` 匹配 |

本轮复测属于代码与本地构建验证，不替代生产环境冒烟、DAST 或历史日志清理。上线前仍需验证 TLS 终止、Secure Cookie、CORS/Origin 白名单和跨域 WebSocket 行为。

---

### 12.8 第三阶段后端剩余验收（2026-08-13）

**代码收口（不涉及真实凭证写入）**

- 生产 profile 启动前置检查：`ProductionSecretChecks` / `ProductionSecurityAutoConfiguration`
- CORS 精确 Origin：`CorsOriginPolicy` + 响应头单测
- 停用用户 / 管理员改密 / 忘记密码：`LoginHelper.kickoutSysUser` 按 `userType:userId` 踢会话
- Token 客户端绑定：`TokenClientBinding`
- `/demo` 源码门禁：`assert_no_demo_mappings.py`、`ProdDemoMappingExclusionTest`
- OSS 签名密钥与 HMAC 校验单测：`OssContentAccessServiceTest`

**新增测试文件**

- `ProductionSecretChecksTest`
- `TokenClientBindingTest`
- `CorsOriginPolicyTest`
- `ProdDemoMappingExclusionTest`
- `OssContentAccessServiceTest`
- `UserSessionGuardTest`

**执行结果（2026-08-13）**

安全回归白名单：96 项通过、0 失败（含本轮新增 28 项：`ProductionSecretChecksTest` 12、`CorsOriginPolicyTest` 5、`UserSessionGuardTest` 5、`TokenClientBindingTest` 2、`OssContentAccessServiceTest` 2、`ProdDemoMappingExclusionTest` 2）。Maven `BUILD SUCCESS`。

仍须运维闭环（本轮不代填、不轮换）：

- 轮换 MONITOR / MinIO / MySQL / Redis / JWT / OSS / SnailJob 等历史凭据
- 在生产注入并验证 `OSS_CONTENT_SIGN_SECRET`、`CORS_ALLOWED_ORIGINS` 等
- 生产入口对 `/demo/**` 做 404 冒烟
- 日志平台按 `security_event` / `security_alert` 配置保留、检索和告警

---

## 13. 审计限制与风险声明

本报告基于静态源代码、配置和依赖版本进行分析，不等同于生产环境完整安全认证。

以下内容未通过本轮审计得到验证：

- 生产环境实际部署拓扑
- TLS 是否由上游网关或负载均衡终止
- 数据库账号权限
- Redis、MinIO、KMS 的真实网络暴露情况
- Kubernetes、云 IAM 和安全组
- WAF、CDN 和 API 网关规则
- 生产环境真实角色和数据权限模型
- 后端完整 Maven 传递依赖树
- 运行时漏洞可达性
- 真实攻击载荷和利用效果

建议代码整改完成后，至少安排一次：

1. 针对账号接管和工作流越权的专项复测
2. 认证授权类 API 渗透测试
3. 上传和富文本 DAST
4. 完整前后端依赖 SCA
5. 生产环境配置和秘密管理审计
6. HTTPS、CORS、CSP、Cookie 和安全响应头核查

本报告中的风险等级需结合真实数据敏感度、用户权限模型、生产网络暴露和补偿性控制最终确认。

---

## 附录 A：发现项状态跟踪模板（可复用）

复制下表用于后续轮次复测或新项目审计：

| 编号 | 标题 | 等级 | 优先级 | 负责人 | 目标版本 | 修复状态 | 复测结果 | 备注 |
|---|---|---|---|---|---|---|---|---|
| BE-01 |  | Critical | P0 |  |  | 未开始 / 修复中 / 已修复 / 风险接受 | 通过 / 失败 / 豁免 |  |
| BE-02 |  | High | P0 |  |  |  |  |  |
| … |  |  |  |  |  |  |  |  |

### 修复状态取值

- `未开始`
- `修复中`
- `已修复待复测`
- `复测通过`
- `风险接受（需记录到期日）`
- `误报关闭`

### 风险接受最小字段

| 字段 | 说明 |
|---|---|
| 编号 | 对应发现项 |
| 接受原因 | 业务/技术原因 |
| 补偿控制 | 已采取的缓解措施 |
| 负责人 | 风险接受签字人 |
| 到期日 | 必须重新评估的日期 |

---

## 附录 B：文档维护说明

| 项 | 建议 |
|---|---|
| 存放路径 | `backend/docs/security_audit_report_YYYY-MM-DD.md` |
| 命名规则 | 按审计日期归档；重大复测可追加 `_retestN` |
| 更新时机 | P0/P1 项状态变化、依赖升级、复测完成后 |
| 脱敏要求 | 禁止写入真实密码、密钥、Token、连接串 |
| 关联材料 | 整改工单、复测报告、SBOM、风险接受记录 |

---

*文档结束*
