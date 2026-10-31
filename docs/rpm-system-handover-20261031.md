# RPM 系统交接说明（2026-10-31）

> 面向同事接手的精简交接文档。详细会话流水见 `backend/docs/rpm_session_handoff5.md`；连续办理设计见 `docs/superpowers/specs/2026-10-28-rpm-continuous-workspace-design.md`；第一批交付验收见 `docs/research/2026-10-29-rpm-phase1-implementation.md`。
>
> **禁止**把密码、哈希、Token、带凭据的 JDBC/URL、AES 密钥写入本文件或任何已跟踪文件。本机口令仅见 gitignore 路径 `backend/script/keys/local-env-accounts.md`。

## 系统概述

科研项目管理系统（RPM / Research Project Management）基于 RuoYi-Vue-Plus 5.X，覆盖标准项目与开放/合作专项的申报、审批、立项执行、经费/里程碑/成果、结题归档全生命周期，并与 Warm-Flow 工作流及 Outbox 可靠起流集成。

当前主线能力（相对 2026-09 已合入基线 `c0e5efb` 之后工作区落地，本提交一并入库）：

- **连续办理工作区**：项目详情内按权限嵌入材料、进展、经费执行、成果、过程追踪等，减少反复选项目与菜单跳转。
- **申报连续填写与预检（applyCheck）**：草稿保存后留在工作区；只读预检一次返回计划/字段/材料/前置流程缺项；规则类型含 `MATERIAL_REQUIRED`。
- **结构化补正（correction）**：退回时持久化字段/材料范围、意见与项目快照；独立表 + 工作流/手工审批接入；历史可查。
- **周期报告预填（period prefill）**：起止月预览草稿（不落库），确认后事务保存正文与人员设备；上期复用清空旧工时/用量/工作内容；来源快照固定。
- **启动草案（startup）**：按项目周期预览开题/中期/结题里程碑，确认后写入，防重复。
- **Outbox / 流程加固**：首次投递 `next_retry_time` 语义修复；replay 范围；`FlowInternalBypassFlags` 剥离 HTTP 侧 `ignore`；租户起流修复等（详见 handoff5 近节）。
- **生命周期修复**：正常结题归档入口、详情附属权限韧性、专项读写归属、升类跨窗口办结、终止恢复清空结束日、OSS 上传超时/故障转移等。

## 技术栈与仓库

| 层 | 技术 |
| --- | --- |
| 后端 | Java 21、Spring Boot、MyBatis-Plus、Warm-Flow、多数据源（主库系统/工作流 + 从库科研业务） |
| 前端 | Vue 3、TypeScript、Element Plus（`plus-ui-ts`） |
| 存储 | MySQL、Redis、MinIO/OSS |
| 测试 | JUnit（`ruoyi-rpm` 等）、Vitest |

仓库根目录：`F:\Code\RuoYi-Vue-Plus-5.X`，分支 `master`。

主要目录：

- `backend/`：后端多模块；科研业务在 `backend/ruoyi-modules/ruoyi-rpm`
- `plus-ui-ts/`：前端
- `backend/script/sql/update/`：增量 SQL（含补正表、报告预填列等）
- `backend/script/keys/`：**本机密钥与账号清单（gitignore，勿提交）**
- `docs/`：设计/研究/本交接文档

## 已落地能力

### A. 连续办理第一批（2026-10-28～29）

计划任务 1～4 与集成验证已在文档中勾选完成（见 `docs/superpowers/plans/2026-10-28-rpm-continuous-workspace.md`）：

1. 项目内办理（workspace / 嵌入契约 `projectId?` + `embedded?`）
2. 结构化补正（`rpm_project_correction` 等）
3. 执行预填（周期报告预览/确认 + 启动草案）
4. 连续申报与预检（`RpmProjectApplyCheckController`、材料规则）

关键新增入口（示例）：

- 后端：`RpmProjectCorrectionController`、`RpmProjectStartupController`、`RpmProjectApplyCheckController`；周期记录服务增强；补正工作流 Handler
- 前端：`api/rpm/project/{correction,startup,applyCheck}.ts`；`StartupPlanPanel.vue`；`ProjectCorrectionEditor/History.vue`；工作区/语言包
- SQL：`backend/script/sql/update/rpm_project_correction.sql`、`update_rpm_period_report_prefill.sql`（可重复执行）

### B. 2026-10-27～28 全生命周期验收相关修复（随本提交入库）

样本标准/开放/合作项目曾走通至归档；并修复专员预申报跨库事务、Outbox PENDING 认领、归档入口、详情附属 403 韧性、专项只读/写入归属、升类校验与跨窗口办结、终止恢复日期、OSS 超时等。**不等于**全量验收完成——见下文「待完成项」。

### C. 更早已合入基线（master 历史）

升类闭环、开放/合作申报对齐、流程中心工作台与列表版式、OSS failover、流程租户根治、FIND 系列等，见 handoff5 与 git log（末次已推 tip 曾为 `c0e5efb`）。

## 待完成项

1. **迁移与发布顺序（必做）**：在科研业务从库依次执行补正表脚本与周期报告预填脚本后，再发布新后端/前端；勿先启新后端再补列。
2. **连续办理真实库联调**：迁移后用真实账号浏览器验收预检/补正/预填/启动八个场景（见 phase1 文档「业务验收场景」）；自动单测通过 ≠ 已上线。
3. **未覆盖验收**：历史补录全流程；科技委委员/主任独立账号与拓扑；真实跨租户/跨部门；批量审批部分成功隔离；预申报以外的驳回/撤销/重复提交；完整浏览器登录 UI 目视等。
4. **未做产品项（设计边界）**：并行专业审核、财务导入对账、DOI 待认领不在本轮。
5. **运维债**：生产口令轮换；本机→远端 MinIO 定期同步策略；部分菜单/SQL 补丁是否在目标库已执行需核对（如流程中心菜单、biz_ext 回填、管理员 list 权限 SQL 文件）。
6. **列表版式**：系统管理列表，以及经费（预算、执行、科目、总览）和成果（登记、归集）列表，已换成 `SearchPanel` + `ActionBar`。里程碑、合同、发票等其它业务列表仍是旧工具条。

