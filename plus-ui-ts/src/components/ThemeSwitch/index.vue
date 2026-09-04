<template>
  <el-button
    class="theme-switch-btn"
    round
    size="small"
    type="primary"
    :aria-pressed="isDark"
    :aria-label="isDark ? t('navbar.themeToLight') : t('navbar.themeToDark')"
    @click="onToggle"
  >
    <el-icon class="theme-switch-btn__icon" :size="16">
      <Moon v-if="isDark" />
      <Sunny v-else />
    </el-icon>
    <span class="theme-switch-btn__label">{{ isDark ? t('navbar.themeDark') : t('navbar.themeLight') }}</span>
  </el-button>
</template>

<script setup lang="ts">
import { Moon, Sunny } from '@element-plus/icons-vue';
import { useDark, useToggle } from '@vueuse/core';
import { watch } from 'vue';
import { useI18n } from 'vue-i18n';
import { SideThemeEnum } from '@/enums/SideThemeEnum';
import { useSettingsStore } from '@/store/modules/settings';

const { t } = useI18n();
const settingsStore = useSettingsStore();

/** 与布局设置抽屉共用 useDarkKey，避免两处开关状态分叉 */
const isDark = useDark({
  storageKey: 'useDarkKey',
  valueDark: 'dark',
  valueLight: 'light'
});
const toggleDark = useToggle(isDark);

watch(
  isDark,
  (dark) => {
    settingsStore.sideTheme = dark ? SideThemeEnum.DARK : SideThemeEnum.LIGHT;
  },
  { immediate: true }
);

const onToggle = () => {
  toggleDark();
};
</script>

<style lang="scss" scoped>
.theme-switch-btn {
  height: 32px;
  padding: 0 14px;
  font-weight: 600;
  letter-spacing: 0.02em;
  border-width: 1px;
  color: var(--el-color-white);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.12);
}

.theme-switch-btn__icon {
  margin-right: 4px;
}

.theme-switch-btn__label {
  font-size: 13px;
  line-height: 1;
}
</style>
