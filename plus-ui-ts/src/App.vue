<template>
  <el-config-provider :locale="appStore.locale" :size="appStore.size">
    <router-view />
    <FilePreview />
  </el-config-provider>
</template>

<script setup lang="ts">
import { useSettingsStore } from '@/store/modules/settings';
import { applyAppearance, applyGradientButton, handleThemeStyle } from '@/utils/theme';
import { useAppStore } from '@/store/modules/app';
import FilePreview from '@/components/FilePreview/index.vue';

const appStore = useAppStore();

onMounted(() => {
  nextTick(() => {
    // 初始化主题样式
    const settingsStore = useSettingsStore();
    handleThemeStyle(settingsStore.theme);
    applyAppearance(settingsStore.radiusLevel, settingsStore.compactMode);
    applyGradientButton(settingsStore.gradientButton);
  });
});
</script>
