# RPM-EPIC-MSG：消息通道扩展 — 设计说明



**Epic ID**：RPM-EPIC-MSG  

**状态**：M2 已交付（M1 通道抽象 + M2 联调/占位）  

**对齐**：概要设计「每月采集提醒、双端一致」→ 在现有 SSE 站内信基础上扩展可配置多通道投递



---



## 1. 背景



- 现状（M1 前）：`RpmProjectPeriodReminderScheduler` 直接调用 `SseMessageUtils.publishMessage`。

- M1 后：经 `RpmMessageDispatchService` 多通道投递；M2 增加联调 API 与外部通道占位。



## 2. MVP 目标



1. **通道抽象**：`RpmMessageChannel` + 按配置多通道并行投递（失败不阻断其他通道）。

2. **已落地通道**：

   - `SSE`：复用 `SseMessageUtils`（与现网一致）。

   - `WEBHOOK`：可选 HTTP POST JSON（云之家/自建网关；URL 为空或未启用则跳过）。

   - `LOG`：开发/联调写日志（不对外发送）。

   - `YUNZHIJIA` / `SMS`：**占位**（`isAvailable=false`，待正式对接）。

3. **配置**：`rpm.message.period-remind.channels=SSE`（dev 可 `SSE,LOG`）。

4. **改造点**：月度填报提醒 scheduler 改走 `RpmMessageDispatchService`，行为与现网 SSE 默认一致。



## 3. M2 交付（联调/运维）



| 能力 | 路径 | 权限 |

|------|------|------|

| 通道状态 | `GET /rpm/message/channel/status` | `rpm:periodRecord:query` |

| 测试投递 | `POST /rpm/message/periodRemind/test` | `rpm:periodRecord:edit` |



- 测试投递仅向**当前登录用户**发送，**不写入** `rpm_project_period_remind_log`。

- Webhook 可选 `rpm.message.webhook.secret` → 请求头 `X-Rpm-Signature: sha256=<hex>`（HMAC-SHA256）。

- 冒烟： `rpm_inprogress_module_smoke.ps1 -IncludeMessageValidation`。



## 4. 非目标（后续迭代）



- 云之家 SDK 正式对接、短信供应商集成（占位类已注册，配置后可扩展）。

- 用户级通道偏好、消息已读回执。

- 工作流待办消息统一改造（仍由 workflow 模块负责）。



## 5. 配置示例



```yaml

rpm:

  message:

    period-remind:

      channels: SSE,LOG

    webhook:

      enabled: false

      url: ''

      secret: ''

      timeout-ms: 5000

```



## 6. Webhook 载荷



```json

{

  "bizType": "RPM_PERIOD_REMIND",

  "userIds": [1, 2],

  "message": "...",

  "subject": "月度填报提醒"

}

```



---



**M1 交付**：通道接口 + 配置 + scheduler 改造 + 单测。  

**M2 交付**：状态/测试 API + Webhook 签名 + SMS/云之家占位 + 冒烟扩展。

