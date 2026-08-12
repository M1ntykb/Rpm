<template>
  <aside class="portal-rail" :aria-label="t('portal.primaryModules')">
    <div v-if="showLogo" class="portal-rail__logo" @click="goHome">
      <img :src="logo" alt="logo" />
    </div>
    <el-scrollbar class="portal-rail__scroll">
      <el-tooltip
        v-for="item in roots"
        :key="item.path"
        :content="fullTitle(item)"
        placement="right"
        :show-after="400"
        :disabled="fullTitle(item) === shortTitle(item)"
      >
        <button
          type="button"
          class="portal-rail__item"
          :class="{ 'is-active': isActive(item.path) }"
          @click="onSelect(item.path)"
        >
          <svg-icon :icon-class="iconOf(item)" class="portal-rail__icon" />
          <span class="portal-rail__label">{{ shortTitle(item) }}</span>
        </button>
      </el-tooltip>
    </el-scrollbar>
    <el-tooltip :content="`${t('portal.appCenter')} (Alt+A)`" placement="right" :show-after="400">
      <button
        type="button"
        class="portal-rail__item portal-rail__app-center"
        :class="{ 'is-active': portalStore.megaMenuVisible }"
        :aria-label="`${t('portal.appCenter')} (Alt+A)`"
        @click="onToggleAppCenter"
      >
        <svg-icon icon-class="category" class="portal-rail__icon" />
        <span class="portal-rail__label">{{ t('portal.appCenter') }}</span>
      </button>
    </el-tooltip>
  </aside>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import logo from '@/assets/logo/logo.png';
import { usePortalStore } from '@/store/modules/portal';
import { useSettingsStore } from '@/store/modules/settings';
import { shortPortalTitle } from '@/utils/portalNav';
import { translateRouteTitle } from '@/utils/i18n';
import { isHttp } from '@/utils/validate';
import { openTrustedExternalUrl } from '@/utils/securityUrl';
import { RouteRecordRaw } from 'vue-router';

const { t, locale } = useI18n();
const router = useRouter();
const portalStore = usePortalStore();
const settingsStore = useSettingsStore();
const showLogo = computed(() => settingsStore.sidebarLogo);
const roots = computed(() => portalStore.roots);

const fullTitle = (item: RouteRecordRaw) => {
  void locale.value;
  return translateRouteTitle(String(item.meta?.title ?? ''));
};
const shortTitle = (item: RouteRecordRaw) => shortPortalTitle(fullTitle(item), t('common.menu'));
const iconOf = (item: RouteRecordRaw) => {
  const icon = String(item.meta?.icon ?? '');
  return icon && icon !== '#' ? icon : 'menu';
};

const isActive = (path: string) => portalStore.activeRootPath === path;

const onSelect = (path: string) => {
  if (isHttp(path)) {
    openTrustedExternalUrl(path);
    return;
  }
  portalStore.setActiveRoot(path, { toggleSecondary: true });
};

const onToggleAppCenter = () => {
  if (portalStore.megaMenuVisible) {
    portalStore.closeMegaMenu();
    return;
  }
  portalStore.openMegaMenu();
};

const goHome = () => {
  router.push('/index');
};
</script>
