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

## 6. 未来演进（PDF Epic 复用同一原则）
- 新 `IApplyFormParser` 统一返回 Vo，draft/formal 校验边界不变。
- **PDF M1（2026-05-26）**：`RpmApplyFormPdfBoxParser` 使用 PDFBox 文本提取 + `RpmApplyFormTemplateParser` 回退。
- **PDF M2（2026-05-26）**：`parsePdfMemberFlat` 合并 PDF 列换行碎片，成员表可识别 8 人；封面日期/填报单位截断修复；PDF 的「在项目中作用」列仍建议 UI 人工核对。
- 冒烟：`rpm_applyform_parse_smoke.ps1 -IncludePdfParse -PdfOssId <id> -Strict`（样例 ossId `2058835477618741250`）。
- 本地 dev：`script/shell/rpm_start_minio_vue.ps1` 一键 MinIO + Vue。
- **PDF M2.5（Tesseract / Tess4j）**：扫描件检测后走 `RpmApplyFormTesseractOcrTextExtractor`；`rpm.apply-form.ocr-enabled=true` + `ocr-tesseract.enabled=true`；语言包 `script/shell/rpm_install_tesseract.ps1` → `script/tessdata`（`datapath: auto` 自动探测）。
- **前端识别 UI（2026-05-26）**：多附件识别源下拉（DOCX/PDF 标签）；预览弹窗按封面/正文/成员分组；PDF 默认推荐勾选正文+成员；成员预览表与 parseNotes 警告样式。
- **成员持久化冒烟**：`rpm_applyform_parse_smoke.ps1 -IncludeMemberPersist` 模拟 UI「识别 → 保存 → 回读」。
- 置信度评分仅影响「建议填充」高亮，不改变规则执行。

---
**维护者**：每次修改 parse 逻辑或 Bo 注解，同步更新本 guide + 对应单测 + handoff「使用注意」。
**参考**：`RpmProjectApplyFormParseServiceImpl.java:parseNotes`、`RpmProjectServiceImpl.normalizeDraftApplyFields`、`RpmApplyValidationServiceImpl.validate`。
