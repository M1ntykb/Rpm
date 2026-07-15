# 混合门户导航壳层设计

- 日期：2026-07-15
- 状态：已实现（S1–S3）
- 范围：`plus-ui-ts` 布局壳层（图标轨 + 分类网格 + 域内上下文侧栏）
- 前置：亮色侧栏；移动端 P1 抽屉侧栏

## 1. 决策摘要

| 决策项 | 结论 |
|--------|------|
| 导航形态 | 混合门户：64px 图标轨（图标+简要名）+ MegaMenu 网格 + 域内侧栏 |
| 开关 | `settings.portalNav` 默认 `true`；可回退经典全量侧栏 |
| 与 TopNav | 门户开启时禁用横向 TopNav UI |
| 轨文案 | 简要名最多约 4 字 + tooltip 全称 |
| 移动端 | 隐藏图标轨；应用中心打开全屏网格；侧栏仍为抽屉 |

## 2. 关键文件

| 路径 | 说明 |
|------|------|
| `src/utils/portalNav.ts` | 根列表、网格分区、路径匹配 |
| `src/store/modules/portal.ts` | 当前一级根、网格显隐、侧栏同步 |
| `src/layout/components/PortalRail/index.vue` | 图标轨 |
| `src/layout/components/MegaMenu/index.vue` | 分类网格 |
| `src/assets/styles/portal.scss` | 轨/网格/门户偏移 |
| `src/layout/index.vue` | 挂载轨与网格 |
| `src/settings.ts` / `store/modules/settings.ts` | `portalNav` |
| `src/layout/components/Navbar.vue` | 应用中心 |
| `src/layout/components/Settings/index.vue` | 布局开关 |

## 3. 交互

1. **默认**：仅 72px 图标轨，二级侧栏宽度为 0（不占位、不遮挡业务区）。
2. **点轨项**：推挤展开 200px 域内二级菜单（`width` + `margin-left` 同步过渡）；同域再点收起。
3. **汉堡 / 应用中心**：toggle / 打开二级侧栏（推挤，无遮罩）。
4. **网格 MegaMenu**：`Alt+A` 仍可用；非常驻。
5. 路由变化只同步当前域菜单数据，**不自动展开**二级。

## 4. 验收

1. 桌面可见图标轨（图标+简要名），hover 见全称。
2. 网格分区清晰，叶子可跳转；侧栏仅当前域。
3. Settings 关闭「门户混合导航」后恢复经典侧栏。
4. 移动端应用中心可打开全屏网格。
