<template>
  <aside class="portal-rail" aria-label="一级模块">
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
  </aside>
</template>

<script setup lang="ts">
import logo from '@/assets/logo/logo.png';
import { usePortalStore } from '@/store/modules/portal';
import { useSettingsStore } from '@/store/modules/settings';
import { shortPortalTitle } from '@/utils/portalNav';
import { isHttp } from '@/utils/validate';
import { RouteRecordRaw } from 'vue-router';

const router = useRouter();
const portalStore = usePortalStore();
const settingsStore = useSettingsStore();
const showLogo = computed(() => settingsStore.sidebarLogo);
const roots = computed(() => portalStore.roots);

const fullTitle = (item: RouteRecordRaw) => String(item.meta?.title ?? '');
const shortTitle = (item: RouteRecordRaw) => shortPortalTitle(fullTitle(item));
const iconOf = (item: RouteRecordRaw) => {
  const icon = String(item.meta?.icon ?? '');
  return icon && icon !== '#' ? icon : 'menu';
};

const isActive = (path: string) => portalStore.activeRootPath === path;

const onSelect = (path: string) => {
  if (isHttp(path)) {
    window.open(path, '_blank');
    return;
  }
  portalStore.setActiveRoot(path, { toggleSecondary: true });
};

const goHome = () => {
  router.push('/index');
};
</script>
