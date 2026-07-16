# RPM-EPIC-APPLYFORM-PDF M1 实现计划（PDF/OCR 申报表智能识别）

> **Epic**：RPM-EPIC-APPLYFORM-PDF  
> **M1 范围**：引入统一 `IApplyFormParser` 架构 + PDFBox 基础表格/文本提取（支持标准横向成员表 + 封面/正文 8 段），与现有 DOCX 能力 100% 兼容。  
> **前置**：`docs/epics/RPM-EPIC-APPLYFORM-PDF-design.md` 已评审通过（当前状态：planned，待评审）。  
> **参考**：`docs/RPM-ROADMAP-2026Q2Q3.md` 阶段二、现有 DOCX 实现（`RpmApplyForm*Parser.java`、`RpmApplyFormDocxStructureReader.java` 等）、`rpm_applyform_parse_smoke.ps1`。

**目标（M1 交付后）**  
- 后端：`POST /rpm/project/applyForm/parse/{projectId}` 支持 `.pdf`（仅草稿），返回结构与 DOCX 一致。  
- 架构：可插拔（Strategy + Factory），后续 OCR/AI 零侵入扩展。  
- 质量：单测 ≥3 个 Parser，新增冒烟脚本支持，lint 0，无回归。  
- 文档：plan + handoff 追加 + guide 更新 + epics 索引改为 implementing。

**架构总览（M1）**  
```
IApplyFormParser (接口)
├── RpmApplyFormDocxParser (适配现有逻辑)
└── RpmApplyFormPdfBoxParser (新增，pdfbox + 自定义 TableExtractor)

RpmProjectApplyFormParseServiceImpl
  @Autowired Map<String, IApplyFormParser> parsers;  // key = "docx" / "pdf"
  按后缀/魔数选择 → parse → 统一 Vo + parseNotes

Controller / 前端：mime 放行 + 按钮支持 .pdf
```

**技术选型（M1，简单可控）**  
- pdfbox 3.x（与框架 POI 版本对齐，`<optional>true</optional>`）。  
- 不立即引入 pdf2table 等重依赖，先用 pdfbox 内置 + 手工 TableExtractor（参考 DOCX StructureReader）。  
- 异常统一：`RpmApplyFormParseException`（5203xx）。

---

## 任务分解（可直接由工程师或子 Agent 执行，每步 2-10 分钟）

### Task 0: 环境准备与分支
- [ ] **Step 0.1** 创建特性分支  
  ```bash
  git checkout -b feature/rpm-applyform-pdf-m1
  ```
- [ ] **Step 0.2** 在 `docs/epics/plans/RPM-EPIC-APPLYFORM-PDF-plan.md` 顶部追加「评审结论」段（评审后填写日期/通过/调整）。

**提交**：`git commit -m "docs: 启动 PDF Epic M1 实现计划"`

### Task 1: 定义统一解析接口与支撑类（新文件）
**文件**：
- Create: `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/applyform/IApplyFormParser.java`
- Create: `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/applyform/ParseOptions.java`
- Create: `ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/applyform/RpmApplyFormParseException.java`

- [ ] **Step 1.1** 编写接口（含 javadoc）  
  ```java
  public interface IApplyFormParser {
      /** 是否支持该文件 */
      boolean supports(String filename, InputStream peek);
      /** 解析（流式，调用方负责关闭） */
      RpmApplyFormParseVo parse(InputStream in, ParseOptions opts) throws RpmApplyFormParseException;
  }
  ```
- [ ] **Step 1.2** 实现 `ParseOptions`（简单 record + Builder 风格，默认值）。  
- [ ] **Step 1.3** 实现受控异常（继承 ServiceException，携带 errorCode + parseNotes）。  
- [ ] **Step 1.4** 编写单元测试骨架（空实现测试 supports 返回 false 等）。

**测试文件**：Create `.../applyform/IApplyFormParserTest.java`（占位）。

