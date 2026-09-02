import { getTenantList } from '@/api/login';
import { dynamicClear, dynamicTenant } from '@/api/system/tenant';
import { TenantVO } from '@/api/types';
import { useUserStore } from '@/store/modules/user';
import { useDictStore } from '@/store/modules/dict';
import router from '@/router';
import tab from '@/plugins/tab';

/**
 * 顶栏租户切换逻辑（从 Navbar.vue 抽离）
 * 动态切换租户后需要回到首页并重建全部页签，保证数据上下文一致
 */
export function useTenant() {
  const userStore = useUserStore();

  const currentTenantId = ref<string>('');
  const tenantList = ref<TenantVO[]>([]);
  /** 是否切换了租户 */
  const dynamic = ref(false);
  /** 租户功能开关（后端配置） */
  const tenantEnabled = ref(true);

  const rebuildAfterTenantChange = async () => {
    // 清空字典缓存，杜绝上一租户字典数据闪现（字典按租户隔离）
    useDictStore().cleanDict();
    await router.push('/');
    await tab.closeAllPage();
    await tab.refreshPage();
  };

  /** 动态切换租户 */
  const dynamicTenantEvent = async (tenantId: string) => {
    if (tenantId == null || tenantId === '') return;
    await dynamicTenant(tenantId);
    dynamic.value = true;
    currentTenantId.value = tenantId;
    await rebuildAfterTenantChange();
  };

  /** 清除动态租户，回到登录租户上下文 */
  const dynamicClearEvent = async () => {
    await dynamicClear();
    dynamic.value = false;
    currentTenantId.value = userStore.tenantId;
    await rebuildAfterTenantChange();
  };

  /** 初始化租户列表并对齐当前租户 */
  const initTenantList = async () => {
    const { data } = await getTenantList(true);
    tenantEnabled.value = data.tenantEnabled === undefined ? true : data.tenantEnabled;
    if (tenantEnabled.value) {
      tenantList.value = data.voList;
      const hasCurrent = tenantList.value.some((t) => t.tenantId === userStore.tenantId);
      if (hasCurrent) {
        currentTenantId.value = userStore.tenantId;
      } else if (tenantList.value.length > 0) {
        currentTenantId.value = tenantList.value[0].tenantId;
      }
    }
  };

  return {
    currentTenantId,
    tenantList,
    dynamic,
    tenantEnabled,
    dynamicTenantEvent,
    dynamicClearEvent,
    initTenantList
  };
}
