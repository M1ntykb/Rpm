# 科研项目连续办理 Implementation Plan

> **For agentic workers:** 使用当前多代理分工执行，每个纵切片完成后定向验证，最后集成审查；不执行 Git 提交。

**Goal:** 在已有科研项目闭环中减少菜单跳转、重复填写和补正往返。

**Architecture:** 扩展现有项目详情与申报工作区，复用业务页面；后端共享预检规则，补正和报告来源明确持久化。

**Tech Stack:** Vue 3 / Element Plus / TypeScript / Spring Boot / MyBatis Plus / MySQL / Vitest / JUnit。

**Spec:** `docs/superpowers/specs/2026-10-28-rpm-continuous-workspace-design.md`

## Global Constraints

- 保留所有现有用户改动，不创建提交。
- 申报预算与执行预算保持分离，历史成员快照不被实时档案覆盖。
- 旧业务接口兼容，查询与写入权限沿用，长整型 ID 在前端保留字符串。
- 并行审核、财务导入对账、DOI 待认领不进入本轮。

## Review Focus

- 切换项目和关闭详情时，表单不得残留其他项目数据。
- 无权限的嵌入面板不得调用对应接口。
- 补正不能因审批/提交失败而误变状态。
- 报告预览不得落库，来源范围必须包含跨年边界且限定当前项目。
- 上期人员设备复用不得带入旧工时或数量，启动重复确认不得重复插入。

## Task 1：项目内办理（workspace agent）

- [x] 扩展详情与材料、经费执行、过程追踪、成果页的嵌入契约，进展页由 Task 3 提供。
- [x] 按真实权限懒加载，保存后刷新概览；跨办理页使用事件。
- [x] 测试项目上下文解析、导航映射与权限过滤；定向 ESLint、类型检查及构建。

## Task 2：结构化补正（correction agent）

- [x] 新增补正表迁移、领域/服务/API，记录提交轮次、范围、意见和项目快照。
- [x] 手工审批与 RPM 工作流退回均接入真实审批事件，提供范围编辑与历史读取。
- [x] 测试权限、输入界限、轮次及事务内状态更新，申报工作区由根接入查询定位。

## Task 3：执行预填（execution agent）

- [x] 增加报告期预览、来源快照、上一期复用和原子保存接口；保留旧接口。
- [x] 进展页支持嵌入和确认草稿，启动草案面板支持预览/确认现有里程碑。
- [x] 测试跨年区间、来源隔离、只读预览、旧投入清零和重复启动确认。

## Task 4：连续申报与预检（root）

- [x] 保存后保留项目ID并留在工作区，提供保存继续、预检、提交操作。
- [x] 共享规则预检返回全量问题，现有规则增加 MATERIAL_REQUIRED，分类/阶段配置沿用。
- [x] 嵌入项目材料补齐与补正历史，问题定位现有表单分区。
- [x] 集成新增语言模块、提交后补正状态更新；完成前后端定向验证与审查。

## 集成验证

- [x] 受影响前端文件 ESLint、Vitest、vue-tsc、生产构建。
- [x] Java 21 下运行 RPM 测试及模块编译，明确区分既有失败与本轮失败。
- [x] 检查数据库迁移可重复执行及所需部署顺序，记录未验证的运行条件。


## 验证记录（2026-10-29）

- 前端 Vitest：8个测试文件，66项通过。
- 受影响前端文件 ESLint：通过；`vue-tsc --noEmit --pretty false`：通过。
- 前端 `npm run build:prod`：通过，3451个模块转换。首次构建遇到Windows用户临时目录文件占用，改用进程级 `TEMP/TMP=node_modules/.cache/rpm-build-temp` 后通过，没有修改系统环境变量。构建保留现有CSS属性/大分包警告。
- Java 21 全模块关联回归：`mvn -pl ruoyi-modules/ruoyi-rpm -am test -DskipTests=false -Dtest=Rpm*Test,Workflow*Test -Dsurefire.failIfNoSpecifiedTests=false -DfailIfNoTests=false`，RPM 509项，失败0、错误0、跳过6；关联工作流4项通过。
- 最后修正预检实体的租户上下文及问题定位后，重新执行预检控制器、规则、材料和项目事务写路径27项定向测试，全部通过。
- `git diff --check`：通过。
- 两份迁移脚本完成可重复执行方式及发布顺序复核；尚未在现有数据库执行，也未开展连接数据库的真实账号浏览器联调。自动检查通过不表示已上线。
- 未创建提交或推送。

交付与业务验收步骤：`docs/research/2026-10-29-rpm-phase1-implementation.md`。
