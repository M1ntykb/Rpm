# 移动端网页适配 P1 壳层 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在宽度 &lt; 992px 时，让 plus-ui-ts 布局壳层（抽屉侧栏、顶栏、Tags 横滑）与全局表格/弹层/表单达到可用级移动端体验。

**Architecture:** T1 路径——不新建 MobileLayout；在现有 `layout/*` 与全局 SCSS（`sidebar.scss`、`page.scss`，必要时新建 `mobile.scss` 并由 `index.scss` 引入）增加 `@media (max-width: 991px)`，与 `layout/index.vue` 的 `WIDTH=992` 对齐。

**Tech Stack:** Vue 3 + Element Plus + SCSS（plus-ui-ts）

**Spec:** [`docs/superpowers/specs/2026-07-15-mobile-web-p1-shell-design.md`](../specs/2026-07-15-mobile-web-p1-shell-design.md)

---

## File map

| 文件 | 职责 |
|------|------|
| `plus-ui-ts/src/assets/styles/mobile.scss` | **新建**：移动端全局规则（dialog/table/form/滚动锁） |
| `plus-ui-ts/src/assets/styles/index.scss` | `@use './mobile.scss'` |
| `plus-ui-ts/src/assets/styles/page.scss` | `.page-container` 断点改为 991px |
| `plus-ui-ts/src/assets/styles/sidebar.scss` | 移动端抽屉层级/阴影微调 |
| `plus-ui-ts/src/layout/index.vue` | 遮罩、`body` 滚动锁、移动端 fixed-header |
| `plus-ui-ts/src/layout/components/Navbar.vue` | 右侧触控热区 |
| `plus-ui-ts/src/layout/components/TagsView/index.vue` | 高度/横滑/不换行 |
| `plus-ui-ts/src/components/Hamburger/index.vue` | 触控热区 ≥40px |

---

### Task 1: 新建 `mobile.scss` 并接入入口

**Files:**
- Create: `plus-ui-ts/src/assets/styles/mobile.scss`
- Modify: `plus-ui-ts/src/assets/styles/index.scss`

- [ ] **Step 1: 创建 mobile.scss**

写入完整内容：

```scss
// 与 layout/index.vue WIDTH=992 对齐：CSS 使用 max-width: 991px
$mobile-max: 991px;

@media (max-width: $mobile-max) {
  // 抽屉打开时锁住页面滚动（配合 layout 加在 body 上的 class）
  body.mobile-sidebar-open {
    overflow: hidden;
    touch-action: none;
  }

  .app-main {
    overflow-x: hidden;
  }

  // 表格可横滑
  .el-table {
    font-size: 12px;
  }

  .el-table__body-wrapper,
  .el-table__header-wrapper {
    overflow-x: auto !important;
  }

  .page-container .el-table {
    width: 100%;
  }

  // Dialog 近全宽
  .el-overlay-dialog .el-dialog,
  .el-dialog {
    --el-dialog-width: 92% !important;
    width: 92% !important;
    max-width: 92vw !important;
    margin: 8vh auto !important;
  }

  .el-dialog__body {
    max-height: 70vh;
    overflow: auto;
  }

  // 大抽屉：窄屏近满宽
  .el-drawer.rtl,
  .el-drawer.ltr {
    width: min(92vw, 360px) !important;
  }

  // 行内表单堆叠
  .el-form--inline {
    .el-form-item {
      display: block;
      margin-right: 0 !important;
      width: 100%;
    }

    .el-form-item__content {
      width: 100%;
    }

    .el-input,
    .el-select,
    .el-date-editor,
    .el-cascader {
      width: 100% !important;
    }
  }

  // 查询区按钮换行
  .page-container .el-form--inline .el-form-item:last-child {
    .el-button {
      margin-bottom: 8px;
    }
  }
}
```

- [ ] **Step 2: 在 index.scss 引入**

在 `@use './page.scss';` 之后增加：

```scss
@use './mobile.scss';
```

- [ ] **Step 3: 确认无语法错误**

Run（在 `plus-ui-ts` 目录）:

```bash
npm run build:dev
```

