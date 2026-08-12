<template>
  <div class="feature-hint" :class="{ 'is-expanded': expanded }">
    <button type="button" class="feature-hint__bar" :aria-expanded="expanded" @click="toggle">
      <el-icon class="feature-hint__icon"><InfoFilled /></el-icon>
      <span class="feature-hint__label">{{ label || t('common.featureHintBar') }}</span>
      <span v-if="!expanded && title" class="feature-hint__preview">{{ title }}</span>
      <el-icon class="feature-hint__chevron">
        <ArrowUp v-if="expanded" />
        <ArrowDown v-else />
      </el-icon>
    </button>
    <transition name="el-fade-in">
      <div v-show="expanded" class="feature-hint__body">
        <div v-if="title" class="feature-hint__text">{{ title }}</div>
        <slot />
      </div>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { InfoFilled, ArrowUp, ArrowDown } from '@element-plus/icons-vue';
import { useI18n } from 'vue-i18n';

const props = withDefaults(
  defineProps<{
    /** 提示全文（展开后显示） */
    title?: string;
    /** 细条左侧文案，默认「功能说明」 */
    label?: string;
    /** 折叠状态记忆 key（建议页面级唯一，如 'rpm-periodRecord'）；不传则不记忆 */
    storageKey?: string;
  }>(),
  {
    title: '',
    label: '',
    storageKey: ''
  }
);

const { t } = useI18n();

const storageKey = computed(() => (props.storageKey ? `feature-hint:${props.storageKey}` : ''));
const expanded = ref(false);

const toggle = () => {
  expanded.value = !expanded.value;
  if (storageKey.value) {
    localStorage.setItem(storageKey.value, expanded.value ? '1' : '0');
  }
};

onMounted(() => {
  if (storageKey.value) {
    expanded.value = localStorage.getItem(storageKey.value) === '1';
  }
});
</script>

<style lang="scss" scoped>
.feature-hint {
  margin-bottom: var(--spacing-md, 12px);
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: var(--btn-radius, 8px);
  background: var(--bg-elevated, #f8fafc);
  overflow: hidden;

  &__bar {
    display: flex;
    align-items: center;
    gap: 6px;
    width: 100%;
    min-height: 32px;
    padding: 4px 10px;
    border: 0;
    background: transparent;
    color: var(--text-secondary, #64748b);
    font-size: 12px;
    cursor: pointer;
    text-align: left;
    transition:
      color var(--transition-fast, 0.2s ease),
      background-color var(--transition-fast, 0.2s ease);

    &:hover {
      color: var(--el-color-primary);
      background: var(--el-color-primary-light-9);
    }
  }

  &__icon {
    color: var(--el-color-primary);
    flex-shrink: 0;
  }

  &__label {
    flex-shrink: 0;
    font-weight: 500;
  }

  &__preview {
    flex: 1;
    min-width: 0;
    overflow: hidden;
    white-space: nowrap;
    text-overflow: ellipsis;
    opacity: 0.75;
  }

  &__chevron {
    margin-left: auto;
    flex-shrink: 0;
  }

  &__body {
    padding: 8px 12px 10px 28px;
    border-top: 1px dashed var(--border-light, #e2e8f0);
    color: var(--text-secondary, #64748b);
    font-size: 13px;
    line-height: 1.6;
  }
}
</style>
