<template>
  <div :class="classObj" class="app-wrapper" :style="{ '--current-color': theme }">
    <div v-if="showDrawerBg" class="drawer-bg" @click="handleClickOutside" />
    <portal-rail v-if="portalNav && device !== 'mobile'" />
    <side-bar v-if="showSidebar" class="sidebar-container" :class="{ 'portal-secondary': portalNav, 'is-open': portalNav && secondaryOpen }" />
    <div :class="{ hasTagsView: showTagsView, sidebarHide: classicSidebarHide }" class="main-container">
      <div :class="{ 'fixed-header': fixedHeader }">
        <navbar ref="navbarRef" @set-layout="setLayout" @open-app-center="openAppCenter" />
        <tags-view v-if="showTagsView" />
      </div>
      <app-main />
      <settings ref="settingRef" />
    </div>
    <mega-menu v-if="portalNav" />
  </div>
</template>

<script setup lang="ts">
import SideBar from './components/Sidebar/index.vue';
import PortalRail from './components/PortalRail/index.vue';
import MegaMenu from './components/MegaMenu/index.vue';
import { AppMain, Navbar, Settings, TagsView } from './components';
import { useAppStore } from '@/store/modules/app';
import { useSettingsStore } from '@/store/modules/settings';
import { usePortalStore } from '@/store/modules/portal';
import { useNoticeStore } from '@/store/modules/notice';
import { initWebSocket } from '@/utils/websocket';
import { initSSE } from '@/utils/sse';

const route = useRoute();
const appStore = useAppStore();
const settingsStore = useSettingsStore();
const portalStore = usePortalStore();
const theme = computed(() => settingsStore.theme);
const sidebar = computed(() => appStore.sidebar);
const device = computed(() => appStore.device);
const portalNav = computed(() => settingsStore.portalNav);
const secondaryOpen = computed(() => portalStore.secondaryOpen);

/** 门户模式侧栏始终挂载以便宽度动画；经典模式仍按 hide */
const showSidebar = computed(() => (portalNav.value ? true : !sidebar.value.hide));
const classicSidebarHide = computed(() => (!portalNav.value && sidebar.value.hide) || (portalNav.value && !secondaryOpen.value));

const showDrawerBg = computed(() => {
  if (device.value !== 'mobile') return false;
  if (portalNav.value) return secondaryOpen.value;
  return sidebar.value.opened;
});

watch(
  () => ({ mobile: device.value === 'mobile', opened: sidebar.value.opened, secondary: secondaryOpen.value, portal: portalNav.value }),
  ({ mobile, opened, secondary, portal }) => {
    const cls = 'mobile-sidebar-open';
    const open = portal ? secondary : opened;
    if (mobile && open) {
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

const needTagsView = computed(() => settingsStore.tagsView);
/** 窄屏隐藏页签，给业务区多留一行高度；路由仍由侧栏切换 */
const showTagsView = computed(() => needTagsView.value && device.value !== 'mobile');
const fixedHeader = computed(() => settingsStore.fixedHeader);

const classObj = computed(() => {
  // 门户模式不用 hideSidebar（会触发经典 54px 收起样式，与二级推挤动画冲突）
  if (portalNav.value) {
    return {
      hideSidebar: false,
      openSidebar: secondaryOpen.value,
      withoutAnimation: sidebar.value.withoutAnimation,
      mobile: device.value === 'mobile',
      'portal-nav': true,
      'portal-secondary-open': secondaryOpen.value
    };
  }
  return {
    hideSidebar: !sidebar.value.opened,
    openSidebar: sidebar.value.opened,
    withoutAnimation: sidebar.value.withoutAnimation,
    mobile: device.value === 'mobile',
    'portal-nav': false,
    'portal-secondary-open': false
  };
});

const { width } = useWindowSize();
const WIDTH = 992;

watchEffect(() => {
  if (device.value === 'mobile') {
    appStore.closeSideBar({ withoutAnimation: false });
  }
  if (width.value - 1 < WIDTH) {
    appStore.toggleDevice('mobile');
    appStore.closeSideBar({ withoutAnimation: true });
    if (portalNav.value) {
      portalStore.closeSecondary();
    }
  } else {
    appStore.toggleDevice('desktop');
  }
});

watch(
  () => route.path,
  (path) => {
    if (portalNav.value) {
      portalStore.syncFromRoute(path);
    }
    // 移动端点菜单后收起侧栏，避免叠层挡住业务主区
    if (device.value === 'mobile') {
      if (portalNav.value) {
        portalStore.closeSecondary();
      } else {
        appStore.closeSideBar({ withoutAnimation: false });
      }
    }
  },
  { immediate: true }
);

watch(portalNav, (enabled) => {
  portalStore.onPortalNavChange(!!enabled);
  if (enabled) {
    portalStore.syncFromRoute(route.path);
  }
});

watch(
  () => portalStore.roots.length,
  (len) => {
    if (portalNav.value && len > 0) {
      portalStore.syncFromRoute(route.path);
    }
  }
);

const navbarRef = ref<InstanceType<typeof Navbar>>();
const settingRef = ref<InstanceType<typeof Settings>>();

onMounted(() => {
  nextTick(() => {
    navbarRef.value?.initTenantList();
    if (portalNav.value) {
      portalStore.syncFromRoute(route.path);
      portalStore.closeSecondary();
    }
  });
});

onMounted(() => {
  const protocol = window.location.protocol === 'https:' ? 'wss://' : 'ws://';
  initWebSocket(protocol + window.location.host + import.meta.env.VITE_APP_BASE_API + '/resource/websocket');
});

onMounted(() => {
  initSSE(import.meta.env.VITE_APP_BASE_API + '/resource/sse');
  void useNoticeStore().hydrateFromInbox();
});

const handleClickOutside = () => {
  if (portalNav.value) {
    portalStore.closeSecondary();
    return;
  }
  appStore.closeSideBar({ withoutAnimation: false });
};

const setLayout = () => {
  settingRef.value?.openSetting();
};

const openAppCenter = () => {
  // 打开二级侧栏；移动端侧栏顶部含一级业务域列表（桌面一级轨在手机上被隐藏）
  portalStore.openSecondary();
};
</script>

<style lang="scss" scoped>
@use '@/assets/styles/mixin.scss';
@use '@/assets/styles/variables.module.scss' as *;

.app-wrapper {
  @include mixin.clearfix;
  position: relative;
  height: 100%;
  width: 100%;

  &.mobile.openSidebar {
    position: fixed;
    top: 0;
  }
}

.drawer-bg {
  background: #000;
  opacity: 0.35;
  width: 100%;
  top: 0;
  height: 100%;
  position: fixed;
  z-index: 1000;
}

.fixed-header {
  position: fixed;
  top: 0;
  right: 0;
  z-index: 9;
  width: calc(100% - #{$base-sidebar-width});
  transition: width 0.28s;
  background: $fixed-header-bg;
}

.hideSidebar .fixed-header {
  width: calc(100% - 54px);
}

.sidebarHide .fixed-header {
  width: 100%;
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
</style>
