# RPM 连续工作台隔离 HTTP 验收

本入口用于在虚构数据上验证连续办理的业务链路。测试启动独立回环 HTTP 服务、真实 RPM 服务、MyBatis Mapper、Spring 事务和 Warm-Flow 引擎；数据库仅为随机命名的内存 H2。

## 运行方式

使用 PowerShell 7、JDK 21 和 Maven，在仓库根目录执行：

```powershell
pwsh -File backend/script/shell/rpm_continuous_h2_acceptance.ps1
```

脚本每次创建新的 `.planning/rpm-continuous-h2-<时间>-<随机值>/`，把当前源码复制后构建，不写原工作区的 `target`，不提交、不还原、不清理工作区文件。传入 `-EvidenceDirectory` 时，该目录必须尚不存在。源码副本不复制本机 keys、`.env`、旧构建输出及原有测试上传附件。

测试必须显式设置 `rpm.continuous.h2=true` 才执行；脚本会设置该参数。无需启动原有后端、Redis、MySQL 或 OSS。配置类不启用生产自动配置，也不读取生产 `application*.yml`。

## 业务链路

```mermaid
flowchart LR
  A[虚构项目草稿] --> B[只读申报预检]
  B --> C[预申报提交]
  C --> D[事务写 Outbox]
  D --> E[Warm-Flow 起流及待办]
  E --> F[审批退回及补正 OPEN]
  F --> G[重新提交 RESUBMITTED]
  G --> H[审批通过及补正 CLOSED]
  H --> I[正式申报和立项审批]
  I --> J[在研]
  J --> K[启动预览及确认]
  J --> L[月报和上期基础资料复用]
  L --> M[跨年报告预填]
  M --> N[正文及人员设备事务保存]
```

| 环节 | 实际 HTTP 入口 | 主要断言 |
| --- | --- | --- |
| 申报校验 | `GET /rpm/project/applyCheck/{id}?stage=1/2` | 一次返回计划、字段、材料、前置流程问题；不写日志、不推进项目状态 |
| 申报提交 | `PUT /rpm/project/submit/pre/{id}`、`submit/formal/{id}` | 校验失败不产生 Outbox；预申报未办结不能正式申报；提交轮次持久化 |
| 流程待办 | `/workflow/task/pageByTaskWait`、`backProcess`、`completeTask` | 使用真实引擎建实例/任务/办理人，通过真实待办 SQL 找到审批人任务并办理 |
| 工作流补正 | `/rpm/project/correction/{id}` | 退回记录、重新提交、通过后关闭；历史意见和范围继续可读 |
| 手工补正 | `PUT /rpm/approval/manage/approve` | 多项范围、轮次、成员职称、申报预算快照；执行预算不得混入；实时资料改变不重写历史 |
| 启动 | `/rpm/project/startup/preview/{id}`、`confirm` | 预览不落库；重复与并发确认只生成一组；第二项失败回滚第一项 |
| 期间报告 | `/rpm/project/periodRecord/saveDraft`、`previewReport`、`reusePrevious`、`{id}` | 跨年首尾月及最后一毫秒经费/成果；当前项目隔离；人员设备可读回；上期用量清空 |
| 来源与事务 | `saveDraft` | 伪造来源、修改固定报告期被拒绝；源台账改变不重写已存快照；设备插入故障回滚正文和人员 |
| 回调重放 | 测试专用事件注入 | 旧轮次不能清除当前实例、关闭当前补正或把在研项目退回筹备；测试入口仅存在于 `src/test` |
| 权限 | 上述 HTTP 入口 | 未登录业务码 401、权限不足 403、非项目成员不能确认启动 |

Outbox 在测试中通过专用入口显式投递，以便分别断言“已提交但尚未起流”与“起流后待办可见”。专用入口调用真实消费者、起流事务辅助类及业务回写；不会伪造成功结果。

## 证据与边界

运行目录保存：

- `source-manifest.json`：参与构建的源码文件和 SHA-256。
- `maven.log`、源码副本内 `target/surefire-reports/`：退出结果、测试计数及异常根因。
- `http/http-exchanges.json`：HTTP 方法、路径、请求正文、响应状态和业务码；不记录登录 Token 或认证请求结果。
- `http/scope.json`：H2 URL、回环端口、真实业务 Bean、测试替代 Bean 和验收边界。
- `http/database-final.json`：虚构项目、补正、Outbox 的最终状态及相关记录数。

H2 建表依据生产实体元数据生成，额外添加补正事件、Outbox 幂等唯一索引。它验证真实 SQL、映射和事务行为，**不证明 MySQL 增量迁移已执行或兼容**。

身份目录、登录入口和消息投递使用虚构夹具；Sa-Token 使用内存 DAO。未装配 Redis 防重复提交切面、生产登录链路、租户/数据权限 SQL 插件，也未验证两个物理数据库之间的事务。业务层的项目归属检查、方法权限注解、幂等和事务仍实际执行。

这是 HTTP 业务验收，不能据此宣称真实账号浏览器验收、文件上传/识别、OSS、跨部门/跨租户或生产双库部署已通过。前端单测、静态检查和浏览器结果应分别记录。
