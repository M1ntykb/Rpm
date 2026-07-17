# docx-preview 替代 kkFileView Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (inline) or subagent-driven-development. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 用前端 `docx-preview` 预览 docx，`.doc` 保留 POI HTML，彻底移除 kkFileView。

**Architecture:** 后端 `preview` 对 docx 返回 `docx-preview`；前端新开 `/oss/file-preview?ossId=`，鉴权下载 blob 后 `renderAsync`。删除 kk 配置/令牌流/API。

**Tech Stack:** Java (SysOssServiceImpl)、Vue3 + docx-preview、axios blob download

**Spec:** `docs/superpowers/specs/2026-07-17-rpm-docx-preview-replace-kkfileview-design.md`

---

## File map

| Path | Action |
|------|--------|
| `SysOssServiceImpl.java` | 重写 preview；删 kk 方法 |
| `SysOssController.java` / `ISysOssService.java` | 删 `previewStream` |
| `KkFileViewProperties.java` / `OssPreviewTokenService.java` / `OssPreviewTokenPayload.java` | 删除 |
| `SysOssPreviewVo.java` | 更新 javadoc / 模式说明 |
| `RpmOssContentPreviewProvider.java` | OFFICE 仅 doc |
| `OssDocumentPreviewHtmlRenderer.java` | 可删 docx/excel 若无引用 |
| `RpmOssContentPreviewProviderTest.java` | 调整断言 |
| `application-*.yml` / docker env | 删 kkfileview |
| `plus-ui-ts` package + `filePreview.ts` + 预览页 + router + types + env | 前端 |

---

### Task 1: 后端 preview 矩阵 + 去掉 kk

- [x] 改 `PREVIEWABLE_SUFFIXES`（去掉 xls/xlsx/ppt/pptx）
- [x] `preview()`：docx→`docx-preview`；doc→HTML；无 kk 分支；删 `previewStream` 及相关依赖注入
- [x] Provider 仅 doc；更新单测
- [x] 删配置类/令牌服务/yml 段
- [x] 编译 + 跑 `RpmOssContentPreviewProviderTest`

### Task 2: 前端 docx-preview 页

- [x] `npm i docx-preview`
- [x] 路由 `/oss/file-preview` + 页面组件
- [x] 改 `openFilePreview` / types / suffixes / env
- [x] 手测或至少类型检查通过

### Task 3: 文档清理（精简）

- [x] `backend/README.md` / docker 指南中现行 kk 说明改为新预览说明（不做 handoff 全文改写）

**Note:** 按仓库约定，不自动 git commit，除非用户明确要求。
