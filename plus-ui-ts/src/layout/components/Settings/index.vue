<template>
  <el-drawer v-model="showSettings" :with-header="false" direction="rtl" size="300px" close-on-click-modal>
    <h3 class="drawer-title">{{ t('settings.themeTitle') }}</h3>

    <div class="setting-drawer-block-checbox">
      <div class="setting-drawer-block-checbox-item" @click="handleTheme(SideThemeEnum.DARK)">
        <img src="@/assets/images/dark.svg" alt="dark" />
        <div v-if="sideTheme === 'theme-dark'" class="setting-drawer-block-checbox-selectIcon" style="display: block">
          <i aria-label="icon: check" class="anticon anticon-check">
            <svg viewBox="64 64 896 896" data-icon="check" width="1em" height="1em" :fill="theme" aria-hidden="true" focusable="false" class>
              <path
                d="M912 190h-69.9c-9.8 0-19.1 4.5-25.1 12.2L404.7 724.5 207 474a32 32 0 0 0-25.1-12.2H112c-6.7 0-10.4 7.7-6.3 12.9l273.9 347c12.8 16.2 37.4 16.2 50.3 0l488.4-618.9c4.1-5.1.4-12.8-6.3-12.8z"
              />
            </svg>
          </i>
        </div>
      </div>
      <div class="setting-drawer-block-checbox-item" @click="handleTheme(SideThemeEnum.LIGHT)">
        <img src="@/assets/images/light.svg" alt="light" />
        <div v-if="sideTheme === 'theme-light'" class="setting-drawer-block-checbox-selectIcon" style="display: block">
          <i aria-label="icon: check" class="anticon anticon-check">
            <svg viewBox="64 64 896 896" data-icon="check" width="1em" height="1em" :fill="theme" aria-hidden="true" focusable="false" class>
              <path
                d="M912 190h-69.9c-9.8 0-19.1 4.5-25.1 12.2L404.7 724.5 207 474a32 32 0 0 0-25.1-12.2H112c-6.7 0-10.4 7.7-6.3 12.9l273.9 347c12.8 16.2 37.4 16.2 50.3 0l488.4-618.9c4.1-5.1.4-12.8-6.3-12.8z"
              />
            </svg>
          </i>
        </div>
      </div>
    </div>
    <div class="drawer-item">
      <span>{{ t('settings.themeColor') }}</span>
      <span class="comp-style">
        <el-color-picker v-model="theme" :predefine="predefineColors" @change="themeChange" />
      </span>
    </div>
    <div class="drawer-item">
      <span>{{ t('settings.darkMode') }}</span>
      <span class="comp-style">
        <el-switch v-model="isDark" class="drawer-switch" @change="toggleDark" />
      </span>
    </div>

    <div class="drawer-item">
      <span>{{ t('settings.radiusLevel') }}</span>
      <span class="comp-style">
        <el-radio-group v-model="radiusLevel" size="small" @change="radiusChange">
          <el-radio-button value="square">{{ t('settings.radiusSquare') }}</el-radio-button>
          <el-radio-button value="default">{{ t('settings.radiusDefault') }}</el-radio-button>
          <el-radio-button value="round">{{ t('settings.radiusRound') }}</el-radio-button>
        </el-radio-group>
      </span>
    </div>

    <div class="drawer-item">
      <span>{{ t('settings.compactMode') }}</span>
      <span class="comp-style">
        <el-switch v-model="compactMode" class="drawer-switch" @change="compactChange" />
      </span>
    </div>

    <div class="drawer-item">
      <span>{{ t('settings.gradientButton') }}</span>
      <span class="comp-style">
        <el-switch v-model="gradientButton" class="drawer-switch" @change="gradientButtonChange" />
      </span>
    </div>

    <el-divider />

    <h3 class="drawer-title">{{ t('settings.layoutTitle') }}</h3>

    <div class="drawer-item">
      <span>{{ t('settings.topNav') }}</span>
      <span class="comp-style">
        <el-switch
          v-model="settingsStore.topNav"
          class="drawer-switch"
          :disabled="settingsStore.portalNav"
          @change="topNavChange"
        />
      </span>
    </div>

    <div class="drawer-item">
      <span>{{ t('settings.portalNav') }}</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.portalNav" class="drawer-switch" @change="portalNavChange" />
      </span>
    </div>

    <div class="drawer-item">
      <span>{{ t('settings.tagsView') }}</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.tagsView" class="drawer-switch" />
      </span>
    </div>

    <div class="drawer-item">
      <span>{{ t('settings.tagsIcon') }}</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.tagsIcon" :disabled="!settingsStore.tagsView" class="drawer-switch" />
      </span>
    </div>

    <div class="drawer-item">
      <span>{{ t('settings.fixedHeader') }}</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.fixedHeader" class="drawer-switch" />
      </span>
    </div>

    <div class="drawer-item">
      <span>{{ t('settings.sidebarLogo') }}</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.sidebarLogo" class="drawer-switch" />
      </span>
    </div>

    <div class="drawer-item">
      <span>{{ t('settings.dynamicTitle') }}</span>
      <span class="comp-style">
        <el-switch v-model="settingsStore.dynamicTitle" class="drawer-switch" @change="dynamicTitleChange" />
      </span>
    </div>

    <el-divider />

    <el-button type="primary" plain icon="DocumentAdd" @click="saveSetting">{{ t('settings.save') }}</el-button>
    <el-button plain icon="Refresh" @click="resetSetting">{{ t('settings.reset') }}</el-button>
  </el-drawer>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { useDynamicTitle } from '@/utils/dynamicTitle';
