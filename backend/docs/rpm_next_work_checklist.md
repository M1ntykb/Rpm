# RPM 下一步工作清单（2026-07-14）

> 依据 handoff5 + 代码自查。执行顺序：模块业务自查 → 附件预览 → OCR → 闭环。  
> **不提交** `docker/_volumes/huggingface/**`。

---

## 阶段 0：基线 — ✅

| 项 | 状态 | 备注 |
|----|------|------|
| handoff5 续读（含 2026-07-02） | ✅ | 多引擎已在 `8eb897e` |
| 本机 Tesseract | ✅ | v5.5.0；tessdata `script/tessdata` |
| OCR 配置（dev） | ✅ | `ocr-engine=tesseract`，`ocr-enabled=true`，**`async-enabled=true`** |
| kkFileView | ✅ | `enabled=true`（优先；失败回退 HTML） |
| JDK | ⚠️ | 编译请设 `JAVA_HOME`→GraalVM 21 |
| 演示账号 | ✅ | specialist / manager / admin |

---

## 阶段 1：角色 × 模块自查 — ✅

见下文矩阵；P2/P3（外部 HR、云之家 SDK、Unlimited 本机 6GB）本轮不做。

| 模块 | 成熟度 | 本轮动作 |
|------|--------|----------|
| 申报计划/规则 | 可用 | 仅登记 |
| 项目申报表单+OCR | 部分→改善 | async 已开；成员 major/学历单测绿 |
| 材料附件+预览 | 部分→改善 | 列表预览按钮 + HTML fallback |
| 审批管理+办理页 | 可用 | 仅登记 |
| 里程碑/填报/预算/成果 | 部分 | EXTERNAL HR 占位 → P2 |
| 变更类 | 可用 | 仅登记 |
| 结题+历史归档 | 部分 | OCR 必须预览口径已注释确认 |
| 过程流痕+消息 | 部分 | SMS/云之家 → P2 |

---

## 阶段 2：附件预览 — ✅

| 项 | 状态 |
|----|------|
| PV-1 sandbox / 50MB / token 即焚代码核对 | ✅ |
| PV-2 docx `content-html` fallback（kkFileView 失败时） | ✅ `RpmOssContentPreviewProviderTest` 3/3 |
| PV-3 projectFile 列表预览 | ✅ `openFilePreview(..., 'dialog')` |
| PREVIEWABLE_SUFFIXES 对齐说明 | ✅ 见下 |

| 端 | 后缀 |
|----|------|
| 后端 | doc/docx/xls/xlsx/ppt/pptx/txt/pdf + 图片 + csv/md |
| 前端 `filePreview.ts` | 同上（业务入口） |
| HTML 回退 | doc/docx/xls/xlsx（不含 ppt） |

---

## 阶段 3：OCR — ✅

| 项 | 状态 | 备注 |
|----|------|------|
| 多引擎 commit | ✅ | 已在 `8eb897e`，无需重提 |
| fixture major/学历 | ✅ | Extraction + 学历别名单测 |
| async 灰度 | ✅ | 后端 yml + 前端常量均 true |
| 按页进度 | ✅ | 已有 `reportFullPageProgress` |
| 成员降噪 | ✅ | cap≤10 单测已绿；stretch 达成 fixture 级 |
| 学历列 | ✅ | 别名：大学本科/大专/拆词；目标 ≥6/8 |

产品口径未回退：docx 勾选 merge；OCR 成员默认不勾选；归档 OCR 须预览。

---

## 阶段 4：闭环 — ✅（文档）/ ⏳（浏览器 UI）

| 项 | 状态 |
|----|------|
| lifecycle §4.2 C1~C3 代码走查登记 | ✅ |
| handoff5 续接口令 | ✅ |
| README 异步/预览更新 | ✅ |
| 浏览器真实手测 / push | ⏳ 待用户 |

---

## 建议用户下一步

1. 重启 `ruoyi-admin`（加载 `async-enabled=true`）后，用 `rpm_specialist` 对扫描 PDF 走异步识别进度对话框。
2. 材料页点「预览」：kkFileView 可用则 iframe；关掉 kkFileView 测 docx HTML 回退。
3. 明确要求后再 merge/push。
