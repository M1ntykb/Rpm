import { defineStore } from 'pinia';
import defaultSettings from '@/settings';
import { useDynamicTitle } from '@/utils/dynamicTitle';
import { useStorage } from '@vueuse/core';
import { ref } from 'vue';
import { SideThemeEnum } from '@/enums/SideThemeEnum';

/** 一次性将历史「暗侧栏 + 亮主区」迁移为亮色侧栏 */
const SIDE_THEME_LIGHT_MIGRATION = 'layout-side-theme-pure-light-v1';
/** 一次性将存量布局的 fixedHeader 迁移为默认开启（方案 B 落地） */
const FIXED_HEADER_ON_MIGRATION = 'layout-fixed-header-on-v1';

export const useSettingsStore = defineStore('setting', () => {
  const storageSetting = useStorage<LayoutSetting>('layout-setting', {
    topNav: defaultSettings.topNav,
    portalNav: defaultSettings.portalNav,
    tagsView: defaultSettings.tagsView,
    tagsIcon: defaultSettings.tagsIcon,
    fixedHeader: defaultSettings.fixedHeader,
    sidebarLogo: defaultSettings.sidebarLogo,
    dynamicTitle: defaultSettings.dynamicTitle,
    sideTheme: defaultSettings.sideTheme,
    theme: defaultSettings.theme
  });

  // 存量 layout-setting 无 portalNav 时默认开启
  if (storageSetting.value.portalNav === undefined || storageSetting.value.portalNav === null) {
    storageSetting.value.portalNav = defaultSettings.portalNav;
  }

  // 与 Pure Admin light 对齐：默认/存量用户侧栏改为浅色（深色模式仍由 Settings 联动覆盖）
  if (typeof localStorage !== 'undefined' && !localStorage.getItem(SIDE_THEME_LIGHT_MIGRATION)) {
    storageSetting.value.sideTheme = SideThemeEnum.LIGHT;
    localStorage.setItem(SIDE_THEME_LIGHT_MIGRATION, '1');
  }

  // 方案 B：固定顶栏默认开启，存量用户一次性迁移（设置抽屉仍可手动关闭）
  if (typeof localStorage !== 'undefined' && !localStorage.getItem(FIXED_HEADER_ON_MIGRATION)) {
    storageSetting.value.fixedHeader = true;
    localStorage.setItem(FIXED_HEADER_ON_MIGRATION, '1');
  }

  const title = ref<string>(defaultSettings.title);
  const theme = ref<string>(storageSetting.value.theme);
  const sideTheme = ref<string>(storageSetting.value.sideTheme);
  const showSettings = ref<boolean>(defaultSettings.showSettings);
  const topNav = ref<boolean>(storageSetting.value.topNav);
  const portalNav = ref<boolean>(!!storageSetting.value.portalNav);
  const tagsView = ref<boolean>(storageSetting.value.tagsView);
  const tagsIcon = ref<boolean>(storageSetting.value.tagsIcon);
  const fixedHeader = ref<boolean>(storageSetting.value.fixedHeader);
  const sidebarLogo = ref<boolean>(storageSetting.value.sidebarLogo);
  const dynamicTitle = ref<boolean>(storageSetting.value.dynamicTitle);
  const animationEnable = ref<boolean>(defaultSettings.animationEnable);
  const dark = ref<boolean>(defaultSettings.dark);
  const radiusLevel = ref<'square' | 'default' | 'round'>(storageSetting.value.radiusLevel ?? defaultSettings.radiusLevel);
  const compactMode = ref<boolean>(storageSetting.value.compactMode ?? defaultSettings.compactMode);
  const gradientButton = ref<boolean>(storageSetting.value.gradientButton ?? defaultSettings.gradientButton);

  const setTitle = (value: string) => {
    title.value = value;
    useDynamicTitle();
  };
  return {
    title,
    theme,
    sideTheme,
    showSettings,
    topNav,
    portalNav,
    tagsView,
    tagsIcon,
    fixedHeader,
    sidebarLogo,
    dynamicTitle,
    animationEnable,
    dark,
    radiusLevel,
    compactMode,
    gradientButton,
    setTitle
  };
});
