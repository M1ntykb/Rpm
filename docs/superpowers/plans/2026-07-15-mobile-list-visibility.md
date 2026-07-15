# 移动端列表可读性 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 窄屏下解除表格固定列遮挡，RPM 主列表改为卡片并默认折叠筛选，保证首屏可见项目信息。

**Architecture:** T1 在 `mobile.scss` 全局失效 `el-table` 固定列；T2 新增通用 `MobileDataCard` + `useMobileListView`，先接入项目管理/项目申报；T3 按清单将其余 RPM 列表改为「移动卡片 / 桌面表格」并统一筛选默认折叠。系统/监控/工作流仅依赖 T1。

**Tech Stack:** Vue 3 + Element Plus + SCSS + Pinia `useAppStore().device`（plus-ui-ts）

**Spec:** [`docs/superpowers/specs/2026-07-15-mobile-list-visibility-design.md`](../specs/2026-07-15-mobile-list-visibility-design.md)

---

## File map

| 文件 | 职责 |
|------|------|
| `plus-ui-ts/src/assets/styles/mobile.scss` | 窄屏取消 table fixed 遮罩 |
| `plus-ui-ts/src/components/Page/MobileDataCard.vue` | **新建**：通用移动列表卡片 |
| `plus-ui-ts/src/composables/useMobileListView.ts` | **新建**：`isMobile` + 筛选默认折叠辅助 |
| `plus-ui-ts/src/views/rpm/project/manage/index.vue` | 强制移动卡片、筛选折叠、操作「更多」 |
| `plus-ui-ts/src/views/rpm/project/index.vue` | 申报列表移动卡片 + `showSearch` 默认 false |
| `plus-ui-ts/src/views/rpm/project/historicalArchive/index.vue` 等 RPM 列表 | T3 逐页接入同一模式 |
| `docs/superpowers/specs/2026-07-15-mobile-list-visibility-design.md` | 完成后改状态为已实现 |

---

### Task 1: T1 — 全局取消表格固定列遮挡

**Files:**
- Modify: `plus-ui-ts/src/assets/styles/mobile.scss`

- [x] **Step 1: 在 `@media (max-width: $mobile-max)` 内追加固定列规则**

在现有「表格可横滑」规则之后插入：

```scss
  // 取消左右固定列：避免操作列盖住主信息（仍可横滑看全表）
  .el-table {
    .el-table__fixed,
    .el-table__fixed-right,
    .el-table__fixed-left {
      display: none !important;
    }

    .el-table__fixed-right-patch,
    .el-table__fixed-left-patch {
      display: none !important;
    }

    // 固定列隐藏后，表体占满，操作列回到文档流随横滑
    .el-table__body-wrapper,
    .el-table__header-wrapper {
      width: 100% !important;
    }
  }

  .el-table .el-button.is-link {
    padding: 4px 6px;
    margin: 0;
  }
```

- [x] **Step 2: 验证样式可编译**

Run（PowerShell，前端 dev 已在 80 端口时）:

```powershell
curl.exe -sS -o NUL -w "%{http_code}" "http://127.0.0.1:80/src/assets/styles/mobile.scss"
```

Expected: `200`

- [x] **Step 3: Commit**

```bash
git add plus-ui-ts/src/assets/styles/mobile.scss
git commit -m "fix(ui): 移动端取消表格固定列遮挡主信息"
```

---

### Task 2: 新增 `MobileDataCard` 与 `useMobileListView`

**Files:**
- Create: `plus-ui-ts/src/components/Page/MobileDataCard.vue`
- Create: `plus-ui-ts/src/composables/useMobileListView.ts`

- [x] **Step 1: 创建 composable**

```ts
import { computed, ref, watch } from 'vue';
import { useAppStore } from '@/store/modules/app';

/**
 * 移动列表视图辅助：断点与筛选默认折叠。
 * showSearch 初始值在移动端为 false，切到桌面时若需展开可自行 true。
 */
export function useMobileListView(options?: { collapseSearchOnMobile?: boolean }) {
  const appStore = useAppStore();
  const isMobile = computed(() => appStore.device === 'mobile');
  const collapseSearchOnMobile = options?.collapseSearchOnMobile !== false;

  const showSearch = ref(!(collapseSearchOnMobile && appStore.device === 'mobile'));

  watch(
    () => appStore.device,
    (device) => {
      if (!collapseSearchOnMobile) return;
      if (device === 'mobile') {
        showSearch.value = false;
      }
    }
  );

  return { isMobile, showSearch };
}
```

