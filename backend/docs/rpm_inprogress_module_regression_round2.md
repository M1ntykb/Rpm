# 在研模块端到端回归记录（Round 2）

## 环境说明

- 服务地址：`http://localhost:8080`
- 登录方式：`/auth/login`（clientId: `428a8310cd442757ae699df5d894f051`）
- 回归账号（临时）：`rpm_specialist_t` / `rpm_manager_t` / `rpm_admin_t`
- 回归项目：
  - 在研正向：`projectId=400003`（已调整为 `IN_PROGRESS`）
  - 非在研反向：`projectId=400001`（`PREPARING`）

## 回归结果

### 1) 三角色三模块冒烟（列表）

- `rpm_specialist_t`：
  - `/rpm/project/milestone/list` -> `200`
  - `/rpm/project/budgetExecution/list` -> `200`
  - `/rpm/project/achievement/list` -> `200`
- `rpm_manager_t`：
  - `/rpm/project/milestone/list` -> `200`
  - `/rpm/project/budgetExecution/list` -> `200`
  - `/rpm/project/achievement/list` -> `200`
- `rpm_admin_t`：
  - `/rpm/project/milestone/list` -> `200`
  - `/rpm/project/budgetExecution/list` -> `200`
  - `/rpm/project/achievement/list` -> `200`

### 2) “仅在研项目可维护”规则

- 使用 `rpm_admin_t` 访问非在研项目 `projectId=400001`：
  - `/rpm/project/milestone/list` -> `500`（命中在研校验）
  - `/rpm/project/budgetExecution/list` -> `500`（命中在研校验）
  - `/rpm/project/achievement/list` -> `500`（命中在研校验）
- 关键返回：`当前项目未进入在研状态，无法执行在研业务操作`

### 3) 每模块创建/编辑/删除操作

- 里程碑模块（`/rpm/project/milestone`）
  - 创建 -> `200`
  - 编辑 -> `200`
  - 删除 -> `200`
  - 样例记录：`milestoneId=2036348722135126018`

- 预算执行模块（`/rpm/project/budgetExecution`）
  - 创建 -> `200`
  - 编辑 -> `200`
  - 删除 -> `200`
  - 样例记录：`executionId=2036348808588120065`
  - 说明：本轮使用不关联 `budget_item_id` 的记录完成 CRUD 验证（字段本身允许为空）

- 成果登记模块（`/rpm/project/achievement`）
  - 创建 -> `200`
  - 编辑 -> `200`
  - 删除 -> `200`
  - 样例记录：`achievementId=2036348726300069890`

## 附加权限核验（workflow）

- `rpm_specialist_t` 调用 `/workflow/task/completeTask` -> `403`（无审批权限，符合预期）
- `rpm_manager_t` 调用 `/workflow/task/updateAssignee/1` -> `403`（无监控权限，符合预期）

## 待处理问题

1. ~~预算明细接口 `/rpm/project/budget/item` 新增在本轮出现 `500`（待定位）~~ **已修复（2026-05-19）**：对费用**大类**科目（如 `D01`）单条 `POST` 返回业务码 **`520201`**（`RpmBudgetErrorMessages.CODE_ITEM_PARENT_LINE_MUTATION`），提示须走 `PUT /applyTable`；对**叶子**科目 `POST` 正常 `code=200`。冒烟脚本 `-IncludeBudgetItemCrud` 已断言 `520201`。
2. 数据库偶发 `Too many connections`（回归脚本高频调用时出现，建议排查连接池/外部并发占用；见 `docs/rpm_p0_runbook.md` §6）
