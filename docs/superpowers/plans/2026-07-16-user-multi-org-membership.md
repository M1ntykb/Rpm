# 用户多组织隶属 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 实现用户「主组织 + 兼职组织」隶属，数据权限并集，并覆盖选人、申报承担组织、负责人校验与多组织负责人。

**Architecture:** 保留 `sys_user.dept_id` 为主组织；新增 `sys_user_dept` 关联表存主/兼职与 `is_leader`；`LoginUser.deptIds` 驱动 DataScope 并集；按组织查人改为「主组织或关联表命中」。SQL 脚本对本机与远程库**同一内容、两端执行**。

**Tech Stack:** MySQL、RuoYi-Vue-Plus（Java/Spring）、plus-ui-ts（Vue3）、现有 `sys_user_post` 模式作参考。

**Spec:** `docs/superpowers/specs/2026-07-16-user-multi-org-membership-design.md`

**部署约束:** 库表变更保持主机与远程一致（同一迁移脚本在两端执行并核对行数）。

---

## File map

| 单元 | 路径 | 职责 |
|------|------|------|
| DDL+迁移 | `docs/superpowers/sql/sys_user_dept_multi_org.sql` | 建表 + 存量迁移（本机/远程同跑） |
| 基线 SQL | `RuoYi-Vue-Plus-5.X/script/sql/ry_vue_5.X.sql` | 新环境含 `sys_user_dept` 定义 |
| 实体/Mapper | `ruoyi-system/.../SysUserDept.java` 等 | 关联 CRUD |
| 用户服务 | `SysUserServiceImpl.java` | 保存主+兼职；按组织查人并集 |
| 登录态 | `LoginUser.java`、`SysLoginService` | `deptIds` / `leaderDeptIds` |
| 数据权限 | `DataScopeType.java`、`SysDataScopeServiceImpl` | 并集展开 |
| 组织负责人 | `SysDeptServiceImpl` / Controller | 多选负责人 ↔ `is_leader` |
| 前端用户页 | `plus-ui-ts/.../user/index.vue` + types + i18n | 主组织 + 兼职多选 |
| 前端选人 | `UserSelect`、`listUserByDeptId` 调用方 | 自动受益于后端查询 |
| RPM | 申报页承担组织 options、默认值 | 使用 `deptIds` |
| 核对脚本 | `docs/superpowers/sql/verify_sys_user_dept_parity.sql` | 两端一致性抽查 |

---

### Task 1: SQL 建表与存量迁移（本机 + 远程）

**Files:**
- Create: `docs/superpowers/sql/sys_user_dept_multi_org.sql`
- Create: `docs/superpowers/sql/verify_sys_user_dept_parity.sql`
- Modify: `RuoYi-Vue-Plus-5.X/script/sql/ry_vue_5.X.sql`（在 `sys_user_post` 附近追加建表，供全新安装）

- [x] **Step 1: 编写幂等 DDL**

```sql
CREATE TABLE IF NOT EXISTS sys_user_dept (
  user_id   bigint(20)  NOT NULL COMMENT '用户ID',
  dept_id   bigint(20)  NOT NULL COMMENT '部门/组织ID',
  is_primary char(1)    NOT NULL DEFAULT 'N' COMMENT '是否主组织（Y/N）',
  is_leader  char(1)    NOT NULL DEFAULT 'N' COMMENT '是否组织负责人（Y/N）',
  order_num  int(4)     DEFAULT 0 COMMENT '显示顺序',
  tenant_id  varchar(20) DEFAULT '000000' COMMENT '租户编号',
  create_by  bigint(20) DEFAULT NULL,
  create_time datetime DEFAULT NULL,
  PRIMARY KEY (user_id, dept_id),
  KEY idx_sys_user_dept_dept (dept_id),
  KEY idx_sys_user_dept_primary (user_id, is_primary)
) ENGINE=InnoDB COMMENT='用户与组织关联表';
```

- [x] **Step 2: 编写存量迁移（幂等）**

从 `sys_user` + `sys_dept.leader` 插入主隶属行；`INSERT IGNORE` 或 `NOT EXISTS`。

- [x] **Step 3: 本机执行脚本**

对本地主库（dev/docker 所用库）执行 `sys_user_dept_multi_org.sql`。  
记录：`SELECT COUNT(*) FROM sys_user_dept;`

