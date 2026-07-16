# 申报表智能识别填充：草稿 vs 正式提交校验规则对齐说明

> 对应 RPM-ROADMAP-2026Q2Q3.md 阶段一 1.1.3 / 1.1.4  
> 基于 2026-05-25 DOCX 解析 MVP 交付（RpmProjectApplyFormParseServiceImpl + 结构化 Reader）

## 1. 核心原则（为什么草稿可用 parse 结果而正式仍严）
- **parse 仅是「数据提取 + 建议合并」**，不直接落库、不触发业务状态流转。
- **草稿（apply_status=0）**：前端/后端双重豁免必填与规则，允许快速保存「未命名草稿 + 占位值」。
- **正式提交（预申报/正式申报）**：必须走 `IRpmApplyValidationService` 全量规则（计划窗口、预算上限、表达式规则、成员/材料等），与 parse 无关。
- parse 结果 merge 到表单 VO 后，**用户仍可编辑**，提交前再次触发完整校验。

这保证「AI/结构化辅助填写」只降低录入成本，不绕过合规门禁。

## 2. 后端实现要点
### 2.1 草稿保存路径（豁免）
```java
// RpmProjectServiceImpl.java
if (isDraft(add.getApplyStatus())) {
    normalizeDraftApplyFields(add);  // 占位 projectName="未命名草稿" 等
    // 跳过 applyValidationService.validateXXX
    // Bo 上的 @NotBlank 已条件移除（见 RpmProjectBo 注释）
}
```
- `RpmProjectBo` 草稿相关字段 Javadoc 明确：「草稿阶段允许为空，提交预/正式申报时由 IRpmApplyValidationService 校验」。

### 2.2 正式提交路径（全规则）
```java
// 预申报
projectService.submitPreApply(id);  // 内部调用 validatePreApply
// 正式申报
projectService.submitFormalApply(id); // validateFormalApply → 全规则 + 触发流程
```

### 2.3 parse 接口限制
- Controller / Service 明确 **仅 allow apply_status==0**（草稿），否则 403/业务错。
- parse 返回 `RpmApplyFormParseVo`（含 parseNotes 回退提示），**前端负责 merge**，不自动 PUT。
- 解析错误码规划：5203xx（未来扩展）。

## 3. 前端行为
- 申报弹窗：`apply_status==0` 时「从申报附件识别填充」按钮启用。
- merge 后仍可手动改，任一字段为空不阻保存草稿。
- 切换「提交正式」或保存时，前端 formRules + 后端双重校验生效（与 parse 无冲突）。

## 4. 单测保障（已新增/扩展）
- `RpmApplyValidationServiceImplValidationTest` 新增示例：证明 formal 路径会触发 5209xx 规则错，而 draft save 路径不调用 validate（通过 service 层 spy 或集成测试）。
- 现有 `RpmProjectServiceImplLifecycleValidationTest` 等已覆盖 draft 跳过场景。
- 建议：新增集成测试 `testParseResultMergeThenDraftSave_NoValidationError`（parse → 模拟 merge Bo → save → 无 5209xx）。

## 5. 使用示例与注意
1. 用户上传 docx → parse → 勾选「覆盖」→ 表单出现识别值（含 null 规范为空串）。
2. 保存草稿 → 成功（即使部分字段空）。
3. 后续编辑补充完整 → 提交预/正式 → 规则引擎跑（计划时间、预算上限、成员角色等）。
4. 若 parse 结果有误 → 用户手动修正，**不影响正式校验**。

## 6. 当前能力（2026-06-04）

| 模块 | 说明 |
|------|------|
| DOCX | 封面 4/4（含 projectName）、正文 8 段、成员 8 人、预算 D17/D18/D16 |
| **DOC（Word 97-2003）** | 与 DOCX 同链路（Apache POI HWPF）；**单行同格**（标签+正文在同一单元格）经 `tryFillSectionFromSingleCellRow` 按行精确截取 |
| 正文段边界 | `findSectionHeaderIndex` + `refreshSectionBoundaries`：进度/目标/创新点等不得串入下一节 |
| `backgroundNecessity` | 表格「标签列\|内容列」或合并格补全（`RpmApplyFormBodyStructureReader`） |
| PDF 文本层 | 成员/正文/预算与 DOCX parity；封面 projectName 可用 |
| **PDF 扫描 OCR（MVP）** | 文本层不足时 Tesseract OCR + 成员区高 DPI 二次 OCR；封面/正文/预算可自动填；**成员 ≥7 为 stretch goal，默认前端不勾选 memberList** |
| 预算表 | `budgetLines` 识别 → 前端 merge → `PUT /rpm/project/applyBudget/save`；识别后 **`syncMajorEnabledFromLines`** 自动展开有金额大类 |

### 6.1 `.doc` 版式说明

| 版式 | 识别策略 |
|------|----------|
| 两列表格（标签 \| 正文） | `tryFillSectionFromLabelValue`，表格优先覆盖文本流 |
| **单行同格**（常见 .doc 导出） | `tryFillSectionFromSingleCellRow`，以行内「章节名：」或「章节名（说明）：」截取 |
| 纯文本流拼接 | `RpmApplyFormTemplateParser` 八段规则 + 结束锚点；`resolveContentStart` **优先紧邻冒号**，避免误用下一节括号 |

**已知回归样表：**

- 华北有色 docx / `%TEMP%\rpm_apply_sample.docx`
- Kanuka 锂矿 `.doc` → `%TEMP%\rpm_kanuka_sample.doc`（段边界回归，`RpmApplyFormDocRegressionTest`）

复杂版式仍建议 Word **另存为 .docx** 以提高表格精度；解析成功时 `parseNotes` 会提示。

