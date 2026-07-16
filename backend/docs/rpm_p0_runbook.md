# RPM P0 值班与发版 Runbook

本文档从 [`rpm_session_handoff.md`](rpm_session_handoff.md) 运维速查与阶段三执行手册抽取，供值班/发版自助执行。业务验收步骤见 [`rpm_lifecycle_acceptance.md`](rpm_lifecycle_acceptance.md)。

---

## 1. 环境变量与密码规范

| 变量 | 用途 | 示例 |
|------|------|------|
| `RPM_MYSQL_PWD` | 主库 MySQL 密码（**勿写入仓库或命令行历史**） | `$env:RPM_MYSQL_PWD = '123456'` |
| `RPM_SMOKE_PWD` | 阶段一 HTTP 冒烟账号密码（可选覆盖） | 见 `rpm_phase1_smoke_test_users_seed.sql` |
| `RPM_SMOKE_USER_*` | 覆盖 specialist/manager/admin 冒烟账号 | `rpm_specialist_u1` 等 |

**工作目录**：始终在仓库根 `RuoYi-Vue-Plus-5.X` 下执行脚本（与 `script\shell` 相对路径一致）。

**后端要求**：`ruoyi-admin` 已启动；`BaseUrl` 与端口一致（默认 `http://127.0.0.1:8080`）。打包运行须 **JDK 21+**：

```powershell
$env:JAVA_HOME = 'D:\Jdk\graalvm-jdk-21.0.10+8.1'
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
java -jar ruoyi-admin\target\ruoyi-admin.jar --spring.profiles.active=dev
```

**本机 Redis 不可达远端 `172.16.17.102` 时**：用启动参数切本地，并确保本地 Redis 口令与 `application-dev.yml` 中 `spring.data.redis.password` 一致（无口令时需先 `CONFIG SET requirepass` 对齐，否则会 AUTH 失败）：

```powershell
.\script\shell\rpm_start_admin_local.ps1
# 或手动：
java -jar ruoyi-admin\target\ruoyi-admin.jar --spring.profiles.active=dev --spring.data.redis.host=127.0.0.1
```

**dev 联调**：`application-dev.yml` 中 `api-decrypt.enabled: false` 便于脚本明文登录；验证码策略与脚本一致。

---

## 2. P0 一键门禁

### 2.1 全量（推荐发版前）

```powershell
cd RuoYi-Vue-Plus-5.X
$env:RPM_MYSQL_PWD = '<主库密码>'
.\script\shell\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project'
```

**预期**：`exit 0`。

### 2.2 无后端时（仅数据库）

```powershell
.\script\shell\rpm_p0_guard.ps1 -SkipHttp -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project'
```

### 2.3 DryRun（CI / PR，零依赖）

```powershell
.\script\shell\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project' -DryRun
```

### 2.4 阶段一角色门禁（可选）

主库已执行 `rpm_phase1_smoke_test_users_seed.sql` 且后端 dev 明文登录可用时：

```powershell
$env:RPM_MYSQL_PWD = '<主库密码>'
.\script\shell\rpm_p0_guard.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -SlaveDb 'rpm_research_project' -Phase1RoleGate
```

**注意**：不可与 `-SkipMysql` 同用；MySQL `Too many connections` 时先调 `max_connections` 或关闭多余连接。

### 2.5 exit 1 速查

| 现象 | 优先排查 |
|------|----------|
| `RPM_MYSQL_PWD is empty` | 当前终端未设置密码环境变量 |
| `rpm_quick_selftest strict failed` | 后端未起、端口错、流程未发布、`/auth/code` 非 200 |
| `Main DB inspection` / patch verify 失败 | 库名错误、补丁未执行 |
| `Slave DB health` 失败 | 从库缺表或补丁顺序未跑 |
| `-Phase1RoleGate` 失败 | 种子未灌、B1~B4 SQL 失败、dev 加密配置 |

详见 [`rpm_lifecycle_acceptance.md` §2.4](rpm_lifecycle_acceptance.md)。

