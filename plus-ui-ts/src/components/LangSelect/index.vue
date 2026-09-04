<template>
  <el-dropdown trigger="click" @command="handleLanguageChange">
    <button type="button" class="lang-select--style" :aria-label="t('navbar.language')">
      <svg-icon icon-class="language" />
      <span class="lang-select__label">{{ currentLabel }}</span>
    </button>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item :disabled="appStore.language === 'zh_CN'" command="zh_CN">{{ t('langSelect.zh') }}</el-dropdown-item>
        <el-dropdown-item :disabled="appStore.language === 'en_US'" command="en_US">{{ t('langSelect.en') }}</el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useI18n } from 'vue-i18n';
import { useAppStore } from '@/store/modules/app';
import SvgIcon from '@/components/SvgIcon/index.vue';

const appStore = useAppStore();
const { locale, t } = useI18n();

const currentLabel = computed(() => (appStore.language === 'en_US' ? t('langSelect.en') : t('langSelect.zh')));

const handleLanguageChange = (lang: string) => {
  locale.value = lang;
  appStore.changeLanguage(lang);
  ElMessage.success(t('langSelect.switchOk'));
};
</script>

<style lang="scss" scoped>
.lang-select--style {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin: 0;
  padding: 0 4px;
  border: 0;
  background: transparent;
  color: inherit;
  font-size: 18px;
  line-height: 1;
  cursor: pointer;
}

.lang-select__label {
  font-size: 13px;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;
}
</style>
