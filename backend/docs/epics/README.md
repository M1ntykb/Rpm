# RPM 外扩 Epic 索引

> 与 `docs/rpm_lifecycle_acceptance.md` §6.1、`docs/rpm_session_handoff.md`「概要设计 §6.1 外扩 Epic 索引」对齐。  
> **发版门禁 + 阶段二 E2E 通过后**（2026-05-19 已达成）方可启动实现。

## 状态说明

| 状态 | 含义 |
|------|------|
| `planned` | 已索引，待设计评审 |
| `design` | 设计文档评审中 |
| `implementing` | 已批准，开发中 |
| `done` | 已交付并登记验收 |

## Epic 列表

| Epic ID | 主题 | 设计文档 | 状态 | 说明 |
|---------|------|----------|------|------|
| **RPM-EPIC-TIME** | 工时报表 + 设备/人员结构化 | [RPM-EPIC-TIME-design.md](./RPM-EPIC-TIME-design.md) | `done` | M1~M3 已交付；菜单 `1915` |
| **RPM-EPIC-MSG** | 消息通道扩展 | [RPM-EPIC-MSG-design.md](./RPM-EPIC-MSG-design.md) | `done` | M1~M2 已交付；SMS/云之家占位待正式对接 |
| RPM-EPIC-BUDVER | 预算版本流 | [RPM-EPIC-BUDVER-design.md](./RPM-EPIC-BUDVER-design.md) | `done` | M1~M3 已交付；人事主数据 LOCAL/EXTERNAL 占位 |
| RPM-EPIC-MTWF | 多租户 × Warm-Flow | [RPM-EPIC-MTWF-design.md](./RPM-EPIC-MTWF-design.md) | `done` | M1 SQL+冒烟已交付 |
| RPM-EPIC-TRACE-UI | 流程时间线聚合增强 | [RPM-EPIC-TRACE-UI-design.md](./RPM-EPIC-TRACE-UI-design.md) | `done` | M1~M2 已交付；Warm-Flow 节点 + 流程图跳转 |
|| **RPM-EPIC-APPLYFORM-PDF** | 申报表 PDF/OCR 智能识别 | [RPM-EPIC-APPLYFORM-PDF-design.md](./RPM-EPIC-APPLYFORM-PDF-design.md) | `implementing` | M1：IApplyFormParser + PDFBox 文本回退已落地；OCR 留 M2 |

## 推荐启动顺序（2026-05-19）

1. **RPM-EPIC-TIME** — 数据模型与页面已部分存在（`equipmentUsage` / `personnelNote` 自由文本），改造成本可控、业务价值明确。
2. **RPM-EPIC-MSG** — 依赖外部通道选型（云之家 / 短信供应商）。
3. **RPM-EPIC-BUDVER** — 需产品确认版本策略与人事接口。
4. **RPM-EPIC-MTWF** — 环境/租户配置验证为主。
5. **RPM-EPIC-TRACE-UI** — 体验增强，可在 TIME 之后迭代。

## 工作流

1. 评审 `docs/epics/<EPIC>-design.md`
2. 批准后编写 `docs/epics/plans/<EPIC>-plan.md`（实现计划）
3. 开发 → 单测 → 冒烟 → 更新 `rpm_session_handoff.md`（仅文末追加）