import { useAppStore } from '@/store/modules/app';
import { useSettingsStore } from '@/store/modules/settings';
import { usePermissionStore } from '@/store/modules/permission';
import { usePortalStore } from '@/store/modules/portal';
import { applyAppearance, applyGradientButton, handleThemeStyle, RadiusLevel } from '@/utils/theme';
import { SideThemeEnum } from '@/enums/SideThemeEnum';
import defaultSettings from '@/settings';
import { constantRoutes } from '@/router';

const { t } = useI18n();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const appStore = useAppStore();
const settingsStore = useSettingsStore();
const permissionStore = usePermissionStore();

const showSettings = ref(false);
const theme = ref(settingsStore.theme);
const sideTheme = ref(settingsStore.sideTheme);
const storeSettings = computed(() => settingsStore);
const predefineColors = ref(['#4361ee', '#409EFF', '#7c3aed', '#0ea5e9', '#10b981', '#f59e0b', '#ef4444', '#c71585']);

const isDark = useDark({
  storageKey: 'useDarkKey',
  valueDark: 'dark',
  valueLight: 'light'
});
watch(
  isDark,
  () => {
    if (isDark.value) {
      settingsStore.sideTheme = SideThemeEnum.DARK;
    } else {
      sideTheme.value = SideThemeEnum.LIGHT;
      settingsStore.sideTheme = SideThemeEnum.LIGHT;
    }
  },
  { immediate: true }
);
const toggleDark = () => useToggle(isDark);

const portalStore = usePortalStore();
const route = useRoute();

const topNavChange = (val: any) => {
  if (!val && !settingsStore.portalNav) {
    appStore.toggleSideBarHide(false);
    permissionStore.setSidebarRouters(constantRoutes.concat(permissionStore.defaultRoutes as any));
  }
};

const portalNavChange = (val: any) => {
  if (val) {
    settingsStore.topNav = false;
  }
  portalStore.onPortalNavChange(!!val);
  if (val) {
    portalStore.syncFromRoute(route.path);
  }
};

const dynamicTitleChange = () => {
  useDynamicTitle();
};

const themeChange = (val: string) => {
  settingsStore.theme = val;
  handleThemeStyle(val);
};

const radiusLevel = ref<RadiusLevel>(settingsStore.radiusLevel);
const compactMode = ref<boolean>(settingsStore.compactMode);

const radiusChange = (val: string | number | boolean | undefined) => {
  const level = (val as RadiusLevel) || 'default';
  settingsStore.radiusLevel = level;
  applyAppearance(level, compactMode.value);
};
const compactChange = (val: string | number | boolean) => {
  const compact = !!val;
  settingsStore.compactMode = compact;
  applyAppearance(radiusLevel.value, compact);
};

const gradientButton = ref<boolean>(settingsStore.gradientButton);
const gradientButtonChange = (val: string | number | boolean) => {
  const enabled = !!val;
  settingsStore.gradientButton = enabled;
  applyGradientButton(enabled);
};
const handleTheme = (val: string) => {
  sideTheme.value = val;
  if (isDark.value && val === SideThemeEnum.LIGHT) {
    settingsStore.sideTheme = SideThemeEnum.DARK;
    return;
  }
  settingsStore.sideTheme = val;
};
const saveSetting = () => {
  proxy?.$modal.loading(t('settings.saving'));
  const settings = useStorage<LayoutSetting>('layout-setting', defaultSettings);
  settings.value.topNav = storeSettings.value.topNav;
  settings.value.portalNav = storeSettings.value.portalNav;
  settings.value.tagsView = storeSettings.value.tagsView;
  settings.value.tagsIcon = storeSettings.value.tagsIcon;
  settings.value.fixedHeader = storeSettings.value.fixedHeader;
  settings.value.sidebarLogo = storeSettings.value.sidebarLogo;
  settings.value.dynamicTitle = storeSettings.value.dynamicTitle;
  settings.value.sideTheme = storeSettings.value.sideTheme;
  settings.value.theme = storeSettings.value.theme;
  settings.value.radiusLevel = storeSettings.value.radiusLevel;
  settings.value.compactMode = storeSettings.value.compactMode;
  settings.value.gradientButton = storeSettings.value.gradientButton;
  setTimeout(() => {
    proxy?.$modal.closeLoading();
  }, 1000);
};
const resetSetting = () => {
  proxy?.$modal.loading(t('settings.resetting'));
  useStorage<any>('layout-setting', null).value = null;
  setTimeout(() => window.location.reload(), 1000);
};
const openSetting = () => {
  showSettings.value = true;
};

defineExpose({
  openSetting
});
</script>

<style lang="scss" scoped>
.setting-drawer-title {
  margin-bottom: 12px;
  color: rgba(0, 0, 0, 0.85);
  line-height: 22px;
  font-weight: bold;
  .drawer-title {
    font-size: 14px;
  }
}
.setting-drawer-block-checbox {
  display: flex;
  justify-content: flex-start;
  align-items: center;
  margin-top: 10px;
  margin-bottom: 20px;

  .setting-drawer-block-checbox-item {
    position: relative;
    margin-right: 16px;
    border-radius: 2px;
    cursor: pointer;

    img {
      width: 48px;
      height: 48px;
    }

    .custom-img {
      width: 48px;
      height: 38px;
      border-radius: 5px;
      box-shadow: var(--shadow-sm, 1px 1px 2px rgba(0, 0, 0, 0.12));
    }

    .setting-drawer-block-checbox-selectIcon {
      position: absolute;
      top: 0;
      right: 0;
      width: 100%;
      height: 100%;
      padding-top: 15px;
      padding-left: 24px;
      color: var(--el-color-primary, #1890ff);
      font-weight: 700;
      font-size: 14px;
    }
  }
}

.drawer-item {
  padding: 12px 0;
  font-size: 14px;

  .comp-style {
    float: right;
    margin: -3px 8px 0px 0px;
  }
}
</style>
