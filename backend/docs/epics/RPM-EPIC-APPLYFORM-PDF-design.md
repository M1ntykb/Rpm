# RPM-EPIC-APPLYFORM-PDF：申报表 PDF/OCR 智能识别 — 设计说明

**Epic ID**：RPM-EPIC-APPLYFORM-PDF  
**状态**：`implementing`（M1 编码中）  
**对齐**：RPM-ROADMAP-2026Q2Q3.md 阶段二；解决 DOCX 覆盖不足（扫描件/老 PDF 常见），扩展申报入口自动填充能力。

---

## 1. 背景
- 5-25 DOCX MVP 已上线（结构化表格读 + 封面/正文/成员 title-position 分列），但真实业务中 PDF 扫描件/导出 PDF 仍占 30%+，用户仍需手工录入。
- 当前解析包（RpmApplyFormDocx*）职责清晰，但无统一接口，新增格式需复制粘贴代码。
- 目标：M1 仅 PDF 文本+简单横向表格（80% 标准申报表）；M2 加 OCR 回退；M3 AI 语义补全（可选）。

## 2. MVP 目标（M1）
1. **架构重构**：抽取 `IApplyFormParser` 接口（parse(InputStream, options) → RpmApplyFormParseVo）；现有 Docx 实现接口；新增 PdfBox 实现。
2. **后端**：Service 用 Map<String, IApplyFormParser> 按后缀/魔数路由；Controller 放行 PDF mime；仅草稿可用。
3. **前端**：识别按钮支持 .pdf；mime 校验放开；回显与 DOCX 一致。
4. **验证**：单测覆盖 2+ Parser；新增冒烟脚本 `-IncludePdfParse`；UI 端到端成功率 ≥80%（10 份真实 PDF 抽查）。
5. **兼容**：无 PDFBox 依赖时优雅降级（提示仅支持 docx）。

## 3. 非目标（M1）
- 复杂嵌套表格、预算明细自动识别（仍手工）。
- 云 OCR（合规/成本评估留 M2）。
- PDF 转图片 OCR（本地 Tesseract 试点 M2）。

## 4. 数据流
```
上传 ossId (pdf) → ISysOssService 下载流
  → 选择 Parser（后缀 .pdf → PdfBoxParser）
  → PDFBox + 自定义 TableExtractor（或 pdf2table 库） → 结构化（封面/正文/成员）
  → 返回 Vo（与 DOCX 字段 1:1 兼容）
前端 merge → 保存草稿（仍走 draft 豁免）
```

## 5. 解析器接口约定
```java
public interface IApplyFormParser {
    boolean supports(String filename, InputStream peek);
    RpmApplyFormParseVo parse(InputStream in, ParseOptions opts) throws ParseException;
}
```
- ParseOptions：maxMembers, enableBudgetTable 等。
- 统一异常：RpmApplyFormParseException（含 errorCode 5203xx + parseNotes）。

## 6. 风险与缓解
- PDF 表格对齐不规则 → 结构化提取 + 文本回退 + `parseNotes` 提示「建议人工核对成员列」。
- 依赖冲突（pdfbox 版本） → 与框架 FastExcel/POI 对齐，条件依赖 `<optional>true</optional>`。
- 性能（>5MB） → 流式 + 超时（参考 oss upload timeout）。

## 7. 验收标准
- mvn test ruoyi-rpm 通过，新增 Parser 测试 ≥3 个。
- `rpm_applyform_parse_smoke.ps1 -IncludePdfParse` exit 0（用脱敏 PDF 样表）。
- 浏览器：上传 PDF → 识别 → 8 段 + 成员分列正确 → 保存重开一致。
- 文档：design + plan + handoff 追加 + guide 更新。

## 8. 后续迭代（M2/M3）
- M2：OCR 回退（本地或合规云 API，置信度阈值 85%）。
- M3：AI 辅助（本地 LLM 语义提取非结构段，建议填充不自动 merge）。
- 统一「申报材料智能洞察」看板 + 置信度评分。

## 9. 依赖与文件清单（M1）
- pom：org.apache.pdfbox:pdfbox（版本与框架 POI 对齐）
- 新：IApplyFormParser.java、RpmApplyFormPdfBoxParser.java
- 改：RpmProjectApplyFormParseServiceImpl（注入 Map）、Controller（mime）、前端（plus-ui-ts）
- 测：3 个 Parser 单测 + 夹具 PDF（脱敏）
- 脚本：smoke 扩展、integration 挂载

---
**评审结论**（待填）：日期 / 参与人 / 通过 / 调整项
**实现计划**：批准后编写 `docs/epics/plans/RPM-EPIC-APPLYFORM-PDF-plan.md`
**参考**：DOCX 实现 `RpmApplyFormDocxStructureReader.java`、现有 Epic design 模板。