**提交**：`git add ... && git commit -m "feat(rpm): 新增 IApplyFormParser 统一接口 + ParseOptions + 异常（M1 架构基础）"`

### Task 2: 让现有 DOCX 逻辑实现接口（适配，不破坏旧代码）
**文件**：
- Modify: `RpmApplyFormTemplateParser.java`（或新建适配器 `RpmApplyFormDocxParser.java`）
- Modify: `RpmApplyFormDocxStructureReader.java` / `RpmApplyFormMemberParser.java`（如有必要暴露静态方法）

- [ ] **Step 2.1** 新建或修改 `RpmApplyFormDocxParser` 实现 `IApplyFormParser`（委托给现有 TemplateParser + StructureReader）。  
- [ ] **Step 2.2** 保证向后兼容：旧静态方法保留，parse 行为 100% 不变（加单测断言）。  
- [ ] **Step 2.3** 运行相关单测：`mvn ... -Dtest=*ApplyForm*Test` 必须全绿。

**提交**：`git commit -m "refactor(rpm): 现有 DOCX 解析器实现 IApplyFormParser 接口（零行为变更）"`

### Task 3: 引入 PDFBox 依赖 + PDF Parser 骨架
**文件**：
- Modify: `ruoyi-modules/ruoyi-rpm/pom.xml`（pdfbox，可选依赖）
- Create: `RpmApplyFormPdfBoxParser.java`

- [ ] **Step 3.1** 在 pom 中添加（版本与框架对齐，optional + provided 讨论后决定）。  
  ```xml
  <dependency>
      <groupId>org.apache.pdfbox</groupId>
      <artifactId>pdfbox</artifactId>
      <version>${pdfbox.version}</version>
      <optional>true</optional>
  </dependency>
  ```
- [ ] **Step 3.2** 实现 `RpmApplyFormPdfBoxParser` 骨架（supports 识别 .pdf + PDF 魔数；parse 抛出 "M1 待实现" 异常 + 友好 parseNotes）。  
- [ ] **Step 3.3** 编写单测：`RpmApplyFormPdfBoxParserTest`（supports 正确识别/拒绝，parse 抛出预期异常）。

**提交**：`git commit -m "feat(rpm): PDFBox 依赖 + PdfBoxParser 骨架（supports + 占位异常）"`

### Task 4: Service 层路由改造（核心集成）
**文件**：
- Modify: `RpmProjectApplyFormParseServiceImpl.java`
- Modify: `IRpmProjectApplyFormParseService.java`（如需）

- [ ] **Step 4.1** 注入 `Map<String, IApplyFormParser> parsers`（Spring 会自动按 BeanName 或 Qualifier 注入）。  
- [ ] **Step 4.2** 在 parse 方法中：先按文件名后缀选择，失败则遍历 supports(peek 流)。  
- [ ] **Step 4.3** 保留原有草稿校验 + 权限 + MinIO 下载逻辑不变。  
- [ ] **Step 4.4** 新增/更新单测：`RpmProjectApplyFormParseServiceImplTest` 覆盖 docx + pdf 路由 + 回退逻辑。

**提交**：`git commit -m "feat(rpm): ParseService 集成 Map 路由 + PDF 选择逻辑"`

### Task 5: Controller / 权限 / 前端 mime 放行
**文件**：
- Modify: `RpmProjectApplyFormController.java`
- Modify: `plus-ui-ts` 相关页面（`rpm/project/apply/index.vue` 等） + i18n

- [ ] **Step 5.1** Controller 放行 `application/pdf`（或通配）。  
- [ ] **Step 5.2** 前端 FileUpload accept 增加 `.pdf`；"从申报附件识别填充" 按钮逻辑不变（后端已支持即自动可用）。  
- [ ] **Step 5.3** 更新前端错误提示（解析失败显示 parseNotes）。

**提交**：`git commit -m "feat(rpm): Controller + 前端支持 PDF mime 与识别入口"`

