# 移动端网页适配 · P1 布局壳层设计

- 日期：2026-07-15
- 状态：已实现（P1）
- 范围：plus-ui-ts 布局壳层与全局移动端样式（全站分期中的第一期）
- 前置：亮色侧栏（Pure Admin light）已落地；`device === 'mobile'` 断点现为 992px

## 1. 背景与决策摘要

| 决策项 | 结论 |
|--------|------|
| 总目标 | 全站移动端精细化（C），分 P1–P4 推进 |
| 本期 | **P1** 布局壳层 + 全局样式基线 |
| 壳层交互 | **抽屉侧栏**（汉堡打开 + 遮罩关闭），不做底部主导航 |
| 页签 TagsView | **保留 + 横向滑动**，压缩高度 |
| 实现路径 | **T1**：在现有 layout / scss 上增强，不新建独立 MobileLayout |

## 2. 目标与非目标

### 2.1 目标

在宽度 `< 992px`（与 `layout/index.vue` 的 `WIDTH` 一致）时：

1. 侧栏以抽屉形式可用，遮罩可关闭，打开时避免背景滚动穿透。
2. 顶栏触控区域足够（主要图标按钮约 ≥40px）。
3. TagsView 不换行撑高，支持横向滑动。
4. 内容区无意外横向溢出；`.page-container` 使用更紧凑内边距。
5. `el-table` 可横向滚动查看。
6. `el-dialog` / 大抽屉在窄屏接近全宽，不溢出视口。
7. 行内查询表单在窄屏改为块级堆叠。

### 2.2 非目标（P2+）

- 业务页专用交互（搜索默认折叠策略细化、操作列卡片化等）
- 表格改为卡片列表
- 底部 Tab 导航 / PWA
- 后端或接口变更

## 3. 分期路线（全站 C）

| 期次 | 内容 | 依赖 |
|------|------|------|
| **P1**（已实现） | 壳层 + 全局样式基线 | — |
| **P2**（已实现） | Dashboard、历史归档、项目管理、经费看板等精细化（见 `2026-07-15-mobile-web-p2-pages-design.md`） | P1 |
| **P3**（已实现） | 其余 RPM + 工作流扫尾（见 `2026-07-15-mobile-web-p3-rpm-workflow-design.md`） | P1/P2 |
| **P4**（已实现） | 系统管理/监控、登录注册、安全区（见 `2026-07-15-mobile-web-p4-system-design.md`） | P1 |

## 4. 技术设计

### 4.1 断点对齐

- JS：`layout/index.vue` 保持 `WIDTH = 992`，`toggleDevice('mobile')`。
- CSS：将现有 `max-width: 768px` 的壳层相关规则统一为 **`max-width: 991px`**，与 JS 一致，避免平板宽度下行为分裂。
- 推荐增加 CSS 变量（可选）：`--mobile-breakpoint: 991px` 便于注释对齐（SCSS 中仍用字面量亦可）。

### 4.2 主要改动面

| 文件/区域 | 改动要点 |
|-----------|----------|
| `layout/index.vue` + `sidebar.scss` | 移动端抽屉层级、遮罩、打开时 `body`/`app-wrapper` 滚动锁定样式 |
| `Navbar.vue` | 右侧操作触控尺寸；过挤时隐藏次要项（若当前已可接受可仅调 padding） |
| `TagsView/index.vue` + `ScrollPane.vue` | 高度约 36px；保证横滑；标签间距缩小 |
| `page.scss` / `index.scss` | `.page-container` 移动端 padding；表格 `overflow-x`；dialog/drawer 全宽规则；inline form 堆叠 |
| `Hamburger` | 保持可用；触控热区不小于约 40×40 |

### 4.3 弹层策略

```scss
@media (max-width: 991px) {
  .el-dialog {
    --el-dialog-width: 92% !important;
    width: 92% !important;
    max-width: 92%;
    margin: 8vh auto !important;
  }
}
```

对业务页内联 `width` 的 Dialog，若仍溢出，P1 用全局 `!important` 兜底；顽固个案记入 P2。

### 4.4 表格策略

- 全局：确保表格容器可横滑（`.el-table` 父级或 `.el-table__inner-wrapper` 链路上 `overflow-x: auto`）。
- 不强制卡片化；字号可略降（如 12–13px）以减少裁切。

## 5. 验收标准

在 Chrome DevTools 或真机（宽度 ≤ 390 与 768 各测一档）：

1. 默认进入为收起侧栏；汉堡打开抽屉；点遮罩关闭。
2. 连续打开 ≥4 个页签，Tags 可左右滑动且不撑高多行。
3. 任选列表页（如用户管理 / 历史归档）：表格可横滑看全操作列。
4. 打开任意编辑 Dialog：宽度约占屏宽 92%，底部按钮可见。
5. 亮色侧栏 + 亮色主区风格与桌面一致（不回退暗侧栏）。

## 6. 风险

| 风险 | 缓解 |
|------|------|
| 业务页写死宽度/定位 | P1 全局兜底；残余进 P2 按页修 |
| Dialog 内联 width | 全局 `!important`；个案登记 |
| 768 vs 992 历史混用 | P1 统一壳层相关 media 为 991px |

## 7. 工时估计

约 **3–5 人日**（含联调与两档宽度验收）。

## 8. 参考

- [vue-pure-admin](https://github.com/pure-admin/vue-pure-admin) 亮色侧栏与 vertical 布局习惯
- 本仓库 `docs/前端界面美化重构方案.md` §4.3（移动端增强，原 768 断点以本设计 991 为准）
