<template>
  <div class="navbar">
    <hamburger id="hamburger-container" :is-active="sidebarActive" class="hamburger-container" @toggle-click="toggleSideBar" />
    <breadcrumb v-if="!settingsStore.topNav || settingsStore.portalNav" id="breadcrumb-container" class="breadcrumb-container" />
    <top-nav v-if="settingsStore.topNav && !settingsStore.portalNav" id="topmenu-container" class="topmenu-container" />

    <div class="navbar-search">
      <search-menu ref="searchMenuRef" />
    </div>

    <div class="right-menu flex align-center">
      <template v-if="appStore.device !== 'mobile'">
        <el-select
          v-if="tenantEnabled && tenantList.length > 0"
          v-model="currentTenantId"
          class="min-w-244px"
          filterable
          :disabled="tenantList.length <= 1 && !dynamic"
          :placeholder="proxy.$t('navbar.selectTenant')"
          @change="dynamicTenantEvent"
        >
          <el-option v-for="item in tenantList" :key="item.tenantId" :label="item.companyName" :value="item.tenantId"> </el-option>
          <template #prefix><svg-icon icon-class="company" class="el-input__icon input-icon" /></template>
        </el-select>
        <el-tooltip v-if="dynamic" :content="proxy.$t('navbar.clearDynamicTenant')" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect" @click="dynamicClearEvent">
            <svg-icon icon-class="exit-fullscreen" />
          </div>
        </el-tooltip>

        <el-tooltip v-if="settingsStore.portalNav" :content="proxy.$t('navbar.appCenter')" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect" @click="openAppCenter">
            <svg-icon icon-class="component" />
          </div>
        </el-tooltip>
        <!-- 消息 -->
        <el-tooltip :content="proxy.$t('navbar.message')" effect="dark" placement="bottom">
          <div>
            <el-popover placement="bottom" trigger="click" transition="el-zoom-in-top" :width="300" :persistent="false">
              <template #reference>
                <el-badge :value="newNotice > 0 ? newNotice : ''" :max="99">
                  <div class="right-menu-item hover-effect" style="display: block"><svg-icon icon-class="message" /></div>
                </el-badge>
              </template>
              <template #default>
                <notice></notice>
              </template>
            </el-popover>
          </div>
        </el-tooltip>
        <el-tooltip :content="proxy.$t('navbar.full')" effect="dark" placement="bottom">
          <screenfull id="screenfull" class="right-menu-item hover-effect" />
        </el-tooltip>

        <el-tooltip :content="proxy.$t('navbar.language')" effect="dark" placement="bottom">
          <lang-select id="lang-select" class="right-menu-item hover-effect" />
        </el-tooltip>

        <el-tooltip :content="proxy.$t('navbar.layoutSize')" effect="dark" placement="bottom">
          <size-select id="size-select" class="right-menu-item hover-effect" />
        </el-tooltip>
      </template>
      <template v-else>
        <el-tooltip :content="proxy.$t('navbar.search')" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect" @click="openSearchMenu">
            <svg-icon class-name="search-icon" icon-class="search" />
          </div>
        </el-tooltip>
        <el-tooltip :content="proxy.$t('navbar.language')" effect="dark" placement="bottom">
          <lang-select id="lang-select-mobile" class="right-menu-item hover-effect" />
        </el-tooltip>
      </template>
      <el-tooltip v-if="settingsStore.portalNav && appStore.device === 'mobile'" :content="proxy.$t('navbar.appCenter')" effect="dark" placement="bottom">
        <div class="right-menu-item hover-effect" @click="openAppCenter">
          <svg-icon icon-class="component" />
        </div>
      </el-tooltip>
      <div class="avatar-container">
        <el-dropdown class="right-menu-item hover-effect" trigger="click" @command="handleCommand">
          <div class="avatar-wrapper">
            <img :src="userStore.avatar" class="user-avatar" @error="handleAvatarLoadError" />
            <el-icon><caret-bottom /></el-icon>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <router-link v-if="!dynamic" to="/user/profile">
                <el-dropdown-item>{{ proxy.$t('navbar.personalCenter') }}</el-dropdown-item>
              </router-link>
              <el-dropdown-item v-if="settingsStore.showSettings" command="setLayout">
                <span>{{ proxy.$t('navbar.layoutSetting') }}</span>
              </el-dropdown-item>
              <el-dropdown-item divided command="logout">
                <span>{{ proxy.$t('navbar.logout') }}</span>
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import SearchMenu from './TopBar/search.vue';
import { useAppStore } from '@/store/modules/app';
import { useUserStore } from '@/store/modules/user';
import { useSettingsStore } from '@/store/modules/settings';
import { usePortalStore } from '@/store/modules/portal';
import { useNoticeStore } from '@/store/modules/notice';
import { getTenantList } from '@/api/login';
import { dynamicClear, dynamicTenant } from '@/api/system/tenant';
import { TenantVO } from '@/api/types';
import notice from './notice/index.vue';
import router from '@/router';
import { ElMessageBoxOptions } from 'element-plus/es/components/message-box/src/message-box.type';

const appStore = useAppStore();
const userStore = useUserStore();
const settingsStore = useSettingsStore();
const portalStore = usePortalStore();
const noticeStore = storeToRefs(useNoticeStore());
const newNotice = ref(<number>0);
const sidebarActive = computed(() => (settingsStore.portalNav ? portalStore.secondaryOpen : appStore.sidebar.opened));

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const currentTenantId = ref<string>('');
const tenantList = ref<TenantVO[]>([]);
// 是否切换了租户
const dynamic = ref(false);
// 租户开关
const tenantEnabled = ref(true);
// 搜索菜单
const searchMenuRef = ref<InstanceType<typeof SearchMenu>>();
const avatarUrlRetried = ref(false);

