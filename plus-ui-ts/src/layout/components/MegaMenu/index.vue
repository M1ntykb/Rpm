<template>
  <teleport to="body">
    <div v-if="visible" class="portal-mega" :class="{ 'is-mobile': isMobile }">
      <div class="portal-mega__mask" @click="close" />
      <div class="portal-mega__panel" role="dialog" aria-modal="true" :aria-label="panelTitle">
        <div class="portal-mega__header">
          <div class="portal-mega__title">
            <svg-icon v-if="rootIcon" :icon-class="rootIcon" class="mr-2" />
            <span>{{ panelTitle }}</span>
          </div>
          <el-input
            v-model="keyword"
            clearable
            class="portal-mega__search"
            :placeholder="t('portal.filterPlaceholder')"
            :prefix-icon="Search"
          />
          <el-button text class="portal-mega__close" @click="close">
            <el-icon :size="18"><Close /></el-icon>
          </el-button>
        </div>
        <el-scrollbar class="portal-mega__body">
          <div v-if="filteredSections.length" class="portal-mega__grid">
            <section v-for="(section, idx) in filteredSections" :key="section.title + idx" class="portal-mega__section">
              <h4 class="portal-mega__section-title">
                <svg-icon :icon-class="section.icon || 'menu'" />
                <span>{{ menuTitle(section.title) }}</span>
              </h4>
              <div class="portal-mega__items">
                <button
                  v-for="item in section.items"
                  :key="item.path"
                  type="button"
                  class="portal-mega__item"
                  @click="goItem(item)"
                >
                  <svg-icon :icon-class="item.icon || 'menu'" />
                  <span>{{ menuTitle(item.title) }}</span>
                </button>
              </div>
            </section>
          </div>
          <el-empty v-else :description="t('portal.noMatch')" :image-size="72" />
        </el-scrollbar>
      </div>
    </div>
  </teleport>
</template>

<script setup lang="ts">
import { Close, Search } from '@element-plus/icons-vue';
import { useI18n } from 'vue-i18n';
import { refDebounced } from '@vueuse/core';
import { useAppStore } from '@/store/modules/app';
import { usePortalStore } from '@/store/modules/portal';
import { PortalMegaItem } from '@/utils/portalNav';
import { translateRouteTitle } from '@/utils/i18n';
import { isHttp } from '@/utils/validate';
import { openTrustedExternalUrl } from '@/utils/securityUrl';

const { t, locale } = useI18n();
const router = useRouter();
const portalStore = usePortalStore();
const appStore = useAppStore();
const menuTitle = (title: unknown): string => {
  void locale.value;
  return translateRouteTitle(title == null ? '' : String(title));
};

const keyword = ref('');
// 关键词防抖，避免长 computed 链在每个按键时全量重算
const debouncedKeyword = refDebounced(keyword, 150);
const visible = computed(() => portalStore.megaMenuVisible);
const isMobile = computed(() => appStore.device === 'mobile');
const panelTitle = computed(() => menuTitle(portalStore.activeRoot?.meta?.title) || t('portal.appCenter'));
const rootIcon = computed(() => {
  const icon = String(portalStore.activeRoot?.meta?.icon ?? '');
  return icon && icon !== '#' ? icon : '';
});

const filteredSections = computed(() => {
  const q = (debouncedKeyword.value ?? '').trim().toLowerCase();
  const sections = portalStore.megaSections;
  if (!q) return sections;
  return sections
    .map((section) => ({
      ...section,
      items: section.items.filter((item) => {
        const tr = menuTitle(item.title).toLowerCase();
        return tr.includes(q) || item.title.toLowerCase().includes(q) || item.path.toLowerCase().includes(q);
      })
    }))
    .filter((section) => section.items.length > 0);
});

const close = () => portalStore.closeMegaMenu();

const goItem = (item: PortalMegaItem) => {
  close();
  if (isHttp(item.path)) {
    openTrustedExternalUrl(item.path);
    return;
  }
  if (item.query) {
    try {
      const query = JSON.parse(item.query);
      router.push({ path: item.path, query });
      return;
    } catch {
      /* fallthrough */
    }
  }
  router.push(item.path);
};

const onKeydown = (e: KeyboardEvent) => {
  if (e.key === 'Escape' && visible.value) {
    close();
  }
  if (e.altKey && (e.key === 'a' || e.key === 'A')) {
    e.preventDefault();
    if (visible.value) close();
    else portalStore.openMegaMenu();
  }
};

watch(visible, (v) => {
  if (v) keyword.value = '';
});

onMounted(() => window.addEventListener('keydown', onKeydown));
onBeforeUnmount(() => window.removeEventListener('keydown', onKeydown));
</script>
