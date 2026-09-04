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
        <!-- 超管跨租户操作标识：动态租户生效期间常驻显示当前操作租户，防误写错租户（5.8） -->
        <el-tag v-if="dynamic && currentTenantName" type="warning" effect="dark" size="small" class="ml-1 dynamic-tenant-tag">
          {{ proxy.$t('navbar.dynamicTenantTag') }}{{ currentTenantName }}
        </el-tag>

        <el-tooltip v-if="settingsStore.portalNav" :content="proxy.$t('navbar.appCenter')" effect="dark" placement="bottom">
          <div class="right-menu-item hover-effect" @click="openAppCenter">
            <svg-icon icon-class="component" />
          </div>
        </el-tooltip>
        <el-tooltip :content="proxy.$t('navbar.full')" effect="dark" placement="bottom">
          <screenfull id="screenfull" class="right-menu-item hover-effect" />
        </el-tooltip>

        <theme-switch class="navbar-theme-switch" />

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
        <theme-switch class="navbar-theme-switch" />
        <el-tooltip :content="proxy.$t('navbar.language')" effect="dark" placement="bottom">
          <lang-select id="lang-select-mobile" class="right-menu-item hover-effect" />
        </el-tooltip>
      </template>
      <el-tooltip :content="proxy.$t('navbar.message')" effect="dark" placement="bottom">
        <div>
          <el-popover placement="bottom-end" trigger="click" transition="el-zoom-in-top" :width="noticePopoverWidth" :persistent="false">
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
      <el-tooltip
        v-if="settingsStore.portalNav && appStore.device === 'mobile'"
        :content="proxy.$t('navbar.appCenter')"
        effect="dark"
        placement="bottom"
      >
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
import ThemeSwitch from '@/components/ThemeSwitch/index.vue';
import { useAppStore } from '@/store/modules/app';
import { useUserStore } from '@/store/modules/user';
import { useSettingsStore } from '@/store/modules/settings';
import { usePortalStore } from '@/store/modules/portal';
import { useNoticeStore } from '@/store/modules/notice';
import { useTenant } from '@/composables/useTenant';
import notice from './notice/index.vue';
import router from '@/router';
import { ElMessageBoxOptions } from 'element-plus/es/components/message-box/src/message-box.type';

const appStore = useAppStore();
const userStore = useUserStore();
const settingsStore = useSettingsStore();
const portalStore = usePortalStore();
const noticeStore = storeToRefs(useNoticeStore());
const newNotice = computed(() => Number(noticeStore.unreadCount.value || 0));
const noticePopoverWidth = computed(() => (appStore.device === 'mobile' ? '90vw' : 300));
const sidebarActive = computed(() => (settingsStore.portalNav ? portalStore.secondaryOpen : appStore.sidebar.opened));

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

// 租户切换逻辑已抽离至 useTenant composable
const { currentTenantId, tenantList, dynamic, tenantEnabled, dynamicTenantEvent, dynamicClearEvent, initTenantList } = useTenant();

/** 当前操作租户名称（动态租户标识展示用） */
const currentTenantName = computed(() => tenantList.value.find((t) => t.tenantId === currentTenantId.value)?.companyName || '');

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
  await ElMessageBox.confirm(
    proxy?.$t('navbar.logoutConfirm') as string,
    proxy?.$t('common.tip') as string,
    {
      confirmButtonText: proxy?.$t('common.confirm') as string,
      cancelButtonText: proxy?.$t('common.cancel') as string,
      type: 'warning'
    } as ElMessageBoxOptions
  );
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
  // 玻璃拟态顶栏：半透明 + 背景模糊，内容滚动穿透时呈现层次
  background: var(--glass-bg, var(--fixedHeaderBg, #ffffff));
  backdrop-filter: blur(var(--glass-blur, 12px)) saturate(1.4);
  -webkit-backdrop-filter: blur(var(--glass-blur, 12px)) saturate(1.4);
  border-bottom: 1px solid var(--border-light, rgba(0, 21, 41, 0.06));
  display: flex;
  align-items: center;

  // 不支持 backdrop-filter 时降级为实色 + 轻阴影
  @supports not ((backdrop-filter: blur(1px)) or (-webkit-backdrop-filter: blur(1px))) {
    background: var(--fixedHeaderBg, #ffffff);
    box-shadow: 0 1px 4px rgba(0, 21, 41, 0.08);
  }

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

    .navbar-theme-switch {
      display: inline-flex;
      align-items: center;
      margin: 0 10px;
      flex-shrink: 0;
    }

    .right-menu-item {
      min-width: 40px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      padding: 0 8px;
      height: 100%;
      font-size: 18px;
      color: var(--el-text-color-regular, #5a5e66);
      vertical-align: text-bottom;

      &.hover-effect {
        cursor: pointer;
        transition: background 0.3s;

        &:hover {
          background: var(--el-fill-color-light, rgba(0, 0, 0, 0.025));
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
      .right-menu-item {
        min-width: 36px;
        padding: 0 4px;
      }

      .avatar-container {
        margin-right: 8px;
      }
    }

    .breadcrumb-container {
      display: none;
    }
  }
}
</style>