Expected: 构建成功（或至少不因 `mobile.scss` 报 SCSS 错）。若全量构建过慢，至少保证 Vite 能编译该文件。

- [ ] **Step 4: Commit**

```bash
git add plus-ui-ts/src/assets/styles/mobile.scss plus-ui-ts/src/assets/styles/index.scss
git commit -m "feat(ui): 增加移动端全局样式基线 mobile.scss"
```

---

### Task 2: 对齐 page-container 断点

**Files:**
- Modify: `plus-ui-ts/src/assets/styles/page.scss`

- [ ] **Step 1: 将 768 改为 991**

把：

```scss
  @media (max-width: 768px) {
    padding: 12px;
  }
```

改为：

```scss
  @media (max-width: 991px) {
    padding: 12px;
  }
```

- [ ] **Step 2: Commit**

```bash
git add plus-ui-ts/src/assets/styles/page.scss
git commit -m "fix(ui): page-container 移动端断点对齐 991px"
```

---

### Task 3: 布局抽屉遮罩与滚动锁

**Files:**
- Modify: `plus-ui-ts/src/layout/index.vue`

- [ ] **Step 1: 打开侧栏时给 body 加 class**

在 `<script setup>` 中增加（在已有 `sidebar` / `device` computed 附近）：

```ts
watch(
  () => ({ mobile: device.value === 'mobile', opened: sidebar.value.opened }),
  ({ mobile, opened }) => {
    const cls = 'mobile-sidebar-open';
    if (mobile && opened) {
      document.body.classList.add(cls);
    } else {
      document.body.classList.remove(cls);
    }
  },
  { immediate: true }
);

onBeforeUnmount(() => {
  document.body.classList.remove('mobile-sidebar-open');
});
```

若文件尚未 import `onBeforeUnmount`，使用项目已有的 auto-import（一般已全局）；否则从 `vue` 显式导入。

- [ ] **Step 2: 强化 drawer-bg 与 mobile 侧栏样式（scoped 内）**

在 `layout/index.vue` 的 `<style>` 中更新/补充：

```scss
.drawer-bg {
  background: #000;
  opacity: 0.35;
  width: 100%;
  top: 0;
  height: 100%;
  position: fixed;
  z-index: 1000;
}

.mobile {
  .sidebar-container {
    z-index: 1001;
    transition: transform 0.28s cubic-bezier(0.4, 0, 0.2, 1);
  }

  .fixed-header {
    width: 100%;
  }
}
```

确认已有 `.mobile .fixed-header { width: 100%; }` 则合并，避免重复。

- [ ] **Step 3: 手测**

Chrome DevTools → iPhone 宽度 → 汉堡打开 → `body` 应有 `mobile-sidebar-open` → 点遮罩关闭 → class 移除。

- [ ] **Step 4: Commit**

```bash
git add plus-ui-ts/src/layout/index.vue
git commit -m "feat(ui): 移动端侧栏抽屉滚动锁与遮罩层级"
```

---

### Task 4: sidebar.scss 移动端抽屉微调

**Files:**
- Modify: `plus-ui-ts/src/assets/styles/sidebar.scss`（搜索已有 `.mobile` 块）

- [ ] **Step 1: 确认/更新 `.mobile .sidebar-container`**

在现有：

```scss
    .sidebar-container {
      transition: transform 0.28s cubic-bezier(0.4, 0, 0.2, 1);
      width: $base-sidebar-width !important;
      box-shadow: 4px 0 24px rgba(15, 23, 42, 0.25);
    }
```

改为更贴合亮色壳（阴影略轻）：

```scss
    .sidebar-container {
      transition: transform 0.28s cubic-bezier(0.4, 0, 0.2, 1);
      width: $base-sidebar-width !important;
      box-shadow: 4px 0 24px rgba(15, 23, 42, 0.18);
      border-right: 1px solid var(--menuLightBorder, rgba(5, 5, 5, 0.06));
    }
```

- [ ] **Step 2: Commit**

```bash
git add plus-ui-ts/src/assets/styles/sidebar.scss
git commit -m "style(ui): 移动端侧栏抽屉阴影与边框"
```