**冒烟命令：**

```powershell
$env:RPM_MYSQL_PWD='123456'
# 解析回归（DOCX + PDF Strict 30 项）
.\script\shell\rpm_applyform_parse_smoke.ps1 -Strict -IncludePdfParse -SkipMysql
# 成员持久化（识别 → PUT 项目 → GET 回读）
.\script\shell\rpm_applyform_parse_smoke.ps1 -IncludeMemberPersist -PdfOssId 2058835477618741250 -SkipMysql
# 预算持久化（识别 → PUT applyBudget → GET 验证 D17=28000 元）
.\script\shell\rpm_applyform_parse_smoke.ps1 -Strict -IncludeBudgetPersist -SkipMysql
# 历史归档 HTTP 冒烟
.\script\shell\rpm_applyform_parse_smoke.ps1 -Strict -IncludeHistoricalArchive -SkipMysql
```

**单测（.doc 段边界 + Kanuka 回归）：**

```powershell
# 将 Kanuka 样表复制到 %TEMP%\rpm_kanuka_sample.doc 后执行
mvn -pl ruoyi-modules/ruoyi-rpm test "-Dtest=RpmApplyFormDocRegressionTest,RpmApplyFormSectionBoundaryTest,RpmApplyFormBackgroundNecessityParseTest,RpmApplyFormDocParserTest"
```

**前端识别 UI：** 多附件下拉；封面/正文/成员/预算分组勾选；正文 8 段预览表（字数+摘要）；PDF 推荐勾选含 budgetLines；经费只读底框；预算大类识别后自动展开（申报弹窗 + 历史归档页）。**扫描 OCR 结果**：弹窗顶部显示 OCR 成员提示（`projectApply.parse.ocrMemberHint`）；成员 <7 时默认不勾选 `memberList`；历史归档 OCR 走预览弹窗，不再静默全量写入。

### 6.3 PDF 扫描 OCR（2026-06-23 MVP）

**产品口径**

| 场景 | 行为 |
|------|------|
| docx / 文本层 PDF | 主流程不变，预览勾选 merge |
| 扫描 PDF（OCR） | 封面/正文/预算可自动填；成员表识别不稳定时 **优先 docx + 人工核对** |
| 历史归档 | OCR/扫描 → 预览弹窗；docx/doc 非 OCR 仍一键写入 |
| 生产环境 | `application-prod.yml` 默认 `ocr-tesseract.enabled: false`；无 tessdata 时 Stub 返回 520308，不影响启动 |

**验收标准（本机 dev + tessdata）**

| 项 | 通过标准 |
|----|----------|
| 单测 | `RpmApplyFormPdfMemberParserTest` 等 OCR 相关测试 exit 0（须 `-Pdev`） |
| 文本层 PDF/docx | `rpm_applyform_parse_smoke.ps1 -Strict` 不回归 |
| 扫描 PDF | 封面+正文 ≥8 字段；成员 **≥7 人**（stretch goal 8 人） |
| 申报 UI | OCR 有 warning；成员默认不勾选或强提示 |
| 历史归档 | OCR 不再静默覆盖；有 preview |

**生产启用步骤**

1. 安装 Tesseract + `chi_sim` / `eng` 语言包，或将 `script/tessdata` 挂载到服务器
2. 编辑 `application-prod.yml`：`rpm.apply-form.ocr-enabled: true`，`ocr-tesseract.enabled: true`，`datapath` 指向 tessdata 目录
3. 重启 `ruoyi-admin`；可选调参：`member-region-dpi`（500）、`member-region-page`（3）、`member-region-top/bottom-ratio`（0.38–0.96）

**OCR 单测与冒烟**

```powershell
cd ruoyi-modules/ruoyi-rpm
mvn test -Pdev "-Dtest=RpmApplyFormPdfMemberParserTest,RpmApplyFormOcrTextNormalizerTest,RpmApplyFormOcrIntegrationTest,RpmApplyFormPdfBoxParserTest" -DskipTests=false

cd ../..
.\script\shell\rpm_applyform_parse_smoke.ps1 -Strict -IncludePdfParse -SkipMysql
.\script\shell\rpm_applyform_scan_ocr_smoke.ps1 -Strict   # 需 ruoyi-admin :8080 + tessdata
```

**关键类**

| 职责 | 类 |
|------|-----|
| PDF+OCR 入口 | `RpmApplyFormPdfBoxParser` |
| Tesseract | `RpmApplyFormTesseractOcrTextExtractor` |
| 成员区裁剪/OCR | `RpmApplyFormMemberRegionOcrSelector` |
| OCR 成员解析 | `RpmApplyFormMemberParser.parseOcrMemberBlock` |
| 前端 OCR 安全 merge | `plus-ui-ts/src/utils/rpm/rpmApplyFormParse.ts`、`ApplyFormParsePreviewDialog.vue` |

### 6.2 关键类（维护索引）

| 职责 | 类 |
|------|-----|
| 八段正文规则 | `RpmApplyFormTemplateParser` |
| 表格行列补全 | `RpmApplyFormBodyStructureReader` |
| .doc 入口 | `RpmApplyFormDocParser` |
| .docx 入口 | `RpmApplyFormDocxParser` |
| 预算大类 UI | `useApplyBudgetMajorBlocks.ts` → `syncMajorEnabledFromLines` |

## 7. 未来演进
**维护者**：每次修改 parse 逻辑或 Bo 注解，同步更新本 guide + 对应单测 + handoff「使用注意」。
**参考**：`RpmProjectApplyFormParseServiceImpl.java:parseNotes`、`RpmProjectServiceImpl.normalizeDraftApplyFields`、`RpmApplyValidationServiceImpl.validate`。