/** 头像预签名过期时重新 getInfo；仍失败则回退默认图（常见于手机访问本机 MinIO） */
const handleAvatarLoadError = async () => {
  if (avatarUrlRetried.value) {
    userStore.useDefaultAvatar();
    return;
  }
  avatarUrlRetried.value = true;
  try {
    await userStore.refreshAvatar();
  } catch {
    userStore.useDefaultAvatar();
  }
};

const openSearchMenu = () => {
  searchMenuRef.value?.openSearch();
};

// 动态切换
const dynamicTenantEvent = async (tenantId: string) => {
  if (currentTenantId.value != null && currentTenantId.value !== '') {
    await dynamicTenant(tenantId);
    dynamic.value = true;
    currentTenantId.value = tenantId;
    await proxy?.$router.push('/');
    await proxy?.$tab.closeAllPage();
    await proxy?.$tab.refreshPage();
  }
};

/** 清除动态租户，回到登录租户上下文 */
const dynamicClearEvent = async () => {
  await dynamicClear();
  dynamic.value = false;
  currentTenantId.value = userStore.tenantId;
  await proxy?.$router.push('/');
  await proxy?.$tab.closeAllPage();
  await proxy?.$tab.refreshPage();
};

/** 租户列表 */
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

defineExpose({
  initTenantList
});

const toggleSideBar = () => {
  if (settingsStore.portalNav) {
    portalStore.toggleSecondary();
    return;
  }
  appStore.toggleSideBar(false);
};

const logout = async () => {
  await ElMessageBox.confirm(proxy?.$t('navbar.logoutConfirm') as string, proxy?.$t('common.tip') as string, {
    confirmButtonText: proxy?.$t('common.confirm') as string,
    cancelButtonText: proxy?.$t('common.cancel') as string,
    type: 'warning'
  } as ElMessageBoxOptions);
  userStore.logout().then(() => {
    router.replace({
      path: '/login',
      query: {
        redirect: encodeURIComponent(router.currentRoute.value.fullPath || '/')
      }
    });
    proxy?.$tab.closeAllPage();
  });
};

const emits = defineEmits(['setLayout', 'openAppCenter']);
const setLayout = () => {
  emits('setLayout');
};
const openAppCenter = () => {
  emits('openAppCenter');
};
// 定义Command方法对象 通过key直接调用方法
const commandMap: { [key: string]: any } = {
  setLayout,
  logout
};
const handleCommand = (command: string) => {
  // 判断是否存在该方法
  if (commandMap[command]) {
    commandMap[command]();
  }
};
//用深度监听 消息
watch(
  () => noticeStore.state.value.notices,
  (newVal) => {
    newNotice.value = newVal.filter((item: any) => !item.read).length;
  },
  { deep: true }
);
</script>

<style lang="scss" scoped>
:deep(.el-select .el-input__wrapper) {
  height: 30px;
}

:deep(.el-badge__content.is-fixed) {
  top: 12px;
}

.flex {
  display: flex;
}

.align-center {
  align-items: center;
}

.navbar {
  height: var(--navbar-height, 56px);
  overflow: visible;
  position: relative;
  background: var(--fixedHeaderBg, #ffffff);
  box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  display: flex;
  align-items: center;

  .hamburger-container {
    line-height: 46px;
    height: 100%;
    float: none;
    cursor: pointer;
    transition: background 0.3s;
    -webkit-tap-highlight-color: transparent;
    flex-shrink: 0;

    &:hover {
      background: rgba(0, 0, 0, 0.025);
    }
  }

  .breadcrumb-container {
    float: none;
    flex-shrink: 0;
    max-width: 28%;
    overflow: hidden;
  }

  .topmenu-container {
    position: static;
    left: auto;
    flex-shrink: 1;
    min-width: 0;
  }

  .navbar-search {
    flex: 1;
    display: flex;
    justify-content: center;
    align-items: center;
    min-width: 0;
    padding: 0 16px;
  }

  .errLog-container {
    display: inline-block;
    vertical-align: top;
  }

  .right-menu {
    float: none;
    height: 100%;
    line-height: var(--navbar-height, 56px);
    display: flex;
    margin-left: auto;
    flex-shrink: 0;

    &:focus {
      outline: none;
    }

    .right-menu-item {
      min-width: 40px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      padding: 0 8px;
      height: 100%;
      font-size: 18px;
      color: #5a5e66;
      vertical-align: text-bottom;

      &.hover-effect {
        cursor: pointer;
        transition: background 0.3s;

        &:hover {
          background: rgba(0, 0, 0, 0.025);
        }
      }
    }

    .avatar-container {
      margin-right: 40px;

      .avatar-wrapper {
        margin-top: 5px;
        position: relative;

        .user-avatar {
          cursor: pointer;
          width: 40px;
          height: 40px;
          border-radius: 10px;
          margin-top: 10px;
        }

        i {
          cursor: pointer;
          position: absolute;
          right: -20px;
          top: 25px;
          font-size: 12px;
        }
      }
    }
  }
}

@media (max-width: 991px) {
  .navbar {
    .navbar-search {
      position: static;
      flex: 0;
      width: 0;
      min-width: 0;
      padding: 0;
      overflow: visible;
    }

    .right-menu {
      .avatar-container {
        margin-right: 12px;
      }
    }

    .breadcrumb-container {
      display: none;
    }
  }
}
</style>
