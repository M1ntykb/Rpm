# 用户多组织隶属设计

- 日期：2026-07-16
- 状态：已落地（Task1–8 代码与双库复验完成；docs commit 待用户确认）
- 部署约束：相关库表变更保持**本机与远程库一致**（同一 SQL 脚本在两端执行）
- 双库复验：`2026-07-16 11:15:35 +08:00`，详见 `docs/rpm_session_handoff5.md`

## 1. 目标

支持管理人员**主组织 + 多个兼职组织**分管：

1. 数据权限按主组织与兼职组织的**并集**计算（本组织 / 本组织及以下）
2. 选人组件可按任一隶属组织筛选用户
3. 项目申报的承担组织可选主组织或任一兼职组织
4. 用户可作为其任一隶属组织下的项目负责人
5. 同一用户可在多个组织担任「组织负责人」

## 2. 非目标

- 不做「当前工作组织」会话切换（与并集策略冲突）
- 不拆分角色权限模型（仍用现有角色 + DataScope）
- 不改造 `sys_role_dept` 自定义数据范围语义
- 不把项目协作字段 `partnerDeptIds` 当作用户隶属

## 3. 边界决策（已确认）

| 项 | 决策 |
|----|------|
| 主组织 | 保留：`sys_user.dept_id` = 主组织 |
| 兼职组织 | 关联表存储，与主组织去重 |
| 数据权限 | 主 + 兼职并集（含「及以下」时对每个组织分别展开再并集） |
| 业务参与 | 选人、申报承担组织、负责人校验、多组织负责人 |
| 兼容 | 旧接口继续暴露 `deptId` 为主组织；新增 `deptIds` / `primaryDeptId` |

## 4. 数据模型

### 4.1 新表 `sys_user_dept`

| 列 | 类型 | 说明 |
|----|------|------|
| `user_id` | bigint | 用户 ID，PK 之一 |
| `dept_id` | bigint | 组织 ID，PK 之一 |
| `is_primary` | char(1) | `Y`/`N`，主组织标记（冗余，便于查询；与 `sys_user.dept_id` 一致） |
| `is_leader` | char(1) | `Y`/`N`，是否该组织的组织负责人（可多人） |
| `order_num` | int | 展示排序，默认 0 |
| 审计字段 | | `create_by` / `create_time` / `tenant_id`（若租户体系要求） |

约束：

- 同一 `(user_id, dept_id)` 唯一
- 同一 `user_id` 至多一条 `is_primary = 'Y'`
- 写入时同步：`is_primary='Y'` 的 `dept_id` → `sys_user.dept_id`

### 4.2 与 `sys_dept.leader` 的关系

- 现状：`sys_dept.leader` 为**单人**负责人用户 ID
- 新规则：
  - `sys_user_dept.is_leader = 'Y'` 为权威「可多人负责人」来源
  - `sys_dept.leader` **保留**，写入时取该组织 `is_leader='Y'` 中 `order_num` 最小者（或管理员指定的第一负责人），用于旧界面/旧报表兼容
  - 组织管理 UI：负责人改为**多选**（基于 `is_leader`），保存时回写关联表 + 同步 `sys_dept.leader`

### 4.3 存量迁移

```sql
-- 伪代码：每个已有 dept_id 的用户写入一条主隶属
INSERT INTO sys_user_dept (user_id, dept_id, is_primary, is_leader, order_num, ...)
SELECT u.user_id, u.dept_id, 'Y',
       CASE WHEN d.leader = u.user_id THEN 'Y' ELSE 'N' END,
       0, ...
FROM sys_user u
LEFT JOIN sys_dept d ON d.dept_id = u.dept_id
WHERE u.dept_id IS NOT NULL AND u.del_flag = '0';
```

幂等：按 `(user_id, dept_id)` 忽略已存在行。

## 5. 登录态与数据权限

### 5.1 `LoginUser` 扩展

| 字段 | 含义 |
|------|------|
| `deptId` | 主组织（兼容现有 SpEL / `LoginHelper.getDeptId()`） |
| `deptIds` | `List<Long>` 主 + 兼职（去重有序列表） |
| `leaderDeptIds` | `List<Long>` 担任组织负责人的组织 ID |

构建时机：`SysLoginService.buildLoginUser` 查询 `sys_user_dept` 填充。

### 5.2 DataScope

修改 `DataScopeType` 中依赖 `#user.deptId` 的模板：

| 类型 | 新语义 |
|------|--------|
| DEPT (`3`) | `deptName IN (user.deptIds)` |
| DEPT_AND_CHILD (`4`) | `deptName IN (sdss.getDeptAndChildByIds(user.deptIds))` |
| DEPT_AND_CHILD_OR_SELF (`6`) | 同上 OR 本人 |