- [x] **Step 4: 远程执行同一脚本**

对远程库执行**同一文件**（勿改内容）。  
记录远程 `COUNT(*)`；与本机迁移逻辑结果对照（用户有 `dept_id` 的数量应接近一致，允许环境数据差）。

- [x] **Step 5: 跑 verify 脚本两端各一次**

`verify_sys_user_dept_parity.sql` 检查：
- 有 `dept_id` 的用户均有 `is_primary='Y'` 行
- `is_primary` 的 `dept_id` = `sys_user.dept_id`
- 无重复主键

- [ ] **Step 6: Commit**

```bash
git add docs/superpowers/sql/sys_user_dept_multi_org.sql \
  docs/superpowers/sql/verify_sys_user_dept_parity.sql \
  RuoYi-Vue-Plus-5.X/script/sql/ry_vue_5.X.sql
git commit -m "feat(system): add sys_user_dept table and migration for multi-org"
```

---

### Task 2: 后端关联实体与 Mapper

**Files:**
- Create: `.../domain/SysUserDept.java`
- Create: `.../mapper/SysUserDeptMapper.java`
- Create: `.../resources/mapper/system/SysUserDeptMapper.xml`（若需自定义 SQL）
- Test: 可选简单 Mapper 单测或集成烟测

- [x] **Step 1: 按 `SysUserPost` 模式建实体**

字段：`userId`, `deptId`, `isPrimary`, `isLeader`, `orderNum`, `tenantId`。

- [x] **Step 2: Mapper 方法**

- `deleteByUserId`
- `selectListByUserId`
- `selectUserIdsByDeptId`（`dept_id = ?`）
- `selectLeaderUserIdsByDeptId`

- [ ] **Step 3: Commit**

```bash
git commit -m "feat(system): add SysUserDept entity and mapper"
```

---

### Task 3: 用户保存/查询改造

**Files:**
- Modify: `SysUserBo.java` — 增加 `Long[] secondaryDeptIds`（或 `List<Long>`）
- Modify: `SysUserVo.java` / `SysUserInfoVo.java` — 回显兼职
- Modify: `SysUserServiceImpl.java` — `insertUser`/`updateUser` 写关联；`selectUserListByDept` / `selectUsersByDeptIds` 并集查询
- Modify: `SysUserController.java` — 入参校验 `checkDeptDataScope` 覆盖主+兼职

- [x] **Step 1: Bo/Vo 字段 + 保存事务**

逻辑对齐 `insertUserPost`：删旧插新；保证一条 `is_primary=Y` 且等于 `user.deptId`。

- [x] **Step 2: 按组织查人**

SQL 语义：`u.dept_id IN (...) OR EXISTS (sys_user_dept ud WHERE ud.user_id=u.user_id AND ud.dept_id IN (...))`。

- [ ] **Step 3: 手工/接口验证**

用户编辑只设主组织 → 仅 1 行关联；再加兼职 → 多行；列表按兼职组织能搜到该用户。

- [ ] **Step 4: Commit**

```bash
git commit -m "feat(system): persist primary and secondary org membership on user save"
```

---

### Task 4: LoginUser + DataScope 并集

**Files:**
- Modify: `LoginUser.java`
- Modify: `SysLoginService`（`buildLoginUser`）
- Modify: `DataScopeType.java`
- Modify: `ISysDataScopeService` + `SysDataScopeServiceImpl`
- Modify: `LoginHelper`（可选 `getDeptIds()`）

- [x] **Step 1: 登录填充 `deptIds` / `leaderDeptIds`**

无关联表行时回退 `[deptId]`。

- [x] **Step 2: DataScope 模板改为按 `deptIds`**

DEPT / DEPT_AND_CHILD / DEPT_AND_CHILD_OR_SELF；新增 `getDeptAndChildByIds`。

- [ ] **Step 3: 验证**

兼职组织下的项目/用户对「本组织及以下」角色可见（用测试账号）。

- [ ] **Step 4: Commit**

```bash
git commit -m "feat(system): expand data scope over primary and secondary orgs"
```

---

### Task 5: 组织负责人多人

**Files:**
- Modify: `SysDeptBo` / Vo / 前端 `dept/index.vue`
- Modify: `SysDeptServiceImpl` 保存时同步 `sys_user_dept.is_leader` + `sys_dept.leader`