- [x] **Step 2: 创建 MobileDataCard.vue**

```vue
<template>
  <div class="mobile-data-card">
    <div class="mobile-data-card__header">
      <div class="mobile-data-card__titles">
        <div class="mobile-data-card__title" :title="title">{{ title || '—' }}</div>
        <div v-if="subtitle" class="mobile-data-card__subtitle">{{ subtitle }}</div>
      </div>
      <div v-if="$slots.status" class="mobile-data-card__status">
        <slot name="status" />
      </div>
    </div>

    <div v-if="fields.length || $slots.fields" class="mobile-data-card__fields">
      <slot name="fields">
        <div v-for="(f, i) in fields" :key="i" class="mobile-data-card__field">
          <span class="label">{{ f.label }}</span>
          <span class="value">{{ f.value ?? '—' }}</span>
        </div>
      </slot>
    </div>

    <div v-if="$slots.actions || $slots.more" class="mobile-data-card__actions" @click.stop>
      <slot name="actions" />
      <el-dropdown v-if="$slots.more" trigger="click">
        <el-button link type="primary" size="small">
          更多
          <el-icon class="el-icon--right"><ArrowDown /></el-icon>
        </el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <slot name="more" />
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ArrowDown } from '@element-plus/icons-vue';

export interface MobileDataCardField {
  label: string;
  value?: string | number | null;
}

withDefaults(
  defineProps<{
    title?: string;
    subtitle?: string;
    fields?: MobileDataCardField[];
  }>(),
  {
    title: '',
    subtitle: '',
    fields: () => []
  }
);
</script>

<style scoped lang="scss">
.mobile-data-card {
  background: var(--bg-card, #fff);
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: 12px;
  padding: 12px 14px;
  margin-bottom: 10px;

  &__header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 8px;
  }

  &__title {
    font-size: 15px;
    font-weight: 600;
    color: var(--text-primary, #1e293b);
    line-height: 1.35;
    word-break: break-word;
  }

  &__subtitle {
    margin-top: 2px;
    font-size: 12px;
    color: var(--text-secondary, #64748b);
  }

  &__fields {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 6px 10px;
    margin-bottom: 10px;
  }

  &__field {
    font-size: 12px;
    min-width: 0;

    .label {
      display: block;
      color: var(--text-secondary, #64748b);
      margin-bottom: 2px;
    }

    .value {
      color: var(--text-primary, #1e293b);
      word-break: break-word;
    }
  }

  &__actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 4px 8px;
    border-top: 1px solid var(--border-light, #e2e8f0);
    padding-top: 8px;
  }
}
</style>
```

说明：`more` 插槽内放 `el-dropdown-item`（各页自行包一层并绑 `@click`）。若某页操作 ≤2 个，可不传 `more`。

- [x] **Step 3: Commit**

```bash
git add plus-ui-ts/src/components/Page/MobileDataCard.vue plus-ui-ts/src/composables/useMobileListView.ts
git commit -m "feat(ui): 新增移动列表卡片与 useMobileListView"
```

---

### Task 3: T2 — 项目申报列表移动卡片 + 筛选折叠

**Files:**
- Modify: `plus-ui-ts/src/views/rpm/project/index.vue`

- [x] **Step 1: 引入 composable 与卡片，替换 showSearch 初始化**

在 `<script setup>` 中（约 `showSearch = ref(true)` 处）改为：

```ts
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { isMobile, showSearch } = useMobileListView();
```

删除原 `const showSearch = ref(true);`。

- [x] **Step 2: 模板中表格外包一层条件渲染**

在主列表 `el-table`（约第 120–218 行，非 dialog 内成员表）外包：

