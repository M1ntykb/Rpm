<template>
  <div
    ref="rootRef"
    class="top-search"
    :class="{ 'is-open': panelOpen, 'is-focused': focused, 'is-mobile-open': mobileOpen }"
  >
    <div class="top-search__bar" @click="focusInput">
      <button
        type="button"
        class="top-search__type"
        :title="t('topSearch.switchTypeHint')"
        @click.stop="toggleSearchType"
      >
        <span>{{ t(currentTypeLabelKey) }}</span>
        <el-icon class="top-search__type-icon"><Sort /></el-icon>
      </button>
      <span class="top-search__divider" aria-hidden="true"></span>
      <input
        ref="inputRef"
        v-model="query"
        class="top-search__input"
        type="search"
        autocomplete="off"
        :placeholder="t(currentPlaceholderKey)"
        @focus="onFocus"
        @keydown.enter.prevent="onSubmit"
        @keydown.esc.prevent="closePanel"
        @keydown.down.prevent="moveActive(1)"
        @keydown.up.prevent="moveActive(-1)"
      />
      <button type="button" class="top-search__submit" :aria-label="t('navbar.search')" @click.stop="onSubmit">
        <svg-icon icon-class="search" />
      </button>
    </div>

    <transition name="top-search-panel">
      <div v-show="panelOpen" class="top-search__panel" role="listbox">
        <template v-if="!query.trim()">
          <div class="top-search__panel-head">
            <span>{{ t('topSearch.recent') }}</span>
            <button v-if="recentList.length" type="button" class="top-search__clear" @click="clearRecent">
              {{ t('topSearch.clearRecent') }}
            </button>
          </div>
          <div v-if="recentList.length === 0" class="top-search__empty">{{ t('topSearch.recentEmpty') }}</div>
          <ul v-else class="top-search__list">
            <li
              v-for="(item, index) in recentList"
              :key="`recent-${item.path}-${item.title}`"
              class="top-search__item"
              :class="{ 'is-active': activeIndex === index }"
              @mousedown.prevent="selectItem(item)"
              @mouseenter="activeIndex = index"
            >
              <svg-icon :icon-class="item.icon || 'search'" class="top-search__item-icon" />
              <span class="top-search__item-title">{{ item.displayTitle || item.title }}</span>
            </li>
          </ul>
        </template>
        <template v-else>
          <div class="top-search__panel-head">
            <span>{{ t('topSearch.results') }}</span>
            <span class="top-search__count">{{ resultList.length }}</span>
          </div>
          <div v-if="contentLoading" class="top-search__empty">{{ t('topSearch.searching') }}</div>
          <div v-else-if="resultList.length === 0" class="top-search__empty">{{ t(currentNoResultKey) }}</div>
          <ul v-else class="top-search__list">
            <li
              v-for="(item, index) in resultList"
              :key="`hit-${item.path}`"
              class="top-search__item"
              :class="{ 'is-active': activeIndex === index }"
              @mousedown.prevent="selectItem(item)"
              @mouseenter="activeIndex = index"
            >
              <svg-icon :icon-class="item.icon || 'component'" class="top-search__item-icon" />
              <span class="top-search__item-title">{{ item.displayTitle || item.title }}</span>
            </li>
          </ul>
        </template>
      </div>
    </transition>
  </div>
</template>

<script setup lang="ts" name="layoutTopSearch">
import { Sort } from '@element-plus/icons-vue';
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { getNormalPath } from '@/utils/ruoyi';
import { isHttp } from '@/utils/validate';
import { openTrustedExternalUrl } from '@/utils/securityUrl';
import { usePermissionStore } from '@/store/modules/permission';
import { translateRouteTitle } from '@/utils/i18n';
import type { RouteRecordRaw } from 'vue-router';

type SearchRouteItem = {
  path: string;
  icon: string;
  title: string;
  displayTitle: string;
};

type SearchType = 'feature' | 'content';

const RECENT_LIMIT = 8;
const recentStorageKey = (type: SearchType) => `rpm_top_search_recent_${type}`;

const { t, locale } = useI18n();
const router = useRouter();
const routes = computed(() => usePermissionStore().routes);

const rootRef = ref<HTMLElement>();
const inputRef = ref<HTMLInputElement>();
const focused = ref(false);
const panelOpen = ref(false);
const mobileOpen = ref(false);
const query = ref('');
const searchType = ref<SearchType>('feature');
const menuList = ref<SearchRouteItem[]>([]);
const contentHits = ref<SearchRouteItem[]>([]);
const contentLoading = ref(false);
const recentList = ref<SearchRouteItem[]>([]);
const activeIndex = ref(-1);
let contentSearchSeq = 0;

const currentTypeLabelKey = computed(() =>
  searchType.value === 'content' ? 'topSearch.typeContent' : 'topSearch.typeFeature'
);
const currentPlaceholderKey = computed(() =>
  searchType.value === 'content' ? 'topSearch.placeholderContent' : 'topSearch.placeholderFeature'
);
const currentNoResultKey = computed(() =>
  searchType.value === 'content' ? 'topSearch.noResultContent' : 'topSearch.noResultFeature'
);