- [x] **Step 1: API 接受 `leaderIds: Long[]`**

- [x] **Step 2: 写回 is_leader，leader 取第一人**

- [ ] **Step 3: Commit**

```bash
git commit -m "feat(system): support multiple org leaders via sys_user_dept"
```

---

### Task 6: 前端用户管理 + i18n

**Files:**
- Modify: `plus-ui-ts/src/api/system/user/types.ts`
- Modify: `plus-ui-ts/src/views/system/user/index.vue`
- Modify: `zh_CN.ts` / `en_US.ts`（`sysUser.secondaryDepts` 等）

- [x] **Step 1: 主组织单选 + 兼职多选树**

禁用兼职中与主组织相同的节点；提交 `deptId` + `secondaryDeptIds`。

- [x] **Step 2: 列表展示兼职摘要**

- [ ] **Step 3: Commit**

```bash
git commit -m "feat(ui): edit primary and secondary orgs on user form"
```

---

### Task 7: RPM 承担组织与负责人

**Files:**
- Modify: `plus-ui-ts` 项目申报等相关页（承担组织 options 来源）
- Modify: 如有后端校验「负责人必须属于承担部门」的代码，改为认关联表
- Modify: `getInfo` 前端 store 使用 `deptIds`（若后端已下发）

- [x] **Step 1: 申报承担组织下拉 = 当前用户 deptIds（名称翻译）**

- [x] **Step 2: 默认仍主组织；负责人列表走已改造的 listByDept**

- [ ] **Step 3: Commit**

```bash
git commit -m "feat(rpm): allow undertaking org and leaders across memberships"
```

---

### Task 8: 双库一致性复验与交接

**Files:**
- Modify: `docs/superpowers/specs/2026-07-16-user-multi-org-membership-design.md`（状态：已落地）
- Modify: `docs/rpm_session_handoff5.md`（或当前交接文档）追加迁移执行记录
- Create: `docs/superpowers/sql/verify_sys_user_dept_dual.py`（双库只读复验）

- [x] **Step 1: 本机 + 远程再跑 verify 脚本**

复验时间：`2026-07-16 11:15:35 +08:00`（只读，未改数据）。  
命令：`python docs/superpowers/sql/verify_sys_user_dept_dual.py`  
（等价也可两端各跑 `verify_sys_user_dept_parity.sql`）

| 检查项 | 本机 `ry_vue_5.x` | 远程 `base_hk_project_v2` @ `172.16.17.102` |
|--------|-------------------|---------------------------------------------|
| missing_primary_row | **0** | **0** |
| primary_dept_mismatch | **0** | **0** |
| multi_primary | **0** | **0** |
| user_dept_total | 4 | 13 |
| user_with_dept | 4 | 13 |
| secondary_rows | 0 | 0 |
| leader_rows | 1 | 1 |
| 列/索引语义一致 | 是（information_schema） | 同左 |

说明：`SHOW CREATE TABLE` 文本因 MySQL 版本展示差异（如 `bigint` vs `bigint(20)`、COLLATE 打印）不完全相同，但 `information_schema` 列类型/空值/主键与索引定义两端一致。行数差为环境数据差，属预期。

- [x] **Step 2: 交接文档写明脚本路径与两端执行时间**

见 `docs/rpm_session_handoff5.md`。

- [ ] **Step 3: Commit docs**（按用户要求本 Task **未执行** commit/push）

```bash
git commit -m "docs: record multi-org membership rollout and DB parity checks"
```

- [x] **Step 4（续推进 2026-07-16）: API+DB 自动化验收**

脚本：`docs/superpowers/sql/accept_sys_user_dept_multi_org.py`（`--keep-secondary`）  
结果：本机全绿；夹具 `rpm_specialist` 主 103 + 兼职 100。详见 handoff §8。浏览器 UI / 申报页仍待目视。

---

## 执行注意

1. **不要**只在本机建表；远程必须同脚本。  
2. 用户改隶属后：清理该用户 token / 要求重登（与改角色相同策略）。  
3. 管理端保存用户时 `secondaryDeptIds` 显式传数组（可空），避免「未传字段误清空」歧义——约定：**传了数组则以数组为准（含空）**。  
4. 每完成 Task 1–7 中涉及库结构的步骤后，立刻对两端做 verify，避免漂移。
