<template>
  <div class="sidebar-inner" :class="[sideTheme, { 'has-logo': showLogo }]" :style="{ backgroundColor: bgColor }">
    <logo v-if="showLogo" :collapse="isCollapse" />
    <!-- 移动端门户：一级业务域切换（桌面靠 PortalRail，手机端轨被隐藏） -->
    <div v-if="showMobileRoots" class="mobile-portal-roots">
      <div class="mobile-portal-roots__title">{{ t('portal.primaryModules') }}</div>
      <div class="mobile-portal-roots__list">
        <button
          v-for="item in portalRoots"
          :key="item.path"
          type="button"
          class="mobile-portal-roots__item"
          :class="{ 'is-active': isRootActive(item.path) }"
          @click="onSelectRoot(item.path)"
        >
          <svg-icon :icon-class="iconOf(item)" class="mobile-portal-roots__icon" />
          <span>{{ rootTitle(item) }}</span>
        </button>
      </div>
    </div>
    <el-scrollbar :class="sideTheme" wrap-class="scrollbar-wrapper">
      <transition :enter-active-class="proxy?.animate.menuSearchAnimate.enter" mode="out-in">
        <el-menu
          :default-active="activeMenu"
          :collapse="isCollapse"
          :background-color="bgColor"
          :text-color="textColor"
          :unique-opened="true"
          :active-text-color="theme"
          :collapse-transition="false"
          :popper-offset="12"
          mode="vertical"
          class="sidebar-menu"
        >
          <sidebar-item
            v-for="(r, index) in sidebarRouters"
            :key="r.path + index"
            :item="r"
            :base-path="menuBasePath(r)"
          />
        </el-menu>
      </transition>
    </el-scrollbar>
  </div>
</template>

<script setup lang="ts">
import Logo from './Logo.vue';
import SidebarItem from './SidebarItem.vue';
import variables from '@/assets/styles/variables.module.scss';
import { useAppStore } from '@/store/modules/app';
import { useSettingsStore } from '@/store/modules/settings';
import { usePermissionStore } from '@/store/modules/permission';
import { usePortalStore } from '@/store/modules/portal';
import { translateRouteTitle } from '@/utils/i18n';
import { isHttp } from '@/utils/validate';
import { openTrustedExternalUrl } from '@/utils/securityUrl';
import { RouteRecordRaw } from 'vue-router';
import { useI18n } from 'vue-i18n';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t, locale } = useI18n();

const route = useRoute();
const router = useRouter();
const appStore = useAppStore();
const settingsStore = useSettingsStore();
const permissionStore = usePermissionStore();
const portalStore = usePortalStore();
const sidebarRouters = computed<RouteRecordRaw[]>(() => permissionStore.getSidebarRoutes());
const portalRoots = computed(() => portalStore.roots);
const showMobileRoots = computed(
  () => settingsStore.portalNav && appStore.device === 'mobile' && portalRoots.value.length > 0
);
// 门户模式下 Logo 在图标轨顶部，侧栏不再重复
const showLogo = computed(() => settingsStore.sidebarLogo && !settingsStore.portalNav);

/** 门户域内侧栏：子路由为相对 path，base 取当前一级根（保证 leading /） */
const menuBasePath = (r: RouteRecordRaw) => {
  const raw =
    settingsStore.portalNav && portalStore.activeRootPath ? portalStore.activeRootPath : r.path;
  const p = String(raw || '');
  if (!p || p.startsWith('http') || p.startsWith('/')) return p;
  return `/${p}`;
};
const sideTheme = computed(() => settingsStore.sideTheme);
const theme = computed(() => settingsStore.theme);
// 门户二级侧栏始终展开文字菜单，避免被 classic collapse 挤成图标轨
const isCollapse = computed(() => (settingsStore.portalNav ? false : !appStore.sidebar.opened));

const activeMenu = computed(() => {
  const { meta, path } = route;
  if (meta.activeMenu) {
    return meta.activeMenu;
  }
  return path;
});

const bgColor = computed(() => (sideTheme.value === 'theme-dark' ? variables.menuBackground : variables.menuLightBackground));
const textColor = computed(() => (sideTheme.value === 'theme-dark' ? variables.menuColor : variables.menuLightColor));

const rootTitle = (item: RouteRecordRaw) => {
  void locale.value;
  return translateRouteTitle(String(item.meta?.title ?? ''));
};
const iconOf = (item: RouteRecordRaw) => {
  const icon = String(item.meta?.icon ?? '');
  return icon && icon !== '#' ? icon : 'menu';
};
const isRootActive = (path: string) => portalStore.activeRootPath === path;

const onSelectRoot = (path: string) => {
  if (isHttp(path)) {
    openTrustedExternalUrl(path);
    return;
  }
  const leaf = portalStore.setActiveRoot(path, { forceOpen: true });
  if (leaf) {
    router.push(leaf);
  }
};
</script>

<style lang="scss" scoped>
.sidebar-inner {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.mobile-portal-roots {
  flex-shrink: 0;
  padding: 10px 10px 8px;
  border-bottom: 1px solid var(--border-light, #e2e8f0);

  &__title {
    margin-bottom: 8px;
    padding: 0 4px;
    font-size: 12px;
    color: var(--el-text-color-secondary, #909399);
  }

  &__list {
    display: flex;
    flex-direction: column;
    gap: 4px;
    max-height: 40vh;
    overflow-y: auto;
  }

  &__item {
    display: flex;
    align-items: center;
    gap: 8px;
    width: 100%;
    padding: 8px 10px;
    border: none;
    border-radius: 8px;
    background: transparent;
    color: inherit;
    text-align: left;
    font-size: 13px;
    line-height: 1.3;
    cursor: pointer;

    &:active {
      background: rgba(0, 0, 0, 0.04);
    }

    &.is-active {
      background: color-mix(in srgb, var(--el-color-primary) 12%, transparent);
      color: var(--el-color-primary);
      font-weight: 600;
    }
  }

  &__icon {
    flex-shrink: 0;
    font-size: 16px;
  }
}
</style>