```vue
<!-- 桌面表格 -->
<el-table v-if="!isMobile" v-loading="loading" :data="projectList" ...>
  ...原列不变...
</el-table>

<!-- 移动卡片 -->
<div v-else v-loading="loading" class="mobile-card-list">
  <MobileDataCard
    v-for="row in projectList"
    :key="row.projectId"
    :title="row.projectName"
    :subtitle="row.projectNo"
    :fields="[
      { label: t('projectApply.tableColumns.leader'), value: row.leaderNickName },
      { label: t('projectApply.tableColumns.undertakingDept'), value: row.undertakingDeptName },
      { label: t('projectApply.tableColumns.totalBudget'), value: formatAmount(row.totalBudgetAmount) },
      { label: t('projectApply.tableColumns.createTime'), value: row.createTime }
    ]"
  >
    <template #status>
      <el-tag :type="getProjectStatusTagType(row.projectStatus)" effect="light" size="small">
        <dict-tag :options="rpm_project_status" :value="row.projectStatus" />
      </el-tag>
    </template>
    <template #actions>
      <el-button v-hasPermi="['rpm:project:edit']" link type="primary" size="small" @click="handleUpdate(row)">
        {{ t('projectApply.actions.edit') }}
      </el-button>
      <el-button
        v-if="row.applyStatus === '0'"
        v-hasPermi="['rpm:project:remove']"
        link
        type="danger"
        size="small"
        @click="handleDelete(row)"
      >
        {{ t('projectApply.actions.delete') }}
      </el-button>
    </template>
    <template #more>
      <el-dropdown-item
        v-if="row.applyStatus === '0'"
        v-hasPermi="['rpm:project:submitPre']"
        @click="handleSubmitPre(row)"
      >
        {{ t('projectApply.actions.submitPre') }}
      </el-dropdown-item>
      <el-dropdown-item
        v-if="row.applyStatus === '1'"
        v-hasPermi="['rpm:project:submitFormal']"
        @click="handleSubmitFormal(row)"
      >
        {{ t('projectApply.actions.submitFormal') }}
      </el-dropdown-item>
    </template>
  </MobileDataCard>
  <el-empty v-if="!loading && !projectList.length" :description="t('projectApply.empty') || '暂无数据'" />
</div>
```

注意：`el-empty` 的 i18n key 若不存在则用字面量 `'暂无数据'`。成员表 dialog 内 `fixed="right"` 不必改（T1 CSS 已兜底）。

- [x] **Step 3: 手工验收清单**

DevTools 宽度 390：进入 `/rpm/...` 项目申报路由 → 筛选区默认隐藏 → 卡片可见名称/编号 → 编辑/删除可用。

- [x] **Step 4: Commit**

```bash
git add plus-ui-ts/src/views/rpm/project/index.vue
git commit -m "feat(ui): 项目申报移动端列表卡片化"
```

---

### Task 4: T2 — 项目管理筛选折叠 + 窄屏强制卡片

**Files:**
- Modify: `plus-ui-ts/src/views/rpm/project/manage/index.vue`

- [x] **Step 1: 引入 useMobileListView，窄屏强制 card**

```ts
import { useMobileListView } from '@/composables/useMobileListView';

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });
const viewMode = ref<'table' | 'card'>('card');
const filterCollapsed = ref(true);

watch(
  isMobile,
  (mobile) => {
    if (mobile) {
      viewMode.value = 'card';
      filterCollapsed.value = true;
    }
  },
  { immediate: true }
);

const effectiveViewMode = computed(() => (isMobile.value ? 'card' : viewMode.value));
```

将模板中所有 `viewMode === 'table'/'card'` 改为 `effectiveViewMode`；桌面 radio 仍绑 `viewMode`，窄屏可 `v-if="!isMobile"` 隐藏切换。

- [x] **Step 2: 筛选区折叠**

在 `filter-panel` 的 `el-form` 外包：

```vue
<div class="mb-3">
  <el-button v-if="isMobile" text type="primary" @click="filterCollapsed = !filterCollapsed">
    {{ filterCollapsed ? '展开筛选' : '收起筛选' }}
  </el-button>
  <el-form v-show="!isMobile || !filterCollapsed" :inline="true" :model="filters" class="filter-panel">
    ...原筛选项...
  </el-form>
</div>
```

- [x] **Step 3: 确认卡片列表已渲染**

确保 `effectiveViewMode === 'card'` 时使用现有 `ProjectPortfolioCard` 列表（若当前仅 table 分支有数据，把 card 分支补全为与 table 同源 `inProgressList` / `archivedList`）。卡片 footer 操作过多时，将「变动申请/过程记录」等收进 `el-dropdown`「更多」（可直接改 `ProjectPortfolioCard.vue` 的 `card-actions`：前两个 link 外露，其余进 dropdown）。

- [x] **Step 4: Commit**

```bash
git add plus-ui-ts/src/views/rpm/project/manage/index.vue plus-ui-ts/src/views/rpm/project/components/ProjectPortfolioCard.vue
git commit -m "feat(ui): 项目管理移动端强制卡片并折叠筛选"
```

---

### Task 5: T3 — 其余 RPM 列表接入（同构批次）

