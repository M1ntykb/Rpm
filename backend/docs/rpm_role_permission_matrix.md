# 科研项目角色权限矩阵（建议）

## 角色定义

- **科研专员**：填报与跟进本人/本部门项目
- **部门负责人**：审批办理、查看部门任务
- **科研管理员**：全局维护计划规则、流程监控与转派

## 本地演示 / 验收账号（主库 `ry_vue_5.x`，已 bcrypt 核验）


| 账号               | 角色    | 用户 ID | 密码       | 用途       |
| ---------------- | ----- | ----- | -------- | -------- |
| `admin`          | 超级管理员 | 1     | `123456` | 超管       |
| `rpm_specialist` | 科研专员  | 2001  | `123456` | 主演示 / 联调 |
| `rpm_manager`    | 部门负责人 | 2002  | `123456` | 主演示 / 联调 |
| `rpm_admin`      | 科研管理员 | 2003  | `123456` | 主演示 / 联调 |


> 冒烟专用账号（`rpm_*_t` / `rpm_*_u1`）及冒烟项目/OSS 已于 2026-07-15 清理；需要时再执行 `script/sql/rpm_phase1_smoke_test_users_seed.sql` 重建。清理脚本：`docs/superpowers/sql/cleanup_rpm_smoke_data.sql`。



## 建议权限分配

> 三角色侧栏修复 / 全员可查：`docs/superpowers/sql/rpm_all_roles_menu_visibility_fix.sql`  
> 专员专项重置：`docs/superpowers/sql/rpm_specialist_role_menu_reset.sql`  
> 规格：`docs/superpowers/specs/2026-07-15-rpm-specialist-permission-design.md`



### 共同原则（三角色）

- **菜单可见**：父目录 `科研管理(1700)` / `科研经费(1850)` / `科研成果(1860)` / `项目变动申请(1930)` / `我的任务(11618)` 三角色必绑；缺父目录会导致侧栏只剩「我的任务」。
- **全员可查**：各 RPM 业务模块至少具备 `*:list` / `*:query`（计划、规则、归档、成果门户、归集等均可查看）。
- **数据范围**：个人申报**草稿**仅本人可见（业务层数据权限）；已提交/在研等资料按模块对角色开放查询。
- **写/批分离**：提交与填报给专员+；审批给负责人/管理员；计划规则写与流程监控仅管理员。



### 科研专员（一线：可查 + 填报提交）

- 全员可查基线 + 父目录
- 写：项目申报/提交、里程碑、过程记录、月度填报、预算与执行、材料、成果登记、变动/验收/终止**申请**
- 计划/规则/归档：**只读**（无 add/edit/confirm）
- 流程：待办/已办/抄送/我发起的（可撤销）；**无** approve / monitor / 审批管理台



### 部门负责人

- 专员全部能力
- 父目录含 `审批管理(1780)`
- `workflow:task:approve` + `rpm:approval:*` + 各业务 `*:approve`
- **无** `workflow:task:monitor`



### 科研管理员

- 负责人全部能力
- 计划/规则维护写权限、归档确认/补全、成果发布/归集导出等
- `workflow:task:monitor`



## 高权限控制原则

- 仅“负责人/管理员”具备 `workflow:task:approve` 与各业务 `*:approve`
- 仅“管理员”具备 `workflow:task:monitor`、计划/规则写、归档确认
- 侧栏异常时优先检查是否绑定父菜单 1700/1850/1860/1780



## 上线前核对

1. **必须先**执行：`script/sql/rpm_workflow_task_permission_patch.sql`（补齐 workflow 菜单 perms 与按钮；未执行则 bind 绑不到 `workflow:`* 菜单行）
2. 再执行角色绑定（二选一组合即可，勿跳过 workflow 补丁）：
  - 首次初始化：`script/sql/rpm_role_permission_seed.sql`
  - 存量/增量补丁：`script/sql/rpm_role_permission_bind_patch.sql`（已含 `workflow:task:approve/monitor/start` 显式兜底 + `rpm:approval:*` **对负责人/管理员**）
  - 审批专项补丁 `rpm_approval_role_permission_bind_patch.sql` 与 bind_patch 文末段重复，可单独补跑做幂等修复
3. 执行核验：`script/sql/rpm_permission_consistency_check.sql`（含 workflow、在研模块、`rpm:approval:*` 与变更/填报等扩展段）
4. 在角色管理中按本矩阵配置/复核权限
5. 用三个测试账号分别验证（口令见上文「本地演示 / 验收账号」）：
  - 专员（`rpm_specialist` / `123456`）：只能提交，不能审批
  - 负责人（`rpm_manager` / `123456`）：可审批，不能全局监控转派
  - 管理员（`rpm_admin` / `123456`）：可全功能



## 阶段一门禁（建议命令）

1. **菜单/权限门禁（B1~B4）**
  - `.\script\shell\rpm_quick_selftest.ps1 -SkipHttp -MysqlDb 'ry_vue_5.x' -Strict -RoleSmoke`
2. **流程与 form_path 固化门禁（gate_*）**
  - `.\script\shell\rpm_quick_selftest.ps1 -SkipHttp -MysqlDb 'ry_vue_5.x' -Strict -MainInspection`
3. **联合门禁（推荐）**
  - `.\script\shell\rpm_quick_selftest.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -Strict -RoleSmoke -MainInspection`

> 执行前设置：`$env:RPM_MYSQL_PWD='<主库密码>'`。  
> 若 `gate_user_task_form_path=FAIL`，说明流程节点仍依赖前端回退，需在流程设计器把非开始/结束节点补齐 `form_path`。