---

### Task 5: Hamburger + Navbar 触控热区

**Files:**
- Modify: `plus-ui-ts/src/components/Hamburger/index.vue`
- Modify: `plus-ui-ts/src/layout/components/Navbar.vue`

- [ ] **Step 1: Hamburger 热区**

`.hamburger-wrap` 改为：

```scss
.hamburger-wrap {
  min-width: 44px;
  min-height: 44px;
  padding: 0 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  height: 100%;
}
```

- [ ] **Step 2: Navbar 右侧项**

在 `.navbar .right-menu .right-menu-item` 增加：

```scss
      min-width: 40px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
```

并在同文件 style 末尾增加（scoped）：

```scss
@media (max-width: 991px) {
  .navbar {
    .right-menu {
      .avatar-container {
        margin-right: 12px;
      }
    }

    .breadcrumb-container {
      display: none;
    }
  }
}
```

（窄屏隐藏面包屑，给右侧操作留空间；若产品坚持保留面包屑可改为 `max-width` + 省略。）

- [ ] **Step 3: Commit**

```bash
git add plus-ui-ts/src/components/Hamburger/index.vue plus-ui-ts/src/layout/components/Navbar.vue
git commit -m "feat(ui): 移动端顶栏与汉堡触控热区"
```

---

### Task 6: TagsView 横滑与高度

**Files:**
- Modify: `plus-ui-ts/src/layout/components/TagsView/index.vue`
- Modify: `plus-ui-ts/src/layout/components/TagsView/ScrollPane.vue`（仅当横滑仍失败时检查 `overflow-x`）

- [ ] **Step 1: 容器样式**

在 `.tags-view-container` 增加：

```scss
  overflow-x: auto;
  overflow-y: hidden;
  white-space: nowrap;
  -webkit-overflow-scrolling: touch;
```

并在文件 style 末尾增加：

```scss
@media (max-width: 991px) {
  .tags-view-container {
    height: 36px;

    .tags-view-wrapper .tags-view-item {
      margin-top: 5px;
      height: 26px;
      line-height: 25px;
      padding: 0 6px;

      &:first-of-type {
        margin-left: 8px;
      }

      &:last-of-type {
        margin-right: 8px;
      }
    }
  }
}
```

- [ ] **Step 2: 检查 ScrollPane**

打开 `ScrollPane.vue`，确认滚动容器有 `overflow-x: auto`（或 `scroll`）。若为 `hidden`，改为 `auto`。

- [ ] **Step 3: 手测**

窄屏下打开 ≥4 个页签，单行显示且可左右滑。

- [ ] **Step 4: Commit**

```bash
git add plus-ui-ts/src/layout/components/TagsView/
git commit -m "feat(ui): 移动端 TagsView 横滑与高度压缩"
```

---

### Task 7: 验收与规格状态更新

**Files:**
- Modify: `docs/superpowers/specs/2026-07-15-mobile-web-p1-shell-design.md`（状态改为「已实现」）

- [ ] **Step 1: 按规格 §5 验收清单自测**

| # | 检查项 | 结果 |
|---|--------|------|
| 1 | 汉堡开/遮罩关 | |
| 2 | Tags 横滑不换行 | |
| 3 | 表格横滑 | |
| 4 | Dialog ~92% 宽 | |
| 5 | 亮色侧栏保持 | |

- [ ] **Step 2: 更新规格状态**

将文首 `状态：待实现` 改为 `状态：已实现（P1）`。

- [ ] **Step 3: Commit**

```bash
git add docs/superpowers/specs/2026-07-15-mobile-web-p1-shell-design.md
git commit -m "docs(ui): 标记移动端 P1 壳层设计为已实现"
```

---

## Spec coverage check

| 规格要求 | Task |
|----------|------|
| 断点 991 对齐 | 1, 2 |
| 抽屉 + 遮罩 + 滚动锁 | 3, 4 |
| 顶栏触控 | 5 |
| Tags 横滑 | 6 |
| page-container / table / dialog / form | 1, 2 |
| 验收 | 7 |
