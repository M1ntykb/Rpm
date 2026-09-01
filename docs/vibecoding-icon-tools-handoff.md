# Vibecoding 图标工具交接文档

> 来源：抖音作者 **IT民工贾大兵**「源代码教程分享」系列 **第 10 集**  
> 标题：`Vibecoding特别有用的图标工具 它们汇聚如今最前沿常用的图标`  
> 视频：https://www.douyin.com/video/7679087275610754346  
> 短链：https://v.douyin.com/UxDU6oPRddQ/  
> 发布时间：2026-08-29  
> 本交接整理日期：2026-09-01  
> 证据方式：浏览器打开视频页 + 页面内 `video` 逐帧截图核对；评论区作者回复作交叉确认

---

## 1) 当前状态

### 已完成

- 短链已解析为完整视频 ID：`7679087275610754346`
- 从约 20 秒成片中逐帧识别出主推站点清单（见第 2 节）
- 评论区已核对：作者确认 **Iconsax**；并认同 **Iconfont** 可用（非本集主推画面）
- 同系列相邻集标题已记录（便于后续继续扒资源）

### 进行中 / 未做

- 第 12 集「动画图标」站点尚未扒取
- 第 9 / 11 / 13 集（UI 提示词库、设计 md 文档、WebGL 组件库）未处理
- 尚未把任一图标库正式接入本仓库前端工程

### 风险 / 注意

- 抖音网页版常出登录墙；外链直下视频 CDN 易 403，需在已打开的页面内用 `video` 元素截帧
- **Iconsax / Iconly Pro** 有免费 + 付费分层；商用前务必核对各自 License
- Morphicons 吃的是图标 **数据**（如 `lucide` 包的 IconNode），不是 `lucide-react` 组件包
- 本清单仅保证「视频画面出现 / 作者确认」，不保证作者私信打包的额外链接

---

## 2) 视频中明确出现的网站（主清单）

| 优先级 | 工具 | 官网 | 类型 | 视频证据 | 备注 |
| --- | --- | --- | --- | --- | --- |
| P0 | **Iconsax** | https://iconsax.io/ | 大型图标库 + 在线定制 | 开场官网 / 图标墙 / 描边编辑器；评论作者确认「其中一个就是」 | 约 4 万+ 图标；可调 Fill / Stroke / Corner；部分需会员 |
| P0 | **Morphicons** | https://www.morphicons.com/ | 图标 morph 动效库 | 画面有 `npm install morphicons`；可在 Lucide / Heroicons / Tabler 间 morph | `npm i morphicons`；支持 React / Vue / Svelte 等 |
| P0 | **Iconly Pro** | https://iconly.pro/ | 付费图标体系 | 白底「ICONLY / 40,000+ Icons」官网帧 | 6 风格：Light / Outline / Bold / Two-tone / Duotone / Bulk |
| P0 | **Lucide** | https://lucide.dev/ | 开源线框图标 | 「Search 1780 icons」+ stroke/size 面板 | Vibecoding / shadcn 生态默认常见；可与 Morphicons 联用 |
| P0 | **Phosphor Icons** | https://phosphoricons.com/ | 开源多字重图标 | 末帧出现 `align-center-horizontal-simple`、`amazon-logo` 等命名 | 字重含 thin / light / regular / bold / fill / duotone |

### Morphicons 演示页顺带关联（未单独切官网也可直接用）

| 库 | 官网 |
| --- | --- |
| Lucide | https://lucide.dev/ |
| Heroicons | https://heroicons.com/ |
| Tabler Icons | https://tabler.io/icons |

### 评论区补充（作者有回应，但非本集主画面）

| 工具 | 官网 | 说明 |
| --- | --- | --- |
| Iconfont（阿里） | https://www.iconfont.cn/ | 有人提「阿里的 icon」，作者回复平时也用、图标丰富 |

---

## 3) 快速选用建议（给后续 Vibecoding / 前端）

### 默认免费、开发友好

1. **Lucide** — UI 线框默认首选；体积小、和 Tailwind / shadcn 顺手  
2. **Phosphor** — 需要多字重、品牌 logo、更丰富语义时  
3. **Morphicons** — 菜单开关、状态切换要「图标变形」动效时  

### 想要更大覆盖 / 可定制视觉

1. **Iconsax** — 在线改描边与圆角，适合快速挑一套统一风格  
2. **Iconly Pro** — 需要整套多风格商业资源时（注意付费）  

### 国内检索补充

- **Iconfont**：中文业务图标、项目私有上传图标仍很实用  
- （本视频未出镜，但同类聚合检索常用）**Yesicon** https://yesicon.app/ 、**Icônes** https://icones.js.org/ 、**Iconify** https://iconify.design/

### 接入 Morphicons 时注意

```bash
npm install morphicons
# 图标数据用 lucide（不是 lucide-react）
npm install lucide
```

```tsx
import { MorphIcon } from "morphicons/react";
import { Menu, X } from "lucide"; // data, not components

<button onClick={() => setOpen((o) => !o)} aria-expanded={open}>
  <MorphIcon icon={open ? X : Menu} />
</button>
```

---

## 4) 同系列相邻集（可继续交接）

作者合集「源代码教程分享」，与本集同一标签体系：

| 集 | 标题摘要 | 视频页（同作者合集侧栏可见） | 本交接状态 |
| --- | --- | --- | --- |
| 8 | 3D 人物形象鼠标跟随效果 | 合集内可见 | 未扒 |
| 9 | UI 提示词库 | 合集内可见 | 未扒 |
| **10** | **图标工具（本文）** | https://www.douyin.com/video/7679087275610754346 | **已完成** |
| 11 | 2000+ 顶级产品设计 md 文档 | 合集内可见 | 未扒 |
| 12 | 动画图标 | 合集内可见 | 未扒（优先候选） |
| 13 | WebGL / HTML-in-Canvas 组件库 | 合集内可见 | 未扒 |

---

## 5) 复现取证方法（下次扒第 12 集可照做）

1. 打开抖音网页版视频页（登录墙可忽略，背后视频常仍在播）  
2. DevTools / 浏览器自动化对 `document.querySelector('video')`：
   - `pause()`
   - 按 `0.5s / 2.5s / …` seek
   - `canvas.drawImage(video)` 导出 JPEG 帧  
3. 用截帧识别官网域名 / `npm install xxx` / 图标命名特征  
4. 再扫评论区：搜「扣 1」「网址」「作者回复」做交叉确认  
5. **不要**直接用裸 CDN URL 在本机 `curl` 下载——易 403  

PowerShell 注意：管道里的 `head` 不可用；写文件时保持 UTF-8，避免 GBK 乱码。

---

## 6) 建议下一步（新会话第一动作）

按你后续目标二选一：

### A. 继续扒同系列资源（推荐先做第 12 集）

- 目标：整理「动画图标」站点清单  
- 输入：本文件第 4 节 + 作者合集  
- 产出：同类交接附录，或新建 `docs/vibecoding-animated-icons-handoff.md`  
- 完成标准：至少列出官网、用途、免费/付费、接入方式  

### B. 把本清单落到本仓库前端

- 目标：在 `plus-ui-ts`（或当前前端）统一图标方案  
- 建议默认：**Lucide**（静态）+ 按需 **Morphicons**（动效）  
- 完成标准：选定唯一主库、封装统一 Icon 组件、抽样页面替换通过视觉验收  

---

## 7) 一句话备忘

> 第 10 集主推五件套：**Iconsax、Morphicons、Iconly Pro、Lucide、Phosphor**；国内补充 **Iconfont**；动效下一集看第 12 集。
