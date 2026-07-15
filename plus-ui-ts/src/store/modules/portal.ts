import { defineStore } from 'pinia';
import { RouteRecordRaw } from 'vue-router';
import { constantRoutes } from '@/router';
import { useAppStore } from '@/store/modules/app';
import { usePermissionStore } from '@/store/modules/permission';
import { useSettingsStore } from '@/store/modules/settings';
import {
  buildMegaSections,
  findPortalRoot,
  listPortalRoots,
  matchPortalRootPath,
  PortalMegaSection,
  resolvePortalSidebarRoutes
} from '@/utils/portalNav';

export const usePortalStore = defineStore('portal', () => {
  const activeRootPath = ref('');
  /** 二级侧栏是否展开（默认关闭，点击轨后再开） */
  const secondaryOpen = ref(false);
  /** 应用中心网格（可选覆盖层，不占常驻宽度） */
  const megaMenuVisible = ref(false);

  const roots = computed(() => listPortalRoots(usePermissionStore().getTopbarRoutes()));

  const activeRoot = computed(() => findPortalRoot(roots.value, activeRootPath.value));

  const megaSections = computed<PortalMegaSection[]>(() => buildMegaSections(activeRoot.value));

  const applySidebarRoutes = (rootPath: string) => {
    const permissionStore = usePermissionStore();
    const root = findPortalRoot(listPortalRoots(permissionStore.getTopbarRoutes()), rootPath);
    const children = resolvePortalSidebarRoutes(root);
    permissionStore.setSidebarRouters(children);
    return children.length > 0;
  };

  const setSecondaryOpen = (open: boolean) => {
    secondaryOpen.value = open;
    // 门户模式不走 classic 的 sidebar.hide，避免卸载导致无法做宽度动画
    if (!useSettingsStore().portalNav) {
      useAppStore().toggleSideBarHide(!open);
    }
  };

  const restoreClassicSidebar = () => {
    const permissionStore = usePermissionStore();
    const appStore = useAppStore();
    const defaults = permissionStore.getDefaultRoutes();
    permissionStore.setSidebarRouters(constantRoutes.concat(defaults));
    secondaryOpen.value = false;
    megaMenuVisible.value = false;
    appStore.toggleSideBarHide(false);
  };

  /** 点击一级轨：切换域；同域再点则收起二级 */
  const setActiveRoot = (rootPath: string, options?: { toggleSecondary?: boolean; forceOpen?: boolean }) => {
    const same = activeRootPath.value === rootPath;
    activeRootPath.value = rootPath;
    const hasChildren = applySidebarRoutes(rootPath);

    if (!hasChildren) {
      setSecondaryOpen(false);
      megaMenuVisible.value = false;
      return;
    }

    if (options?.forceOpen) {
      setSecondaryOpen(true);
      return;
    }

    if (options?.toggleSecondary && same) {
      setSecondaryOpen(!secondaryOpen.value);
      return;
    }

    setSecondaryOpen(true);
  };

  const openSecondary = (rootPath?: string) => {
    if (rootPath) {
      setActiveRoot(rootPath, { forceOpen: true });
      return;
    }
    if (!activeRootPath.value && roots.value.length) {
      activeRootPath.value = roots.value[0].path;
      applySidebarRoutes(activeRootPath.value);
    }
    setSecondaryOpen(true);
  };

  const closeSecondary = () => {
    setSecondaryOpen(false);
  };

  const toggleSecondary = () => {
    if (!activeRootPath.value && roots.value.length) {
      openSecondary(roots.value[0].path);
      return;
    }
    setSecondaryOpen(!secondaryOpen.value);
  };

  const openMegaMenu = (rootPath?: string) => {
    if (rootPath) {
      activeRootPath.value = rootPath;
      applySidebarRoutes(rootPath);
    } else if (!activeRootPath.value && roots.value.length) {
      activeRootPath.value = roots.value[0].path;
      applySidebarRoutes(activeRootPath.value);
    }
    megaMenuVisible.value = true;
  };

  const closeMegaMenu = () => {
    megaMenuVisible.value = false;
  };

  /** 路由变化只同步当前域与菜单数据，不自动展开二级（避免常驻挤压） */
  const syncFromRoute = (path: string) => {
    if (!useSettingsStore().portalNav) return;
    const next = matchPortalRootPath(path, roots.value);
    if (!next) return;
    if (next !== activeRootPath.value || !activeRootPath.value) {
      activeRootPath.value = next;
      applySidebarRoutes(next);
    }
  };

  const onPortalNavChange = (enabled: boolean) => {
    megaMenuVisible.value = false;
    if (enabled) {
      secondaryOpen.value = false;
      useAppStore().toggleSideBarHide(false);
      if (!activeRootPath.value && roots.value.length) {
        activeRootPath.value = roots.value[0].path;
        applySidebarRoutes(activeRootPath.value);
      }
    } else {
      restoreClassicSidebar();
    }
  };

  return {
    activeRootPath,
    secondaryOpen,
    megaMenuVisible,
    roots,
    activeRoot,
    megaSections,
    setActiveRoot,
    openSecondary,
    closeSecondary,
    toggleSecondary,
    openMegaMenu,
    closeMegaMenu,
    syncFromRoute,
    onPortalNavChange,
    restoreClassicSidebar,
    applySidebarRoutes
  };
});