### Task 6: 脚本与集成门禁扩展
**文件**：
- Modify: `script/shell/rpm_applyform_parse_smoke.ps1`（新增 `-IncludePdfParse` 分支，使用脱敏 PDF 样表）
- Modify: `script/shell/rpm_integration_acceptance.ps1`（挂载 PDF 专项）

- [ ] **Step 6.1** 扩展冒烟脚本参数与验证块（PDF 路径作为参数，断言返回 Vo 关键字段非空）。  
- [ ] **Step 6.2** 在 integration 中添加调用（可用 `-SkipPdfParse` 跳过，供 CI）。  
- [ ] **Step 6.3** 更新 `docs/rpm_p0_runbook.md` 提及 PDF 解析专项。

**提交**：`git commit -m "test(rpm): 冒烟脚本与集成验收支持 PDF 解析"`

### Task 7: 测试夹具、单测完善、性能考虑
- [ ] **Step 7.1** 在 `src/test/resources/rpm/applyform/` 放入 1-2 个脱敏标准 PDF 样表（横向成员表 + 封面）。  
- [ ] **Step 7.2** 补充 3+ 单测用例（边界：空 PDF、大文件、格式错误）。  
- [ ] **Step 7.3** （可选 M1）大文件流式 + 超时（参考 OssClient upload timeout 模式）。

**提交**：`git commit -m "test(rpm): PDF 解析夹具 + 单测覆盖"`

### Task 8: 文档与交接闭环
- [ ] **Step 8.1** 更新 `docs/epics/README.md`：PDF Epic 状态改为 `implementing`，说明 M1 进行中。  
- [ ] **Step 8.2** 在 `docs/rpm_session_handoff.md` 文末追加「续接工作记录（日期）」：PDF M1 plan 落地、当前进度、剩余任务。  
- [ ] **Step 8.3** 更新 `docs/rpm_applyform_parse_guide.md` 增加 PDF 章节。  
- [ ] **Step 8.4** 运行全量 `mvn -pl ruoyi-modules/ruoyi-rpm -am test` 确认 130+ → 新增后仍 100% pass。

**提交**：`git commit -m "docs(rpm): PDF Epic M1 文档闭环 + handoff 追加"`

### Task 9: 最终验证与合并准备
- [ ] **Step 9.1** 本地 DryRun 冒烟（含 PDF 样表）。  
- [ ] **Step 9.2** 真浏览器抽查 3-5 个 PDF（记录截图）。  
- [ ] **Step 9.3** 准备 PR 描述（含设计链接、验收证据、回滚方案）。  
- [ ] **Step 9.4** 合并前执行 `rpm_p0_guard.ps1`（或等价）。

**提交**：`git commit -m "chore(rpm): PDF M1 最终验证与发版就绪"`

---

## 里程碑与门禁
- 设计评审通过 → 开始 Task 1。
- 所有单测绿 + 冒烟 exit 0 → 可提 PR。
- 浏览器抽查 + 3 角色权限验证 → 合并。
- 合并后更新 handoff「建议下一步」为 M2（OCR）规划。

## 风险与回滚
- pdfbox 冲突 → 立即 revert pom + 条件编译代码。
- 解析准确率低 → parseNotes 强提示 + 人工确认按钮（前端已有）。
- 性能问题 → 限流 + 大文件拒绝（>10MB 返回友好错误）。

## 参考与工具
- 现有 DOCX 代码：`ruoyi-modules/ruoyi-rpm/src/main/java/org/dromara/rpm/service/support/applyform/`
- 冒烟脚本：`script/shell/rpm_applyform_parse_smoke.ps1`
- 设计：`docs/epics/RPM-EPIC-APPLYFORM-PDF-design.md`
- 路线图：`docs/RPM-ROADMAP-2026Q2Q3.md`

---
**计划状态**：草稿（待设计评审确认后细化具体代码片段与样表）。  
**下一步第一动作**（评审后）：Task 0 + Task 1.1（接口定义）。

*本计划严格遵循项目 Epic 工作流 + 用户「简单可控、SOLID、TDD、小步提交」原则编写。*