对下表每一页重复同一模式（可一个 commit 一批，建议每批 ≤4 页）。

**模式（每页）：**

1. `const { isMobile, showSearch } = useMobileListView();`（若页有 `showSearch`）；无 right-toolbar 的内联筛选则用 `filterCollapsed` + `v-show` 同 Task 4。
2. 主 `el-table`：`v-if="!isMobile"`。
3. 旁挂 `v-else` 的 `MobileDataCard` 列表：`title` = 名称字段，`subtitle` = 编号，`fields` = 2～4 个关键列，`actions`/`more` = 原操作列按钮（保留 `v-hasPermi`）。

**清单：**

| 文件 | title 字段（典型） |
|------|-------------------|
| `views/rpm/project/historicalArchive/index.vue` | projectName |
| `views/rpm/project/budget/index.vue` | projectName / budget 标题 |
| `views/rpm/project/budget/item/index.vue` | itemName |
| `views/rpm/project/budgetExecution/index.vue` | 主名称列 |
| `views/rpm/project/milestone/index.vue` | milestoneName / projectName |
| `views/rpm/project/milestone/detail/index.vue` | 明细标题列 |
| `views/rpm/project/changeRequest/index.vue` | 主名称列 |
| `views/rpm/project/statusRequest/index.vue` | 主名称列 |
| `views/rpm/project/periodRecord/index.vue` | 主名称列 |
| `views/rpm/project/projectFile/index.vue` | fileName |
| `views/rpm/project/achievement/index.vue` | achievementName |
| `views/rpm/project/acceptance/index.vue` | 主名称列 |
| `views/rpm/project/collectionSubmit/index.vue` | 主名称列 |
| `views/rpm/apply/plan/index.vue` | planName |
| `views/rpm/apply/rule/index.vue` | ruleName |
| `views/rpm/approval/manage/index.vue` | 主名称列 |
| `views/rpm/project/components/ProjectTerminatePanel.vue` | 若含独立列表则同构 |

- [x] **Step 1: 批次 A** — historicalArchive、budget、budget/item、budgetExecution  
- [x] **Step 2: Commit A** — `feat(ui): RPM 经费/归档列表移动卡片化`  
- [x] **Step 3: 批次 B** — milestone、milestone/detail、changeRequest、statusRequest  
- [x] **Step 4: Commit B** — `feat(ui): RPM 里程碑/申请列表移动卡片化`  
- [x] **Step 5: 批次 C** — periodRecord、projectFile、achievement、acceptance、collectionSubmit  
- [x] **Step 6: Commit C** — `feat(ui): RPM 过程/成果列表移动卡片化`  
- [x] **Step 7: 批次 D** — apply/plan、apply/rule、approval/manage、ProjectTerminatePanel（若适用）  
- [x] **Step 8: Commit D** — `feat(ui): RPM 申报规则与审批列表移动卡片化`  

每批验收：390 宽下该页可见 title，筛选默认折叠（有 showSearch 的页）。

---

### Task 6: 规格收尾

**Files:**
- Modify: `docs/superpowers/specs/2026-07-15-mobile-list-visibility-design.md`

- [ ] **Step 1: 将状态改为「已实现」**，并在文末加一句实现日期与 T1–T3 完成说明。

- [ ] **Step 2: Commit**

```bash
git add docs/superpowers/specs/2026-07-15-mobile-list-visibility-design.md
git commit -m "docs(ui): 标记移动端列表可读性规格为已实现"
```

---

## Spec coverage check

| 规格要求 | 任务 |
|----------|------|
| §3.1 全站取消 fixed 遮挡 | Task 1 |
| §3.2 MobileDataCard + RPM 卡片 | Task 2–5 |
| §3.2 项目管理/申报优先 | Task 3–4 |
| §3.3 筛选默认折叠 | Task 3–5（useMobileListView / filterCollapsed） |
| 系统页仅兜底 | Task 1（无卡片任务） |
| 非目标不实施 | 无工作流/系统卡片任务 |

## 风险提示（执行时）

- Element Plus 固定列 DOM 类名若版本差异，Task 1 需在 DevTools 确认 `.el-table__fixed-right` 被隐藏。
- `el-dropdown-item` 上 `v-hasPermi` 若无效，改为外层 `div v-hasPermi` 包住 item。
- 项目管理已有 `ProjectPortfolioCard`：不要重复造第二套卡片，只强制 viewMode + 折叠筛选 + 操作收敛。
