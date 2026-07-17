# 科研专员角色权限调整

- 日期：2026-07-15
- 状态：已确认（方案 C）
- 角色：`rpm_specialist`（role_id=2001）

## 1. 目标

将科研专员定位为**一线科研人员**：能完成申报与过程填报，不能做审批/规则维护等管理动作；可只读查看申报计划与历史项目资料。

## 2. 边界决策

| 项 | 决策 |
|----|------|
| 申报计划 | 只读：`rpm:plan:list` + `rpm:plan:query` |
| 申报规则 | 不授予 |
| 历史项目归档 | 只读：`list` + `query`（可看资料，不可新增/确认/删除） |
| 撤销已有申请 | 保留「我发起的」+ `workflow:task:start`；撤销接口无额外 perms |
| 终止申请 | 允许：`rpm:terminate:list/query/add` + `rpm:project:submitTerminate`；无 approve |
| 审批 / 流程监控 | 不授予 |

## 3. 能力白名单（业务）

- 父目录：科研管理、科研经费、科研成果、项目变动申请、我的任务
- 项目申报 / 项目管理跟进（含预申报、正式申报、结题申请；不含删除项目、不含审批）
- 里程碑、过程记录（含 edit）、月度阶段填报
- 预算 / 明细 / 执行 / 经费看板查询
- 项目材料上传下载、成果登记（不含发布门户、归集管理）
- 验收评审申请（不含 approve）
- 字段/人员变更、状态变更提交（不含 approve）
- 我的待办 / 已办 / 抄送 / 我发起的（可撤销）
- 流程定义图 / 进度图只读：`workflow:definition:list/query` + 过程记录查看流程图（无 `workflow:definition:edit`）
- 文件上传按钮 `system:oss:upload`（材料上传依赖）

## 4. 落地

- SQL：`docs/superpowers/sql/rpm_specialist_role_menu_reset.sql`（先清后绑，幂等）
- 同步：`rpm_role_permission_matrix.md`、`script/sql/rpm_role_permission_bind_patch.sql` 专员段
- 终止申请菜单 `1940` 对侧栏可见（`visible=0`）

## 5. 非目标

- 不做数据范围（本部门）改造；草稿仅本人可见仍依赖现有业务数据权限

## 6. 续：三角色侧栏（2026-07-15）

负责人/管理员曾缺父目录 `1700/1850/1860/1780`，子菜单已绑但侧栏不显示。  
已用 `docs/superpowers/sql/rpm_all_roles_menu_visibility_fix.sql` 修复，并落实「全员至少 list/query」。