### 2.5 生产 MinIO / OSS 健康与桶策略检查（2026-05-26 补充，按 RPM-ROADMAP 任务 1.2）
生产环境（或预生产）发版前必跑：
```powershell
# 1. MinIO 存活
curl -I http://minio-host:9000/minio/health/live

# 2. 桶策略审计（私有桶 + 预签名）
# 登录 MinIO console (9001) → rpm 桶 → 确认 access_policy 不允许匿名 GetObject
# 后端配置：sys_oss_config.access_policy=1（框架语义），但 MinIO 仍强制预签名（OssClient.matchingUrl 逻辑）

# 3. 预签名有效期验证（默认 86400s = 24h）
# 上传后用无鉴权 curl 访问 presign url，应 403；带 token 或 presign 应 200

# 4. 业务附件全场景（用 rpm_minio_oss_acceptance.ps1 -Env prod）
$env:RPM_MYSQL_PWD=...
.\script\shell\rpm_minio_oss_acceptance.ps1 -Env prod -Strict
.\script\shell\rpm_attachment_minio_smoke.ps1 -Strict
```

**注意**：改 `sys_oss_config` 后必须重启 ruoyi-admin 或调用 changeStatus 刷新 Redis 默认键。详见 handoff MinIO 章节 + docker-compose 注释。

---

## 2.6 其他发版前检查（P0 稳定、解析监控）

## 3. 发版前复制检查表

| # | 检查项 | 说明 |
|---|--------|------|
| 1 | 工作目录 | `cd` 到 `RuoYi-Vue-Plus-5.X` |
| 2 | 后端 | `ruoyi-admin` 已启动，`BaseUrl` 正确 |
| 3 | `mysql` CLI | 可连主库与从库 |
| 4 | `$env:RPM_MYSQL_PWD` | 仅通过环境变量注入 |
| 5 | 库名 | 通常 `ry_vue_5.x` + `rpm_research_project` |
| 6 | 新环境主库 | 按 `script/sql/rpm_main_safe_bootstrap_order.sql` 顺序 `SOURCE` |
| 7 | 新环境从库 | 按 `script/sql/rpm_slave_safe_patches_order.sql` |
| 8 | 角色权限 | `rpm_workflow_task_permission_patch.sql` → `rpm_role_permission_bind_patch.sql` → `rpm_permission_consistency_check.sql` |
| 8a | 过程记录菜单 | 新环境：`rpm_project_process_trace_menu_patch.sql`（1920~1922）；旧环境升级：`rpm_process_record_menu_patch.sql` |
| 8b | 二期菜单 | 终止 `1940~1943`、归集报批 `1945~1948`（见 handoff 二期缺口节） |
| 9 | P0 门禁 | §2.1 全量 `exit 0` |
| 10 | API 串行验收 | §4 命令 `exit 0` |
| 11 | 手工验收 | [`rpm_lifecycle_acceptance.md` §3](rpm_lifecycle_acceptance.md) 步骤 1~9 |

---

## 4. 主库 / 从库巡检 SQL

| 脚本 | 库 | 用途 |
|------|-----|------|
| `script/sql/rpm_inspection_main.sql` | 主库 | 流程发布、`gate_*` 门禁、菜单权限样本 |
| `script/sql/_verify_rpm_patches.sql` | 主库 | 结题按钮等补丁核验 |
| `script/sql/rpm_permission_consistency_check.sql` | 主库 | 角色-权限一致性 |
| `script/sql/rpm_inspection_phase1_role_smoke.sql` | 主库 | B1~B4 角色冒烟 |
| `script/sql/_health_check_slave.sql` | 从库 | 表存在性、样本计数 |

**gate_* 判定**（`rpm_inspection_main.sql` 末尾）：

- `gate_flow_publish_count` = PASS：三条 `rpm_*` 流程均已发布
- `gate_user_task_form_path` = PASS：非开始/结束节点已配置 `form_path`
- `gate_workflow_perms_exist` = PASS：`workflow:task:list/approve/monitor/start` 齐全

---

## 5. 自动化回归命令（值班标准）

### 5.1 只读 API 串行验收（日常推荐）

```powershell
cd RuoYi-Vue-Plus-5.X
.\script\shell\rpm_api_serial_acceptance.ps1 -BaseUrl 'http://127.0.0.1:8080'
```

