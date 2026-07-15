import { computed, ref, watch } from 'vue';
import { useAppStore } from '@/store/modules/app';

/**
 * 移动列表视图辅助：断点与筛选默认折叠。
 * showSearch 初始值在移动端为 false，切到桌面时若需展开可自行 true。
 */
export function useMobileListView(options?: { collapseSearchOnMobile?: boolean }) {
  const appStore = useAppStore();
  const isMobile = computed(() => appStore.device === 'mobile');
  const collapseSearchOnMobile = options?.collapseSearchOnMobile !== false;

  const showSearch = ref(!(collapseSearchOnMobile && appStore.device === 'mobile'));

  watch(
    () => appStore.device,
    (device) => {
      if (!collapseSearchOnMobile) return;
      if (device === 'mobile') {
        showSearch.value = false;
      }
    }
  );

  return { isMobile, showSearch };
}