新增 `ISysDataScopeService.getDeptAndChildByIds(Collection<Long>)`：对每个组织调用现有 `getDeptAndChild`，结果并集。

`SELF` / `ALL` / `CUSTOM` 不变。

### 5.3 审计字段

- `createDept` 仍填**主组织** `deptId`（避免历史审计语义漂移）
- 工作流变量 `INITIATOR_DEPT_ID` 仍用主组织；若流程需兼职范围，另开变量（本期不做）

## 6. 系统管理行为

### 6.1 用户管理

- 表单：
  - **主组织**：单选树（必填建议保留；空则无隶属）
  - **兼职组织**：多选树（不可与主组织重复）
- 保存：事务内写 `sys_user.dept_id` + 重建 `sys_user_dept`（主 + 兼职）
- 列表/详情：展示主组织名；兼职以标签或「+N」展示
- 岗位：仍按**主组织**加载岗位候选（与现逻辑一致）；`postIds` 不改

### 6.2 组织管理

- 负责人：多选用户（候选 = 该组织及其子组织用户，或全局按权限）
- 保存：更新相关用户的 `is_leader`；同步 `sys_dept.leader`

### 6.3 按组织查人

`selectUserListByDept(deptId)` / `selectUsersByDeptIds`：

```text
用户主组织 = deptId
OR 存在 sys_user_dept (user_id, dept_id) 且 dept_id IN (...)
```

`UserSelect`、组织负责人候选、工作流按部门解析办理人均走此语义。

## 7. RPM 行为

| 场景 | 行为 |
|------|------|
| 草稿默认承担组织 | 默认主组织；若前端已选兼职之一则尊重前端 |
| 承担组织下拉 | 当前用户 `deptIds`（及权限允许的组织树，若角色更大则仍按 DataScope） |
| 负责人下拉 | `listUserByDeptId(undertakingDeptId)` 使用新「隶属含该组织」语义 |
| OCR 匹配负责人 | 在承担组织隶属用户中匹配（含兼职挂在该组织的人） |
| 变更申请目标承担组织 | 可选范围与申报一致 |
| 列表 DataScope | 随 LoginUser.deptIds 并集自动扩大，无需改 RPM 表结构 |

项目表 `undertaking_dept_id` **仍为单值**（项目只属于一个承担组织）。

## 8. 前端 API 契约

```ts
interface UserForm {
  deptId?: number | string;      // 主组织
  deptIds?: Array<number | string>; // 全部隶属（可选；或拆 primary + secondaryDeptIds）
  secondaryDeptIds?: Array<number | string>; // 兼职（推荐显式字段）
  // ...
}
```

推荐：`deptId` + `secondaryDeptIds`，后端组装 `sys_user_dept`。

登录 `getInfo` 增加：`deptIds`、`leaderDeptIds`（供前端申报下拉免二次查询）。

## 9. 实现分期

| 阶段 | 内容 |
|------|------|
| P0 | 表 + 迁移 + 用户 CRUD + LoginUser + DataScope 并集 |
| P1 | 选人 / 按组织查人 / 组织负责多人 |
| P2 | RPM 申报承担组织下拉、负责人校验、默认值策略 |
| P3 | 个人中心只读展示兼职；导入导出兼容 |

## 10. 风险与兼容

- 旧客户端只传 `deptId`：视为「仅主组织、清空兼职」或「保留原兼职仅改主组织」——**推荐：仅改主组织时保留未在请求中出现的兼职需显式协议**；管理端提交始终带 `secondaryDeptIds`（可空数组）
- Token 体积：`deptIds` 通常很小；若异常膨胀再改 Redis 侧载
- 缓存：用户改隶属后需刷新其在线会话 / 强制重登（与改角色同类处理）

## 12. 库表一致性

相关 DDL/DML 使用同一脚本在**本机与远程**执行，并用 `verify_sys_user_dept_parity.sql` 抽查结构与主隶属一致性。实施计划见 `docs/superpowers/plans/2026-07-16-user-multi-org-membership.md`。

1. 用户可配置 1 个主组织 + N 个兼职；库表与 `sys_user.dept_id` 一致
2. 角色为「本组织及以下」时，可见主+兼职及其子树数据
3. 用户挂在组织 B 为兼职时，出现在组织 B 的选人列表
4. 申报承担组织可选主/兼职；负责人可选「隶属含该组织」的用户
5. 同一用户可在多个组织标记为负责人，且 `sys_dept.leader` 有兼容回写
6. 存量用户迁移后行为与改造前等价（仅主组织、无兼职）
