# 科研项目角色权限矩阵（建议）

## 角色定义

- **科研专员**：填报与跟进本人/本部门项目
- **部门负责人**：审批办理、查看部门任务
- **科研管理员**：全局维护计划规则、流程监控与转派

## 建议权限分配

### 科研专员

- `rpm:project:list`
- `rpm:project:query`
- `rpm:project:add`
- `rpm:project:edit`
- `rpm:project:submitPre`
- `rpm:project:submitFormal`
- `rpm:milestone:list`
- `rpm:milestone:query`
- `rpm:milestone:add`
- `rpm:milestone:edit`
- `rpm:milestone:remove`
- `rpm:budgetExec:list`
- `rpm:budgetExec:query`
- `rpm:budgetExec:add`
- `rpm:budgetExec:edit`
- `rpm:budgetExec:remove`
- `rpm:achievement:list`
- `rpm:achievement:query`
- `rpm:achievement:add`
- `rpm:achievement:edit`
- `rpm:achievement:remove`
- `rpm:budget:list`
- `rpm:budget:query`
- `rpm:budget:add`
- `rpm:budget:edit`
- `rpm:budget:remove`
- `rpm:budgetItem:list`
- `rpm:budgetItem:query`
- `rpm:budgetItem:add`
- `rpm:budgetItem:edit`
- `rpm:budgetItem:remove`
- `workflow:task:list`

### 部门负责人

- 科研专员全部权限
- `workflow:task:approve`
- `rpm:approval:list` / `rpm:approval:query` / `rpm:approval:approve`（审批管理页）

### 科研管理员

- 部门负责人全部权限
- `rpm:plan:list`
- `rpm:plan:query`
- `rpm:plan:add`
- `rpm:plan:edit`
- `rpm:plan:remove`
- `rpm:rule:list`
- `rpm:rule:query`
- `rpm:rule:add`
- `rpm:rule:edit`
- `rpm:rule:remove`
- `workflow:task:monitor`
- `workflow:task:start`（仅需要后台直接发起流程时授予）

## 高权限控制原则

- 仅“负责人/管理员”具备 `workflow:task:approve`
- 仅“管理员”具备 `workflow:task:monitor`
- 计划/规则维护权限（`rpm:plan:*`、`rpm:rule:*`）仅管理员保留

## 上线前核对

1. **必须先**执行：`script/sql/rpm_workflow_task_permission_patch.sql`（补齐 workflow 菜单 perms 与按钮；未执行则 bind 绑不到 `workflow:*` 菜单行）
2. 再执行角色绑定（二选一组合即可，勿跳过 workflow 补丁）：
   - 首次初始化：`script/sql/rpm_role_permission_seed.sql`
   - 存量/增量补丁：`script/sql/rpm_role_permission_bind_patch.sql`（已含 `workflow:task:approve/monitor/start` 显式兜底 + **`rpm:approval:*` 对负责人/管理员**）
   - 审批专项补丁 `rpm_approval_role_permission_bind_patch.sql` 与 bind_patch 文末段重复，可单独补跑做幂等修复
3. 执行核验：`script/sql/rpm_permission_consistency_check.sql`（含 workflow、在研模块、`rpm:approval:*` 与变更/填报等扩展段）
4. 在角色管理中按本矩阵配置/复核权限
5. 用三个测试账号分别验证：
   - 专员：只能提交，不能审批
   - 负责人：可审批，不能全局监控转派
   - 管理员：可全功能

## 阶段一门禁（建议命令）

1. **菜单/权限门禁（B1~B4）**
   - `.\script\shell\rpm_quick_selftest.ps1 -SkipHttp -MysqlDb 'ry_vue_5.x' -Strict -RoleSmoke`
2. **流程与 form_path 固化门禁（gate_*）**
   - `.\script\shell\rpm_quick_selftest.ps1 -SkipHttp -MysqlDb 'ry_vue_5.x' -Strict -MainInspection`
3. **联合门禁（推荐）**
   - `.\script\shell\rpm_quick_selftest.ps1 -BaseUrl 'http://127.0.0.1:8080' -MysqlDb 'ry_vue_5.x' -Strict -RoleSmoke -MainInspection`

> 执行前设置：`$env:RPM_MYSQL_PWD='<主库密码>'`。  
> 若 `gate_user_task_form_path=FAIL`，说明流程节点仍依赖前端回退，需在流程设计器把非开始/结束节点补齐 `form_path`。