## 注意事项

1. **密钥与环境**
   - 跟踪文档与 commit **不得**含密码/Token/AES/带凭据 URL。
   - 口令与本机环境清单：**仅** `backend/script/keys/local-env-accounts.md`（已 gitignore）。
   - 其它可能含敏感项的本地文件（勿提交、公开文档只作路径指针）：仓库根 `.env.local`；`.planning/rpm-lifecycle-20261027/.env`；`backend/docker/rpm-stack/.env`；`backend/docker/minio-sse/.env`（及同目录 `.env.example` 作模板对照）。
2. **双库**：系统/工作流在主库，科研业务多在从库；跨库读（如部门路由、数据权限）需注意 `@DS` / 独立只读事务，勿把业务事务绑错库。
3. **长整型 ID**：前端雪花 ID 保持字符串，禁止 `Number()` 丢精度。
4. **Outbox**：起流走 Outbox；排障看状态 PENDING/FAILED/DEAD 与人工 replay 权限；租户上下文在起流段不可整段 `TenantHelper.ignore`。
5. **申报预算 vs 执行预算**：保持分离；成员姓名职称等用当时快照，勿用实时档案覆盖历史。
6. **勿提交**：`backend/script/keys/**`、`backend/script/shell/.outbox_e2e_token.txt`、`*.log.err`、`.tmp-pr2/`、`.tmp-warm-inspect/`、任意 `.env`、scratch `.tmp*`；`.planning/` 默认勿当产品文档提交（常含本地证据/环境）。
7. **Git**：双远程推送；禁止 force-push；保留他人改动。

## 本地启动与使用说明

### 发布前 SQL（科研从库）

1. `backend/script/sql/update/rpm_project_correction.sql`
2. `backend/script/sql/update/update_rpm_period_report_prefill.sql`

### 后端

- 推荐本机脚本（自动对齐本地 Redis）：`powershell -ExecutionPolicy Bypass -File backend\script\shell\rpm_start_admin_local.ps1`
- 或 IDEA / `java -jar backend\ruoyi-admin\target\ruoyi-admin.jar`（profile `dev`）。JDK 与 Redis 口令等以 keys 清单「开发工具链 / 服务与端口 / Redis」为准。
- 默认 HTTP：`http://127.0.0.1:8080`

### 前端

```text
cd plus-ui-ts
npm install   # 首次
npm run dev   # 常见 http://127.0.0.1:80 或 Vite 5173，以本机配置为准
```

打包：`npm run build:prod`（Windows 若遇临时目录占用，可进程级改 TEMP/TMP 到项目缓存目录）。

### 使用路径速查

| 场景 | 入口提示 |
| --- | --- |
| 标准/专项申报 | 申报菜单 → 工作区连续保存/预检/提交 |
| 项目内办理 | 项目管理 → 详情 Tags-View → 嵌入进展/材料/经费/成果等 |
| 补正 | 审批退回后工作区查看范围与历史；补正组件 |
| 进展预填 / 启动 | 进展页区间预填确认；详情启动草案面板预览后确认 |
| 流程中心 | 我发起的 / 待审批 / 已审批 / 传阅 / 立项台账 |
| 归档 | 结题后科研管理员「确认归档」（权限 `rpm:projectArchive:confirm`） |

材料必需规则在「申报规则」配置：`MATERIAL_REQUIRED`，字段编码界面填 `project_material`，表达式为材料类型编码（如 `TASK_BOOK`）。

## 账号交接说明

**本文件不粘贴任何密码。**

完整本机/演示账号、库、Redis、MinIO、框架密钥与启动命令见（本机私有、已 gitignore）：

`F:\Code\RuoYi-Vue-Plus-5.X\backend\script\keys\local-env-accounts.md`

公开交接只需记住角色/用户名；口令打开上述文件「六、应用账户」等章节。常见演示角色包括（用户名以 keys 文件为准）：

| 角色用途 | 用户名（示例口径，以 keys 为准） |
| --- | --- |
| 超级管理员 | 见本机 keys 文件 |
| 科研管理员 `rpm_admin` | 见本机 keys 文件 |
| 科研专员等业务账号 | 见本机 keys 文件 |
| 监控/运维 | 见本机 keys 文件 |

若同事本机尚无该文件：从交接人拷贝整个 `backend/script/keys/`（勿入库），或对照同目录其它材料与 docker `.env.example` **本地**补全，**禁止**把口令写进 git 跟踪文档。

其它环境文件指针（含口令时仅本地使用）：`.env.local`；`.planning/rpm-lifecycle-20261027/.env`；`backend/docker/rpm-stack/.env`；`backend/docker/minio-sse/.env`。

## 远程仓库

| 远程名 | URL |
| --- | --- |
| origin（公司） | `http://172.16.17.101:8418/HK_developers/Research_projectmanagement.git` |
| github（镜像） | `https://github.com/M1ntykb/Rpm.git` |

分支：`master`。推送顺序建议：先 `git push origin master`，再 `git push github master`。无 force-push。

---

文档生成日期：2026-10-31（Asia/Shanghai）。会话细节以 `backend/docs/rpm_session_handoff5.md` 为准。
