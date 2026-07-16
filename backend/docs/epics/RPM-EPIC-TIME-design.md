# RPM-EPIC-TIME：工时报表与设备/人员结构化 — 设计说明

**Epic ID**：RPM-EPIC-TIME  
**状态**：待评审  
**对齐**：概要设计「执行：阶段记录、月度记录（设备/人员）」→ 后续建议「若需与工时报表打通再扩展字段或独立工时表」

---

## 1. 背景与目标

### 现状

- 表 `rpm_project_period_record` 已支持月度（`MONTHLY`）/ 阶段（`PHASE`）填报。
- 字段 `equipmentUsage`、`personnelNote` 为**自由文本**，列表页未展示，无法汇总、导出或做跨项目统计。
- 每月提醒已通过 `RpmProjectPeriodReminderScheduler` + SSE 站内信落地。

### 目标（MVP）

1. **结构化子表**：在月度/阶段填报下维护「人员工时」与「设备使用」明细行（可增删改）。
2. **工时报表页**：按项目 / 月份 / 人员聚合展示工时，支持 Excel 导出。
3. **兼容**：保留原 `equipmentUsage` / `personnelNote` 文本字段（只读摘要或迁移后 deprecated），不破坏已有数据。

### 非目标（本 Epic 不做）

- 与人事主数据 / HR 系统实时同步。
- 移动端 / 云之家推送（归 RPM-EPIC-MSG）。
- 独立「设备台账」全生命周期管理（若需要可另立 Epic）。

---

## 2. 方案对比

| 方案 | 描述 | 优点 | 缺点 |
|------|------|------|------|
| **A（推荐）** | 新增子表 `rpm_project_period_personnel` + `rpm_project_period_equipment`，外键 `record_id` | 规范化、易汇总导出、与现有 Controller 模式一致 | 需 DDL + 前后端表单改造 |
| B | 在 `period_record` 增加 JSON 列存明细 | 改动面小 | 查询/导出/校验复杂，不利于 SQL 报表 |
| C | 仅加工时报表只读页，解析现有文本 | 零 DDL | 无法保证数据质量，不可持续 |

**推荐 A**：与 RPM 现有「主表 + 明细」模式（预算明细、执行记录）一致。

---

## 3. 数据模型（草案）

### 3.1 人员工时明细 `rpm_project_period_personnel`

| 列 | 类型 | 说明 |
|----|------|------|
| line_id | BIGINT PK | 雪花 ID |
| record_id | BIGINT | FK → `rpm_project_period_record.record_id` |
| project_id | BIGINT | 冗余，便于报表索引 |
| person_name | VARCHAR(64) | 姓名（MVP 手填；后续可接用户选择器） |
| role_title | VARCHAR(64) | 角色/职称，可选 |
| work_hours | DECIMAL(10,2) | 工时（小时），>0 |
| work_content | VARCHAR(500) | 工作内容摘要 |
| tenant_id | … | 继承 TenantEntity |

### 3.2 设备使用明细 `rpm_project_period_equipment`

| 列 | 类型 | 说明 |
|----|------|------|
| line_id | BIGINT PK | |
| record_id | BIGINT | FK |
| project_id | BIGINT | 冗余 |
| equipment_name | VARCHAR(128) | 设备名称 |
| usage_hours | DECIMAL(10,2) | 使用时长（小时），可选 |
| usage_desc | VARCHAR(500) | 用途说明 |
| tenant_id | … | |

### 3.3 约束

- 子表写操作跟随父记录：仅当父 `record_id` 所属项目 `ensureNotCompleted` 通过时可写。
- 删除父记录时级联软删子表（或事务内一并逻辑删除）。
- 月度记录仍保持「同一项目同一自然月一条」规则不变。

---

## 4. API 设计（草案）

前缀沿用 `/rpm/project/periodRecord`：

| 方法 | 路径 | 权限 | 说明 |
|------|------|------|------|
| GET | `/{recordId}/personnel/list` | `rpm:periodRecord:query` | 人员明细列表 |
| POST | `/{recordId}/personnel` | `rpm:periodRecord:edit` | 批量保存人员明细（全量替换或 upsert，实现时二选一） |
| GET | `/{recordId}/equipment/list` | `rpm:periodRecord:query` | 设备明细列表 |
| POST | `/{recordId}/equipment` | `rpm:periodRecord:edit` | 批量保存设备明细 |
| GET | `/timesheet/report` | `rpm:periodRecord:query` | 工时报表：query `projectId?`, `bizYearMonthBegin/End`, `personName?` |
| POST | `/timesheet/export` | `rpm:periodRecord:query` | 导出 Excel |

错误码：扩展 **5205xx** 段（如 520507 工时≤0、520508 设备名称为空），复用 `RpmPeriodRecordErrorMessages` 风格。

---

## 5. 前端

1. **填报弹窗增强**（`periodRecord/index.vue`）：Tab「人员工时」「设备使用」可编辑表格；保存时先存主表再存子表。
2. **新页「工时报表」**（建议 path `timesheetReport`，挂「项目里程碑」目录下）：
   - 筛选：项目、月份区间、人员姓名
   - 表格：项目、月份、人员、工时合计、工作内容摘要
   - 导出按钮
3. **i18n**：`rpmTimesheetReport.*`、`rpmPeriodRecord.personnelTab` / `equipmentTab`（中英文）。

---

## 6. SQL / 菜单

- 从库：`script/sql/rpm_epic_time_period_lines.sql`（建表 + 索引）
- 主库：菜单 + `sys_role_menu` 绑定（角色 2001~2003 同口径）
- 并入 `rpm_research_project.sql` 文末（新环境）

---

## 7. 测试与验收

| 类型 | 内容 |
|------|------|
| 单测 | Service 校验（工时≤0 → 520507）；报表聚合逻辑 |
| 冒烟 | 扩展 `rpm_inprogress_module_smoke.ps1`：保存一条人员明细 + GET report |
| 手工 | 月度填报 → 填人员/设备 → 工时报表可见 → 导出 Excel |

---

## 8. 里程碑拆分

| 阶段 | 交付 |
|------|------|
| M1 | DDL + Entity/Mapper/Service + 子表 CRUD API |
| M2 | 填报页 Tab + 保存联动 |
| M3 | 工时报表页 + 导出 |
| M4 | 单测 + 冒烟 + handoff 登记 |

---

## 9. 待确认问题

1. **人员来源**：MVP 手填姓名即可，还是必须选系统用户（`sys_user`）？
2. **设备粒度**：仅「名称 + 说明」是否足够，是否需要设备编号/资产卡片 ID？
3. **报表范围**：仅单项目，还是科研管理员可看租户内多项目汇总？

---

**请评审确认上述 MVP 范围与待确认问题；批准后进入 `docs/epics/plans/RPM-EPIC-TIME-plan.md` 实现计划。**
