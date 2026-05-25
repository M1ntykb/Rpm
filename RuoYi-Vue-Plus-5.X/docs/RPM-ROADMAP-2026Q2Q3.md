# RPM 模块 2026 Q2-Q3 开发路线与实施方案规划

> **基于**：2026-05-25 工作内容（MinIO/OSS 附件全场景联调验收 + 申报表 DOCX 智能解析填充迭代）  
> **输入来源**：`RuoYi-Vue-Plus-5.X/docs/rpm_session_handoff.md`（末尾 2738-2997 行）、`docs/epics/README.md`（全部 Epic 已 done）、`docs/rpm_lifecycle_acceptance.md`、`docs/rpm_p0_runbook.md`、`docs/rpm_self_inspection_acceptance_report.md` 等  
> **用户确认优先级**：完整季度路线图（Q2 剩余 + Q3）；重点 1. DOCX 解析功能打磨收尾；2. 启动 PDF/OCR 新 Epic；3. MinIO 生产运维加固。

> 本文档由 AI 编码助手根据规划会话完整生成，作为 living document。后续执行结果、调整、复盘请直接追加更新本文件或通过 rpm_session_handoff.md 文末记录。规划原则与用户规则（20年经验PM+全栈工程师、简单可控方案、SOLID、文档先行、自动化门禁、增量交接）一致。

## 概述
基于框架 RuoYi-Vue-Plus 5.X 之上定制的 RPM（科研项目管理）模块，已完成 5 个外扩 Epic 全量交付 + 项目全生命周期验收 + 5-25 日 MinIO 附件闭环 + DOCX 草稿智能填充 MVP。  
下一步路线以「稳定生产就绪 + 申报入口体验升级」为核心，遵循「文档先行、Epic 规范、简单可控方案、自动化门禁、增量更新交接文档」原则，采用 SOLID 设计扩展解析能力，避免过度工程化。  
目标：Q2 底前完成 DOCX 功能 100% 可信 + MinIO 生产运维包 + PDF Epic 设计评审；Q3 完成 PDF MVP + 更多自动化 + 可选 AI 增强。

## 当前状态总结（2026-05-25 后）
- **已完成核心**（handoff 30-52 行 + epics）：项目申报全链路（草稿/预/正式/审批/在研/结题）、预算执行/里程碑/成果/材料/过程追溯、5 Epic（TIME/MSG/BUDVER/MTWF/TRACE-UI）、统一办理页、权限矩阵、首页统计。
- **5-25 最新交付**：
  - MinIO（桶 rpm、预签名 URL、avatar/申报附件/计划附件/材料全场景打通）、验收脚本（rpm_minio_oss_acceptance.ps1、rpm_attachment_minio_smoke.ps1、integration -IncludeMinio 13/13 pass）、前端 FileUpload 替换 + 头像刷新逻辑、dev/prod yml + 所有 DB SQL 补丁 + docker-compose 账号更新（handoff 2738-2890 行）。
  - DOCX 解析 MVP：POST /rpm/project/applyForm/parse/{projectId}（仅草稿）、封面+8段正文+成员表（职称/职务严格分列）、草稿免必填、RpmApplyFormDocxStructureReader + TemplateParser + MemberParser + TextExtractor（handoff 2893-2997 行；新增文件见 git status）。
- **遗留/待处理**（handoff 2992-2997 行，仅 4 项未划线）：
  1. 浏览器 UI 全字段回归（封面+正文+8人成员+预算表）。
  2. 样表 docx 纳入 src/test/resources 固定夹具。
  3. PDF/OCR 通道单独 Epic。
  4. 识别结果与 applyFormal 提交前校验规则对齐说明（草稿 vs 正式）。
- **已知风险**（p0_runbook + round2）：偶发 Too many connections；解析回退率需监控；生产 MinIO 桶策略与 access_policy 语义易混淆；新功能缺 E2E 夹具导致回归脆弱。
- **流程成熟度**：Epic 设计→评审→plan→实现→冒烟→更新 handoff（仅文末追加）已固化；P0 门禁脚本 rpm_p0_guard.ps1 + integration_acceptance.ps1 可用。