### 5.2 在研模块冒烟

```powershell
.\script\shell\rpm_inprogress_module_smoke.ps1 -BaseUrl 'http://127.0.0.1:8080' -ProjectId 400003
```

含预算明细 CRUD（`applyTable` 路径）时：

```powershell
.\script\shell\rpm_inprogress_module_smoke.ps1 -BaseUrl 'http://127.0.0.1:8080' -ProjectId 400003 -IncludeBudgetItemCrud
```

含预算执行金额校验（发生金额 ≤0 → `520212`）时：

```powershell
.\script\shell\rpm_inprogress_module_smoke.ps1 -BaseUrl 'http://127.0.0.1:8080' -ProjectId 400003 -IncludeBudgetExecutionValidation
```

### 5.3 阶段二 submit 异常三件套

```powershell
.\script\shell\rpm_phase2_e2e_submit_http.ps1 -BaseUrl 'http://127.0.0.1:8080'
```

### 5.4 阶段二工作流（写库，联调库专用）

```powershell
# 状态变更：默认驳回+撤销
.\script\shell\rpm_phase2_e2e_workflow_http.ps1 -BaseUrl 'http://127.0.0.1:8080'
# 字段变更：默认驳回+撤销
.\script\shell\rpm_phase2_e2e_change_workflow_http.ps1 -BaseUrl 'http://127.0.0.1:8080'
```

### 5.5 过程记录专项冒烟

```powershell
.\script\shell\rpm_process_record_smoke.ps1 -BaseUrl 'http://127.0.0.1:8080' -ProjectId 490003
.\script\shell\rpm_process_record_role_smoke.ps1 -BaseUrl 'http://127.0.0.1:8080' -ProjectId 490003
```

权限口径：`rpm:processRecord:query`（业务角色可读）；`rpm:processRecord:edit`（仅超管可导出）。菜单 **1920** 过程记录 / **1921** query / **1922** edit。

### 5.6 结题后只读链路（步骤 9 自动化辅助）

```powershell
.\script\shell\rpm_lifecycle_readonly_smoke.ps1 -BaseUrl 'http://127.0.0.1:8080' -ProjectId '<已结题或演示项目ID>'
```

### 5.7 运维交付包（docs/script 不进 Git 时）

```powershell
.\script\shell\rpm_pack_deployment_assets.ps1
# 输出：dist/rpm-deployment-assets.zip
```

### 5.8 单元测试

```powershell
mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false "-Dsurefire.failIfNoSpecifiedTests=false"
```

---

## 6. 常见故障 → 定位 → 修复

| 现象 | 优先排查 | 处理方向 |
|------|----------|----------|
| 登录 500 / `SaJwtException` 签名无效 | Redis 中历史 JWT | 已修复：`UserActionListener` 踢旧 token 时 best-effort 删 Redis；仍失败则清 `sys_user_online` / 重启 Redis |
| 登录 `MismatchedInputException` | 前端加密 body | dev 关闭 `api-decrypt`；或 `AuthController` 兼容明文 |
| 待办「办理」白屏 | 节点 `form_path` 为空 | 执行 `rpm_workflow_rpm_form_path_patch.sql`；`rpm_*` 流程前端会回退统一办理页 |
| 待办无「审批」按钮 | 缺 `workflow:task:approve` | `rpm_workflow_task_permission_patch.sql` + `rpm_role_permission_bind_patch.sql`，重新登录 |
| 403 菜单不可见 | 菜单/角色未绑定 | `rpm_role_permission_bind_patch.sql`；核对 [`rpm_role_permission_matrix.md`](rpm_role_permission_matrix.md) |
| 流程发起失败 | `flow_definition.is_publish=0` | 流程设计器发布；查 `rpm_inspection_main.sql` |
| 字段变更脚本 520107 | 从库 `change_status=APPROVING` 残留 | `UPDATE rpm_project_change SET change_status='REJECTED' WHERE ...`（联调库） |
| 中文 SQL 乱码 | PowerShell 管道编码 | `cmd /c "chcp 65001>nul && mysql ... --default-character-set=utf8mb4 DB < xxx.sql"` |
| MySQL Too many connections | 连接池 / 并发脚本 | 调 `max_connections`（建议 ≥151）；`application-dev.yml` Hikari `maxPoolSize: 20` × 双数据源；脚本间串行执行；`-Phase1RoleGate` 失败时先 `SHOW STATUS LIKE 'Threads_connected'` |
| 预算明细 POST 大类科目 | 返回 `code=500` 易误判为系统错误 | 须走 `PUT /applyTable`；单条 `POST` 对 `D01` 等大类返回 **`520201`** |
| 预算执行金额 ≤0 | 前端提示不明确 | 返回 **`520212`**（发生金额须大于 0） |
| 申报预算已锁定 | 修改被拒绝 | 返回 **`520230`** |

