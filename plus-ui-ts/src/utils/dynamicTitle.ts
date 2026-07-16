import defaultSettings from '@/settings';
import { useSettingsStore } from '@/store/modules/settings';
import { translateRouteTitle } from '@/utils/i18n';

/**
 * 动态修改标题
 */
export const useDynamicTitle = () => {
  const settingsStore = useSettingsStore();
  if (settingsStore.dynamicTitle) {
    const pageTitle = translateRouteTitle(settingsStore.title);
    document.title = pageTitle + ' - ' + import.meta.env.VITE_APP_TITLE;
  } else {
    document.title = defaultSettings.title as string;
  }
};
