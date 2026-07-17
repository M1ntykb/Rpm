# 附件预览：docx-preview 替代 kkFileView

- 日期：2026-07-17
- 状态：已实现（待手测验收）
- 范围：OSS 附件在线预览链路（前后端）

## 1. 目标

- **docx** 使用前端库 `docx-preview` 在新窗口中渲染，版式接近 Word。
- **彻底移除** 产品中所有 kkFileView 依赖（配置、令牌流、预览模式、文档与 env）。
- 预览仍统一「新窗口」；不回退页面内弹窗双开。

## 2. 边界决策（已确认）

| 类型 | 决策 |
|------|------|
| docx | 前端 `docx-preview` 新窗口预览页 |
| doc | 后端 POI → `content-html`（仅此 Office 旧格式保留 HTML） |
| xls / xlsx / ppt / pptx | **不再在线预览**，仅下载 |
| pdf | 浏览器原生（`native-pdf`） |
| 图片 | `native-image` |
| txt / csv / md | `content-text` |
| kkFileView | 全部删除 |

## 3. 方案

采用：**新窗口打开前端预览路由 + 已登录 download 拉 blob + `renderAsync`**。

不采用：当前页 blob 再写空白窗（`noopener` 难写回）；不采用后端继续转 docx HTML。

## 4. 前端设计

### 4.1 依赖与类型

- `plus-ui-ts` 增加依赖 `docx-preview`。
- `OssPreviewVO.previewMode` 去掉 `kkfileview`，增加 `docx-preview`。
- `PREVIEWABLE_SUFFIXES` 去掉 `xls/xlsx/ppt/pptx`（与后端对齐）；保留 `doc/docx`。
- 删除 `VITE_APP_KKFILEVIEW_ENABLED` 及相关注释。

### 4.2 预览页

- 常量路由（`hidden`）：例如 `/oss/file-preview`，query：`ossId`（必填）。
- 无侧栏 Layout（独立全屏页，或轻量壳：标题 + 容器）。
- 流程：
  1. 读取 `ossId`；
  2. 可选先调 `GET /resource/oss/preview/{ossId}` 校验模式与文件名（期望 `docx-preview`）；
  3. 用带鉴权头的 `axios` 请求 `GET /resource/oss/download/{ossId}`（`responseType: 'blob'`），**不触发另存为**；
  4. `import { renderAsync } from 'docx-preview'`，渲染到 `#docx-container`；
  5. 失败时提示「预览失败，请下载查看」。
- 样式：引入 `docx-preview` 默认样式；浅灰底 + 白纸分页容器即可。

### 4.3 `openFilePreview`

- 调用 `preview` API 后分支：
  - `docx-preview` → `window.open` 到预览路由（同源，带 token cookie/header 由预览页自行请求）；
  - `content-html` / `content-text` / `native-image` → 现有 blob HTML 新开；
  - `native-pdf` → `window.open(nativeUrl)`；
  - **不再**设置 `previewDialogState.visible = true`；**不再**处理 `kkfileview`。
- 入口按钮仍用 `isPreviewableFileName` / `isPreviewableSuffix`；表格/PPT 自然无预览按钮。

### 4.4 全局 `FilePreview` 弹窗

- 可保留组件挂载（兼容历史状态），但业务路径不再打开；后续可清理为死代码删除（本需求非必须）。

## 5. 后端设计

### 5.1 `SysOssServiceImpl#preview`

新逻辑顺序：

1. 校验可读、后缀在白名单、大小上限；
2. 图片 → `native-image`；
3. 文本后缀 → `content-text`（现有 provider）；
4. **docx** → `previewMode=docx-preview`（只填 `originalName` / `fileSuffix`，**不下发** kk URL，也**不**再 POI 转 HTML）；
5. **doc** → `tryFillOfficeHtmlPreview`（仅 doc）；
6. **pdf** → `native-pdf`；
7. 其余（含 xls/xlsx/ppt/pptx）→ 明确报错「该文件类型不支持在线预览」。

白名单建议：

```text
doc, docx, txt, pdf, png, jpg, jpeg, gif, bmp, webp, csv, md
```

### 5.2 删除 kkFileView 整条链路

删除或停用（实现时清干净）：

| 项 | 说明 |
|----|------|
| `KkFileViewProperties` | 配置类 |
| `OssPreviewTokenService` / `OssPreviewTokenPayload` | 若仅服务 kk 令牌 |
| `previewStream` API | `GET /resource/oss/preview/stream/{ossId}` |
| `fillKkFileViewPreview` 及辅助方法 | ServiceImpl 内 |
| `application-*.yml` 的 `kkfileview:` 段 | dev/prod/docker |
| docker `.env` 中 `KKFILEVIEW_*` | 文档同步改 |
| 相关注释 / README / 运维文档中的 kk 指引 | 改为新预览说明（可精简） |

`/resource/oss/content/{ossId}`（HMAC 浏览器代理）**保留**（PDF/图片 nativeUrl 可能依赖）。

### 5.3 Provider 收窄

- `RpmOssContentPreviewProvider.OFFICE_HTML_SUFFIXES` → 仅 `"doc"`。
- 删除 docx/xls/xlsx 的 HTML 渲染分支（`docxToHtml` / `excelToHtml` 若无其它引用可删或留私有死代码清理）。
- 单测：docx 不再期望 `content-html`；改为后端返回 `docx-preview` 的单测或前端侧测；doc 仍测 HTML。

## 6. 安全与权限

- 预览页拉文件必须走 **已登录** `system:oss:download`（与现下载一致），沿用 `assertReadable`。
- 不再提供 `@SaIgnore` 的 kk 临时令牌流。
- 前端 `docx-preview` 渲染在同源页，不把未消毒的服务端 HTML 注入（docx 由库解析）；`.doc` 的 `content-html` 仍走现有 DOMPurify。

## 7. 非目标

- 不引入 Microsoft / Google 在线 Viewer。
- 不做 ppt/xls 的前端替代库。
- 不改造 MinIO/SSE。
- 本 spec 不要求一次性重写全部 handoff 历史段落（实现时可改「现行配置」类文档）。

## 8. 验收

1. 点 docx「预览」：仅新标签页打开预览页，`docx-preview` 渲染成功；原页无弹窗。
2. 点 doc「预览」：新窗口 HTML（content-html），无 kk。
3. xls/xlsx/ppt/pptx：无预览入口或点了提示不支持；下载正常。
4. pdf/图片/txt：行为与现网一致。
5. 后端无 `kkfileview` 配置亦可启动；调用已删的 stream 接口应 404。
6. 网络面板无对 kkFileView 域名的请求。

## 9. 风险

| 风险 | 缓解 |
|------|------|
| 大 docx 全量下载内存/耗时 | 沿用 50MB 预览上限；预览页 loading |
| `docx-preview` 复杂版式差异 | 提示可下载原件；接受与 Word 不完全一致 |
| 预览页未登录 | 走现有路由守卫跳转登录 |
| 旧书签依赖 kk URL | 废弃，无迁移 |

## 10. 实现顺序（供计划拆分）

1. 后端去掉 kk + 调整 preview 矩阵与 provider/单测。
2. 前端加 `docx-preview`、预览路由页、改 `openFilePreview` 与类型。
3. 清理 yml/env/文档中的 kk 配置。
4. 手测验收清单 §8。