const filteredRoutes = computed(() => {
  void locale.value;
  const q = query.value.trim().toLowerCase();
  if (!q) return [];
  return menuList.value
    .filter((item) => {
      const raw = String(item.title || '').toLowerCase();
      const translated = String(item.displayTitle || item.title || '').toLowerCase();
      return raw.includes(q) || translated.includes(q);
    })
    .slice(0, 20);
});

const resultList = computed(() => (searchType.value === 'content' ? contentHits.value : filteredRoutes.value));
const visibleList = computed(() => (query.value.trim() ? resultList.value : recentList.value));

const loadRecent = () => {
  try {
    const raw = localStorage.getItem(recentStorageKey(searchType.value));
    recentList.value = raw ? (JSON.parse(raw) as SearchRouteItem[]) : [];
  } catch {
    recentList.value = [];
  }
};

const saveRecent = (item: SearchRouteItem) => {
  const next = [item, ...recentList.value.filter((x) => x.path !== item.path)].slice(0, RECENT_LIMIT);
  recentList.value = next;
  localStorage.setItem(recentStorageKey(searchType.value), JSON.stringify(next));
};

const clearRecent = () => {
  recentList.value = [];
  localStorage.removeItem(recentStorageKey(searchType.value));
};

const generateRoutes = (routeList: RouteRecordRaw[], basePath = '', prefixTitle: string[] = []): SearchRouteItem[] => {
  let res: SearchRouteItem[] = [];
  routeList.forEach((r) => {
    if (r.hidden) return;
    const p = r.path.length > 0 && r.path[0] === '/' ? r.path : '/' + r.path;
    const path = !isHttp(r.path) ? getNormalPath(basePath + p) : r.path;
    const titleParts = [...prefixTitle];
    if (r.meta?.title) {
      titleParts.push(String(r.meta.title));
      if (r.redirect !== 'noRedirect') {
        const title = titleParts.join('/');
        res.push({
          path,
          icon: String(r.meta?.icon || 'component'),
          title,
          displayTitle: titleParts.map((part) => translateRouteTitle(part)).join(' / ')
        });
      }
    }
    if (r.children) {
      res = [...res, ...generateRoutes(r.children, path, titleParts)];
    }
  });
  return res;
};

const refreshMenuList = () => {
  menuList.value = generateRoutes(routes.value as RouteRecordRaw[]);
};

const searchContent = async (keyword: string) => {
  const q = keyword.trim();
  const seq = ++contentSearchSeq;
  if (!q) {
    contentHits.value = [];
    contentLoading.value = false;
    return;
  }
  contentLoading.value = true;
  try {
    const res = await listProject({ projectName: q, pageNum: 1, pageSize: 20 } as any);
    if (seq !== contentSearchSeq) return;
    const rows = (res as any)?.rows ?? (res as any)?.data ?? [];
    contentHits.value = (Array.isArray(rows) ? rows : []).map((row: any) => {
      const id = row.projectId;
      const name = String(row.projectName || id || '');
      const no = row.projectNo ? String(row.projectNo) : '';
      return {
        path: `/rpm/project/manage?projectId=${id}`,
        icon: 'guide',
        title: name,
        displayTitle: no ? `${name}（${no}）` : name
      };
    });
  } catch {
    if (seq !== contentSearchSeq) return;
    contentHits.value = [];
  } finally {
    if (seq === contentSearchSeq) {
      contentLoading.value = false;
    }
  }
};

const focusInput = () => {
  inputRef.value?.focus();
};

const onFocus = () => {
  focused.value = true;
  panelOpen.value = true;
  if (searchType.value === 'feature') {
    refreshMenuList();
  }
  loadRecent();
  activeIndex.value = -1;
};

const closePanel = () => {
  panelOpen.value = false;
  focused.value = false;
  mobileOpen.value = false;
  activeIndex.value = -1;
};

/** 点击切换：功能 ↔ 内容，标签与搜索内容同步切换 */
const toggleSearchType = () => {
  searchType.value = searchType.value === 'feature' ? 'content' : 'feature';
  query.value = '';
  contentHits.value = [];
  activeIndex.value = -1;
  loadRecent();
  if (searchType.value === 'feature') {
    refreshMenuList();
  }
  panelOpen.value = true;
  focused.value = true;
  nextTick(() => focusInput());
};

const selectItem = (item: SearchRouteItem) => {
  saveRecent(item);
  query.value = '';
  closePanel();
  if (isHttp(item.path)) {
    openTrustedExternalUrl(item.path);
    return;
  }
  router.push(item.path);
};

const onSubmit = () => {
  const list = visibleList.value;
  if (activeIndex.value >= 0 && list[activeIndex.value]) {
    selectItem(list[activeIndex.value]);
    return;
  }
  if (list.length > 0) {
    selectItem(list[0]);
  }
};

