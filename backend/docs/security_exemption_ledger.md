# 安全豁免台账

> 机器强制到期：`osv-scanner.toml` 的 `ignoreUntil`、`.trivyignore.yaml` 的 `expired_at`。
> 到期后 CI 的 OSV/Trivy 门禁会重新失败，必须升级依赖或续期（续期须重新说明原因）。
>
> **Critical / High 未修复不得发布**，除非本表有未过期记录。
> Medium / Low 默认不阻断发布，但无上游修复的项仍登记以便复审。

## 流程

1. 先升级或删除依赖。
2. 无法升级时：在本表新增一行，同步写入 `osv-scanner.toml` 和 `.trivyignore.yaml`（须带到期日）。
3. 到期前复审：能修则修并删除豁免；不能修则缩短续期并更新原因。

## 当前记录

| ID | 组件 | 公告 | 等级 | 状态 | 原因与补偿 | 到期 | 复审动作 |
|---|---|---|---|---|---|---|---|
| EXM-001 | `org.apache.fory:fory-core` 0.13.0（SnailJob 1.9.0 传递；1.10.0 仍为 0.13.0） | GHSA-8f39-v287-78jf / CVE-2026-50076 | Critical | 风险接受 | Fory 仅用于 SnailJob 客户端/服务端内部 RPC，未用于 Redis 或 HTTP 业务反序列化。独立升级 Fory 可能破坏调度协议。补偿：调度端口不对公网、不接受用户上传的 Fory 载荷。 | 2026-11-13 | 检查 SnailJob 是否已切换 Fory ≥1.4.0；否则评估替换调度组件 |
| EXM-002 | `com.baomidou:dynamic-datasource-spring` 4.3.1 | GHSA-6rmm-pg23-5f8q | Medium | 风险接受 | 无上游修复版本。 | 2026-11-13 | 跟进 baomidou 修复版 |
| EXM-003 | `commons-lang:commons-lang` 2.4（QLExpress ← SnailJob） | GHSA-j288-q9x7-2f5v | Medium | 风险接受 | 2.x 线无修复（2.6 仍受影响）。业务 JSON 使用 commons-lang3 3.18.0。 | 2026-11-13 | 跟进 SnailJob / QLExpress |
| EXM-004 | `io.undertow:undertow-core` 2.3.24.Final | GHSA-3x3v-w654-m28m | Medium | 风险接受 | 无上游修复版本。应用使用 Undertow 而非 Tomcat。 | 2026-11-13 | 跟进 Undertow / Spring Boot 后续补丁 |
| EXM-005 | Spring Boot 3.5.16 | OSS EOL 2026-06-30 | 治理 | 风险接受 | 3.5.x 最终 OSS 补丁。不在本轮升级到 4.x（破坏性大）。已用 Netty 4.1.136、Jackson 2.21.5 等补丁覆盖 3.5.16 之后的 High。 | 2026-11-13 | 评估升级 Spring Boot 4.x |

EXM-002/003/004 不写入 OSV/Trivy ignore（保持扫描可见）；仅 EXM-001 进入机器豁免。

## 本轮已关闭（2026-08-13）

| 组件 | 原问题 | 处理 |
|---|---|---|
| Spring Boot 3.5.14 及传递 Tomcat/Jackson/Netty/Spring | 多条 Critical/High | 升级至 3.5.16，并覆盖 Netty 4.1.136.Final、Jackson 2.21.5 |
| `com.alibaba:fastjson` 1.2.83 | 历史 High/RCE 面 | 确认未进入传递树后从 BOM 删除，Enforcer 禁止再引入 |
| `org.apache.fory:fory-core` 0.13.1（Redis 模块直依） | GHSA-8f39 Critical | 删除未使用依赖（`ForyCodec` 从未启用） |
| BouncyCastle 1.80 | GHSA-574f Critical 等 | 升级 1.84 |
| warm-flow 1.8.4 | GHSA-822v Medium | 升级 1.8.5 |
| commons-lang3 3.17.0 | GHSA-j288 | 升级 3.18.0 |
| POI 5.3.0 | GHSA-gmg8 Medium | 升级 5.4.1（含 rpm 模块去掉写死版本） |
| httpcore5 5.3.6 | GHSA-hf6x High | 覆盖为 5.4.3 |
| postgresql 42.7.11 | GHSA-j92g High | 覆盖为 42.7.12（SnailJob 可选 PG 驱动） |
| 前端生产依赖 | High+ | `npm audit --omit=dev --audit-level=high`（registry.npmjs.org）= 0 |

## 凭证说明

OWASP dependency-check 全量 NVD 同步需要 **NIST NVD API Key**（免费，不是业务密钥）。本仓库 CI 从 GitHub Actions secret `NVD_API_KEY` 读取，**禁止写入仓库**。未配置时扫描会降速或失败。