## 规划原则（指导所有方案选择）
- **简单可控优于高级方案**：DOCX 已用 docx4j/结构化表读（非 LLM），PDF 首选 Apache PDFBox + 表格提取库（非立即上云 OCR）；仅必要时加策略模式。
- **文档与可验证先行**：新 Epic 必须先有 design.md（参考 epics/ 下 5 个）；所有变更必须可被 rpm_integration_acceptance.ps1 或新 parse 专项脚本自动化验证。
- **SOLID + 设计模式**：解析器包（applyform/）继续用单一职责（Extractor/StructureReader/TemplateParser/MemberParser 分离）；新格式用 Strategy + Factory；OssClient 扩展预签名策略时开闭原则。
- **增量与安全**：解析仅作用于 apply_status=0 草稿；所有文件操作经 OSS 预签名 + 权限；DB 变更走 slave 读 + 幂等 SQL 补丁。
- **自动化门禁**：P0 脚本必挂载新能力；单测覆盖率目标 ≥90%（当前 ruoyi-rpm 130+/130+）；前端 E2E 用 Cypress/Playwright 覆盖关键 happy path。
- **交接可续接**：所有交付必须在 handoff 文末追加「续接工作记录（日期）」+「建议下一步」，保持 5-25 格式。

## 开发路线图（季度全景，甘特式阶段）
```mermaid
gantt
    title RPM 2026 Q2-Q3 路线图
    dateFormat  YYYY-MM-DD
    section 短期收尾 (5.26-6.10)
    DOCX UI回归+夹具+验证文档 :done, 2026-05-26, 5d
    MinIO生产运维加固+脚本增强 :active, 2026-05-26, 7d
    P0连接池+异常监控修复 :2026-05-28, 4d
    section 中期扩展 (6.11-7.31)
    PDF/OCR Epic 设计评审 :2026-06-11, 7d
    PDF/OCR MVP 实现+单测+冒烟 :2026-06-20, 20d
    解析器架构重构(Strategy) :2026-06-25, 10d
    section 长期演进 (8.1-9.30)
    PDF 生产验收+多格式扩展 :2026-08-01, 15d
    AI辅助解析试点(可选) :2026-08-15, 20d
    全模块 E2E 覆盖+性能基线 :2026-09-01, 15d
    Q3 发版准备+新Epic规划 :2026-09-20, 10d
```

## 阶段一：短期收尾与生产就绪（5.26 ~ 6.10，优先级最高）
**目标**：5-25 遗留 4 项 100% 关闭；MinIO 生产运维包落地；P0 稳定性达标；可发版置信度 ≥95%。

### 任务 1.1 DOCX 解析功能打磨收尾（用户首选）
- **1.1.1 浏览器 UI 全字段回归**  
  手动 + 扩展 `script/shell/rpm_applyform_parse_smoke.ps1`（新建）：覆盖「科研项目申报」弹窗 → 上传华北有色样表 → 勾选字段 → 覆盖/合并 → 保存 → 重新打开校验 8 段正文 + 8 成员（title/position 分列）+ 预算表（暂不自动）。  
  文件：`plus-ui-ts/src/views/rpm/project/apply/index.vue`（或 plan 相关）、`RuoYi-Vue-Plus-5.X/script/shell/rpm_applyform_parse_smoke.ps1`（新增）。  
  验证：截图 + 脚本 exit 0 + 手册更新至 `docs/rpm_lifecycle_acceptance.md` §1 草稿阶段。
- **1.1.2 样表 docx 固定夹具**  
  将 `%TEMP%\rpm_apply_sample.docx`（或本地副本）复制到 `ruoyi-modules/ruoyi-rpm/src/test/resources/rpm/applyform/科研项目申报表-科研项目管理系统.docx`；修改 `RpmApplyFormTemplateParserTest` / `RpmProjectApplyFormParseServiceImplTest` 使用 classpath 资源而非 temp。  
  文件：`ruoyi-modules/ruoyi-rpm/src/test/resources/...`（新增）、测试类修改。  
  验证：mvn test 仍 100% pass，无外部文件依赖。