const moveActive = (step: number) => {
  const list = visibleList.value;
  if (!list.length) {
    activeIndex.value = -1;
    return;
  }
  const next = activeIndex.value + step;
  if (next < 0) {
    activeIndex.value = list.length - 1;
  } else if (next >= list.length) {
    activeIndex.value = 0;
  } else {
    activeIndex.value = next;
  }
};

const onDocPointerDown = (event: MouseEvent) => {
  const target = event.target as Node | null;
  if (!rootRef.value || !target) return;
  if (!rootRef.value.contains(target)) {
    closePanel();
  }
};

watch(query, (val) => {
  activeIndex.value = -1;
  if (searchType.value === 'content') {
    searchContent(val);
  }
});

watch(
  () => locale.value,
  () => {
    if (panelOpen.value && searchType.value === 'feature') {
      refreshMenuList();
    }
  }
);

onMounted(() => {
  loadRecent();
  document.addEventListener('mousedown', onDocPointerDown);
});

onBeforeUnmount(() => {
  document.removeEventListener('mousedown', onDocPointerDown);
});

const openSearch = () => {
  if (window.matchMedia('(max-width: 991px)').matches) {
    mobileOpen.value = true;
  }
  nextTick(() => {
    onFocus();
    focusInput();
  });
};

defineExpose({ openSearch });
</script>

<style lang="scss" scoped>
.top-search {
  position: relative;
  width: min(520px, 42vw);
  min-width: 240px;
  z-index: 30;
}

.top-search__bar {
  display: flex;
  align-items: center;
  height: 36px;
  padding: 0 12px 0 10px;
  border-radius: 8px;
  background: var(--bg-elevated, #f8fafc);
  border: 1px solid transparent;
  transition:
    background 0.2s ease,
    border-color 0.2s ease,
    box-shadow 0.2s ease;
  cursor: text;
}

.top-search.is-focused .top-search__bar,
.top-search.is-open .top-search__bar {
  background: var(--bg-card, #ffffff);
  border-color: var(--el-color-primary-light-5);
  box-shadow: 0 0 0 3px color-mix(in srgb, var(--el-color-primary) 12%, transparent);
}

.top-search__type {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 100%;
  padding: 0 4px 0 2px;
  border: 0;
  background: transparent;
  color: var(--el-text-color-regular);
  font-size: 13px;
  white-space: nowrap;
  cursor: pointer;
}

.top-search__type-icon {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.top-search__divider {
  width: 1px;
  height: 16px;
  margin: 0 10px 0 6px;
  background: var(--border-medium, #cbd5e1);
  flex-shrink: 0;
}

.top-search__input {
  flex: 1;
  min-width: 0;
  height: 100%;
  border: 0;
  outline: none;
  background: transparent;
  color: var(--el-text-color-primary);
  font-size: 13px;

  &::placeholder {
    color: var(--el-text-color-placeholder);
  }

  &::-webkit-search-cancel-button {
    -webkit-appearance: none;
  }
}

.top-search__submit {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  margin-left: 4px;
  border: 0;
  border-radius: 6px;
  background: transparent;
  color: var(--el-text-color-secondary);
  cursor: pointer;

  &:hover {
    color: var(--el-color-primary);
    background: color-mix(in srgb, var(--el-color-primary) 8%, transparent);
  }
}

.top-search__panel {
  position: absolute;
  top: calc(100% + 8px);
  left: 0;
  right: 0;
  min-height: 120px;
  max-height: min(420px, 60vh);
  padding: 12px 0 8px;
  border-radius: 10px;
  background: var(--bg-card, #ffffff);
  box-shadow: var(--shadow-lg), 0 0 0 1px var(--border-light);
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.top-search__panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px 8px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  font-weight: 500;
}

.top-search__count {
  color: var(--el-text-color-placeholder);
}

.top-search__clear {
  border: 0;
  background: transparent;
  color: var(--el-color-primary);
  font-size: 12px;
  cursor: pointer;
  padding: 0;
}

.top-search__empty {
  padding: 28px 16px;
  text-align: center;
  color: var(--el-text-color-placeholder);
  font-size: 13px;
}

.top-search__list {
  margin: 0;
  padding: 0 8px 4px;
  list-style: none;
  overflow: auto;
}

.top-search__item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  color: var(--el-text-color-primary);
  font-size: 13px;

  &.is-active,
  &:hover {
    background: var(--bg-elevated, #f8fafc);
  }
}

.top-search__item-icon {
  color: var(--el-text-color-secondary);
  flex-shrink: 0;
}

.top-search__item-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.top-search-panel-enter-active,
.top-search-panel-leave-active {
  transition:
    opacity 0.16s ease,
    transform 0.16s ease;
}

.top-search-panel-enter-from,
.top-search-panel-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@media (max-width: 991px) {
  .top-search {
    display: none;
  }

  .top-search.is-mobile-open {
    display: block;
    position: fixed;
    top: 12px;
    left: 12px;
    right: 12px;
    width: auto;
    min-width: 0;
    z-index: 3000;
  }
}
</style>
