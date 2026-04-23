# RPM 前端 · 工作流与选人器手工回归清单（选项 E）

用于发版前或合并涉及 **工作流任务页**、**RPM 业务页**、**UserSelect**、**权限/国际化** 时的快速手工核对。勾选即表示通过；失败请记页面、账号角色、控制台与网络请求路径。

---

## 1. 环境与账号

| # | 项 | 预期 |
|---|----|------|
| 1.1 | 浏览器无痕或清缓存后登录 | 无旧权限缓存干扰 |
| 1.2 | `admin` | 超管全菜单；待办/审批可兜底 |
| 1.3 | 科研角色（如 `rpm_manager` / `rpm_admin` / `rpm_specialist`） | 与阶段一菜单、按钮设计一致 |
| 1.4 | 语言切换 `zh_CN` / `en_US` | 无裸 key、占位符正常 |

---

## 2. 工作流任务列表（`plus-ui-ts/src/views/workflow/task/`）

对下列页面分别抽查：**列表加载**、**筛选**、**分页**、**办理/查看** 入口是否可用（无 403 且无白屏）。

| # | 页面文件 | 关注点 |
|---|----------|--------|
| 2.1 | `taskWaiting.vue` | 我的待办；`rpm_project_approval` 双路径提示；`formPath` 空时 `rpm_*` 跳转办理页 |
| 2.2 | `allTaskWaiting.vue` | 全部待办（管理员视角）；数据口径与权限说明 |
| 2.3 | `taskFinish.vue` | 已办列表与详情 |
| 2.4 | `taskCopyList.vue` | 抄送列表 |
| 2.5 | `myDocument.vue` | 我发起的；`rpm_*` 流程勿误传流程实例 id 为 `taskId` |

**办理页**：隐藏路由 `views/workflow/rpm/handle/index.vue`；`flowCode` 以 `rpm_` 开头且 `formPath` 为空时应能打开科研表单。

---

## 3. RPM 业务页（近期改动集中区）

| # | 页面 / 路径 | 关注点 |
|---|-------------|--------|
| 3.1 | `views/rpm/approval/manage/index.vue` | 审批列表、双路径、`formalApprovalChannel` 展示与操作一致 |
| 3.2 | `views/rpm/project/manage/index.vue` | 在研项目列表/筛选/项目选择器可见性 |
| 3.3 | `views/rpm/project/index.vue` | 入口与子路由正常 |
| 3.4 | `views/rpm/project/statusRequest/index.vue` | 状态变更申请提交、列表、与后端资格校验一致 |
| 3.5 | `views/rpm/project/changeRequest/index.vue` | 字段变更申请；重复提交应被接口层防抖或业务提示拦截 |

---

## 4. UserSelect（`plus-ui-ts/src/components/UserSelect/index.vue`）

| # | 项 | 预期 |
|---|----|------|
| 4.1 | 在 RPM 表单中打开选人 | 弹窗/多选行为与父表单绑定正确 |
| 4.2 | 搜索、清空、回显 | 与 `v-model` 或回调约定一致 |
| 4.3 | 无权限或跨部门数据 | 提示或空列表符合产品设计 |

---

## 5. 布局与权限缓存（若改动涉及）

| # | 项 | 预期 |
|---|----|------|
| 5.1 | `layout/components/AppMain.vue` | 多页签/keep-alive 与 RPM 表单无异常叠层 |
| 5.2 | `store/modules/permission.ts` | 动态路由与菜单刷新后 RPM、workflow 路由齐全 |
| 5.3 | `hooks/useDialog.ts` | 业务弹窗开关与 RPM 列表联动正常 |

---

## 6. 修订记录

| 日期 | 说明 |
|------|------|
| 2026-04-26 | 首版：工作流任务页 + RPM 核心页 + UserSelect 手工清单（对应计划选项 E） |