- **1.1.3 草稿 vs 正式校验对齐文档**  
  在 `docs/rpm_applyform_parse_guide.md`（新建）或 handoff 追加说明：草稿跳过 @NotBlank / formRules（apply_status=0 占位值）；正式提交走 `RpmApplyValidationService` 全规则；parse 结果仅 merge 到 VO，提交前仍触发完整校验。  
  文件：`RuoYi-Vue-Plus-5.X/docs/rpm_applyform_parse_guide.md`（新增）；引用 `RpmProjectApplyFormParseServiceImpl.java:parseNotes`。
- **1.1.4 解析结果与 applyFormal 规则对齐说明**  
  更新 `RpmApplyValidationServiceImpl` Javadoc 或新增单元测试用例，证明 parse 后保存草稿不触发正式规则；正式提交时规则生效。  
  验证：新增单测 `testParseResultThenSubmitFormal_ShouldApplyFullRules`。

**完成标准**：4 个 handoff 2994-2997 项全部划线；UI 回归报告 + 夹具 PR 合入；无回归缺陷。

### 任务 1.2 MinIO / OSS 生产运维加固（用户首选）
- 更新 `docs/rpm_p0_runbook.md` §2.4 增加「生产 MinIO 健康检查」步骤（curl /minio/health/live + 桶策略审计脚本）。
- 增强 `script/shell/rpm_minio_oss_acceptance.ps1` 支持 `-Env prod`（读取 application-prod.yml oss 配置，验证 presign 86400s）。
- 在 `OssClient.java`（`ruoyi-common/ruoyi-common-oss`）增加 MinIO 专用 presign 策略日志 + 异常指标（若有 Micrometer）。
- docker-compose.yml 生产版注释「私有桶 + 预签名必选」警告。
- 发版门禁 `rpm_p0_guard.ps1` / `.github/workflows/rpm-p0-guard.yml` 挂载 `-IncludeMinio`。
- 文件：`RuoYi-Vue-Plus-5.X/docs/rpm_p0_runbook.md`、`script/shell/*.ps1`、`ruoyi-common/ruoyi-common-oss/src/main/java/org/dromara/common/oss/core/OssClient.java:matchingUrl`、`script/docker/docker-compose.yml`。
- 验证：生产演练脚本 exit 0 + 桶策略文档截图。

### 任务 1.3 P0 稳定性与监控增强
- 排查 round2 偶发 Too many connections：检查 HikariCP maxPoolSize / leakDetectionThreshold（application-dev/prod.yml）；增加 `docs/rpm_p0_runbook.md` §6 诊断命令（show processlist + 连接数监控）。
- 为新 parse API 增加错误码（5203xx）+ 结构化日志（parse success/fallback/error 计数，便于 Prometheus）。
- 文件：`ruoyi-admin/src/main/resources/application-*.yml`（Hikari 调优）、`RpmProjectApplyFormParseServiceImpl.java`（加 MeterRegistry）。
- 验证：高频冒烟 30min 无连接耗尽；parse 错误可观测。

**阶段一交付物**：更新后的 handoff（文末追加「2026-05-26~6.10 收尾记录」）、新/改脚本 3+、单测/夹具、runbook 补丁、P0 门禁增强。置信度可发版。

## 阶段二：中期扩展 - PDF/OCR Epic 启动与 MVP（6.11 ~ 7.31）
**目标**：按标准 Epic 流程完成「RPM-EPIC-APPLYFORM-PDF」设计评审 + MVP 落地；解析器架构升级为可插拔；申报入口支持常见 PDF 表格表单 80% 自动填充。

### 任务 2.1 设计文档与评审（必须先做）
- 新建 `docs/epics/RPM-EPIC-APPLYFORM-PDF-design.md`（参考 `RPM-EPIC-TRACE-UI-design.md` 结构）：
  - 背景：DOCX 覆盖率不足（扫描件/老 PDF 常见）；目标：支持 PDFBox 表格提取 + 可选 OCR 回退。
  - 架构：`ApplyFormParser` 接口 + `DocxParser` / `PdfTableParser` / `OcrFallbackParser`（Strategy）；`RpmApplyFormParseService` 注入 Map<String, Parser>。
  - 数据流：上传 ossId → 下载流 → 选择 Parser → 结构化（封面/正文/成员/预算）→ 返回 VO（与 DOCX 兼容）。
  - 风险：PDF 表格对齐不规则 → 回退文本 + 人工确认；OCR 准确率 85% 阈值。
  - 范围：M1 仅 PDF 文本+简单表格（无预算明细）；M2 加 OCR + 预算表；M3 AI 语义补全。
  - 验收：与 DOCX 相同 UI 入口；单测覆盖 3 种 Parser；冒烟脚本支持 -IncludePdfParse。
