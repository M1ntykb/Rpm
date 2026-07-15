<template>
  <div class="sidebar-inner" :class="[sideTheme, { 'has-logo': showLogo }]" :style="{ backgroundColor: bgColor }">
    <logo v-if="showLogo" :collapse="isCollapse" />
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
import { RouteRecordRaw } from 'vue-router';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const route = useRoute();
const appStore = useAppStore();
const settingsStore = useSettingsStore();
const permissionStore = usePermissionStore();
const portalStore = usePortalStore();
const sidebarRouters = computed<RouteRecordRaw[]>(() => permissionStore.getSidebarRoutes());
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
</script>

<style lang="scss" scoped>
.sidebar-inner {
  height: 100%;
  display: flex;
  flex-direction: column;
}
</style>