### 6.1 在研模块业务错误码速查（`5201xx` ~ `5209xx`）

**项目不存在**统一 **`520109`**（`RpmApprovalErrorMessages`）。

| 码段 | 域 | 代表码 | 场景 |
|------|-----|--------|------|
| 5202xx | 经费 | 520201 | 预算明细大类须走 `PUT /applyTable` |
| 5202xx | 经费 | 520212 | 发生金额须大于 0 |
| 5202xx | 经费 | 520230 | 申报预算版本已锁定 |
| 5203xx | 里程碑 | 520304 | 里程碑状态非法 |
| 5204xx | 成果 | 520405 | 成果类型无效 |
| 5205xx | 填报 | 520506 | 填报类型无效（仅 MONTHLY/PHASE） |
| 5206xx | 材料 | 520603 | 材料类型无效或已停用 |
| 5207xx | 守卫 | 520701 | 非在研状态不可写业务 |
| 5207xx | 守卫 | 520703 | 已完结禁止写业务 |
| 5207xx | 守卫 | 520711 | 已结题/归档不可改材料 |
| 5208xx | 生命周期 | 520810 | 仅草稿可提交预申报 |
| 5209xx | 申报配置 | 520901 | 申报计划不存在 |
| 5209xx | 申报配置 | 520921 | 未关联申报计划 |
| 5201xx | 审批 | 520118 | 申报阶段筛选参数无效 |

完整定义见 `RpmApprovalErrorMessages`、`RpmBudgetErrorMessages`、`RpmMilestoneErrorMessages`、`RpmAchievementErrorMessages`、`RpmPeriodRecordErrorMessages`、`RpmProjectFileErrorMessages`、`RpmProjectGuardErrorMessages`、`RpmProjectLifecycleErrorMessages`、`RpmApplyConfigErrorMessages`。

---

## 7. 发布前准入门槛

- [ ] `rpm_p0_guard.ps1` 全量 **exit 0**
- [ ] `rpm_api_serial_acceptance.ps1` 全量（非 QuickMode）**exit 0**
- [ ] 阶段二 E2E 脚本（submit + workflow + change）**exit 0**
- [ ] `mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false` 通过
- [ ] 主库 `gate_*` 三项均为 PASS
- [ ] 超管手工验收 [`rpm_lifecycle_acceptance.md` §3](rpm_lifecycle_acceptance.md) 步骤 1~9 已登记
- [ ] 前端发版前清单 [`rpm_fe_workflow_regression_checklist.md`](rpm_fe_workflow_regression_checklist.md) 已打勾

---

## 8. 阶段一 RoleHttpSmoke 环境修复

若 HTTP 冒烟账号重复或从库缺 `sys_role_dept`：

```powershell
# 主库 + 从库分别按 script/sql/rpm_phase1_http_smoke_env_fix_patch.sql 注释执行
```

推荐环境变量切换到 `rpm_*_u1` 账号（见 handoff「阶段一 RoleHttpSmoke 环境修复」）。

---

## 修订记录

| 日期 | 说明 |
|------|------|
| 2026-05-19 | 补充 §6.1 经费域 `5202xx` 错误码速查；覆盖执行/申报/主表 |
| 2026-05-19 | §6.1 扩展为 5202~5207 在研模块全码段速查 |
| 2026-05-19 | §6.1 增补 5208xx 生命周期域速查 |
| 2026-05-19 | §6.1 增补 5209xx 申报配置域 + 5201xx 审批补码 |