- 评审流程：@团队 + PM 评审 design → 批准后写 plan.md → 实现。
- 文件：`RuoYi-Vue-Plus-5.X/docs/epics/RPM-EPIC-APPLYFORM-PDF-design.md`（新建）。

### 任务 2.2 解析器架构重构 + PDF MVP
- 抽象 `IApplyFormParser`（parse(InputStream, ParseOptions) → RpmApplyFormParseVo）。
- 重构现有：`RpmApplyFormDocxTextExtractor` → 实现接口；新增 `RpmApplyFormPdfBoxParser`（用 pdfbox + pdf2table 或 自定义 TableExtractor）。
- ServiceImpl 用 `@Autowired Map<String, IApplyFormParser>` + 后缀/魔数路由。
- Controller / frontend 入口复用（「从申报附件识别填充」按钮支持 PDF）。
- 依赖：ruoyi-rpm/pom.xml 新增 `org.apache.pdfbox:pdfbox`（版本与框架对齐，避免冲突）。
- 单测：用真实 PDF 样表（脱敏后放入 test/resources）。
- 文件：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/applyform/IApplyFormParser.java`（新建）、`RpmApplyFormPdfBoxParser.java`（新建）、修改 `RpmProjectApplyFormParseServiceImpl.java`、`pom.xml`、`plus-ui-ts` 前端（mime 放行 pdf）。
- 验证：mvn test 130+ → 140+；冒烟脚本 pass；UI 端到端 PDF 上传→识别→保存成功率 ≥80%（人工抽 10 份）。

### 任务 2.3 其他中期支撑
- 完成 BUDVER M3 / TRACE M2 残留（如有）。
- 扩展 integration_acceptance.ps1 挂载 PDF parse 专项。
- 性能：大文件（>5MB docx/pdf）流式解析 + 超时控制（参考 oss upload-subscribe-timeout）。

**阶段二交付物**：Epic design + plan + MVP 代码 + 扩展测试 + 更新 handoff + 新 Epic 索引（epics/README.md）。

## 阶段三：长期演进与 Q3 规划（8.1 ~ 9.30）
**目标**：PDF 生产可用 + 多格式 95% 覆盖；可选 AI 试点；全模块可观测性 + 性能基线；为下一轮 Epic（设备/工时深化、外部系统集成）铺路。

- **PDF 生产验收**：真实业务 PDF 样表 50+ 份回归；准确率报告；OCR 阈值调优（若启用云 API，需合规评审：数据不出域）。
- **AI 辅助解析试点**（可选，低优先）：用本地 LLM（Ollama + qwen）或框架已有能力，对非结构化段落做语义提取；仅作为「建议填充」不自动 merge；成本/延迟评估。
- **架构演进**：解析结果置信度评分（规则匹配度 + LLM 置信）；统一「申报材料智能洞察」看板。
- **稳定性**：全链路链路追踪（SkyWalking）覆盖 parse 节点；Hikari 连接池监控告警。
- **流程**：Q3 初复盘本规划，输出 `docs/rpm_2026Q3_规划.md`；新 Epic 按 5 个已 done 模板继续。
- **文件**：`docs/epics/RPM-EPIC-APPLYFORM-PDF-design.md`（M2/M3 增补）、`ruoyi-rpm/pom.xml`（AI SDK 条件依赖）、`docs/rpm_self_inspection_acceptance_report.md`（更新自检结论）、`RuoYi-Vue-Plus-5.X/README.md`（可选：新增「RPM 定制模块」章节引用本规划）。

## 风险与缓解
- **PDF 表格提取不稳定**：缓解 - 结构化 + 文本回退 + 人工确认按钮；M1 范围控制在「标准横向表格」。
- **云 OCR 合规/成本**：缓解 - 默认本地 PDFBox，OCR 仅可选 flag + 预算审批；数据脱敏前置。
- **连接池/并发**：缓解 - P0 脚本 + 监控 + 连接数上限调优 + 从库只读分离（已部分做）。
- **团队交接断层**：缓解 - 强制 handoff 仅文末追加 + 本规划作为 living doc 每两周更新。
- **范围蔓延**：缓解 - 所有新需求走 Epic 设计评审；本规划外工作先记入 handoff「待确认」。

## 验证与交付标准（每阶段必过）
- 自动化：对应 smoke/integration 脚本 exit 0。
- 手动：关键 UI 截图 + 权限矩阵复核（3 角色）。
- 文档：handoff 追加记录 + 新 design/plan/roadmap md。
- 质量：单测 100% pass + 覆盖率不降；无 P0 缺陷。
- 门禁：`rpm_p0_guard.ps1 -IncludeMinio -IncludeApplyFormParse`（新增后）通过。

## 建议下一步第一动作（立即执行）
1. 在 `docs/` 下新建 `RPM-ROADMAP-2026Q2Q3.md`，将本规划内容完整拷贝并 git commit（作为 living doc）。
2. 启动任务 1.1.1：扩展/运行 applyform parse 冒烟脚本 + 浏览器 UI 抽查 1 个真实项目（projectId=20588...），记录结果到 handoff 文末。
3. 同步更新 `docs/epics/README.md` 索引，增加「RPM-EPIC-APPLYFORM-PDF」占位（planned）。
4. 若团队同意，安排 30min design 评审会议（议题：PDF Epic 范围 & 技术选型）。

## 任务分解（可直接分配给子 Agent 或自行执行）
- [ ] 任务 1.1.1：DOCX UI 回归 + 冒烟脚本扩展
- [ ] 任务 1.1.2：样表夹具 + 测试重构
- [ ] 任务 1.1.3 + 1.1.4：校验对齐文档 + 单测
- [ ] 任务 1.2：MinIO 生产加固（runbook + 脚本 + OssClient）
- [ ] 任务 1.3：P0 稳定性调优
- [ ] 任务 2.1：PDF Epic design.md 编写 + 评审
- [ ] 任务 2.2：解析器接口抽象 + PDFBox MVP
- [ ] 阶段三：AI 试点评估 + Q3 规划文档

## 反思与改进建议（按用户规则 §第三步）
**5-25 工作亮点**：MinIO 联调分层验证极完整（健康→配置→业务→前端刷新），DOCX 解析结构化 reader 设计优秀（解决行列错位根本原因），严格遵循「仅草稿可用 + 预签名安全」。
**存在问题**：
- 新功能 E2E 夹具缺失，导致「HTTP 等价验证通过」后仍需人工 UI 抽查（脆弱）。
- 解析回退场景缺少结构化日志与监控，生产问题难定位。
- 框架 README 未体现 RPM 定制价值，外部贡献者难快速理解业务模块。
- PDF/OCR 技术选型未在 5-25 前预判，导致临时决策风险。
**改进方式**（已纳入本规划）：
- 所有新解析/附件能力必须同步更新 smoke 脚本 + test/resources 夹具。
- 解析包增加统一 Metrics + 结构化异常（errorCode + parseNotes）。
- 创建 `docs/RPM-OVERVIEW.md` 汇总业务价值 + 架构图，链接本路线图；或在框架 README 末尾新增「RPM 科研项目管理定制模块」章节。
- 建立「新文档/脚本 必审」 checklist，放入 git commit template。
- 本规划每两周复盘一次，更新 handoff「建议下一步」并关闭已完成项。

**后续更新**：本规划落地后，追加至 `rpm_session_handoff.md` 文末「2026-05-25 路线规划」段落；所有阶段交付必须更新此文档。

---
**计划状态**：已通过用户问题确认（full_quarter + docx_polish/pdf_epic/minio_prod）。可立即进入执行或进一步细化某阶段 plan。建议使用 writing-plans skill 为阶段一创建详细 implementation plan（引用本文件）。
