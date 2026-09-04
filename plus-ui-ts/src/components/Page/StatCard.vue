<template>
  <el-card shadow="never" class="stat-card" :class="['stat-card--' + size, 'tone-' + tone]" role="group" :aria-label="label + ': ' + displayValue">
    <div class="stat-card__inner">
      <div v-if="icon" class="stat-card__icon" aria-hidden="true">
        <el-icon :size="size === 'hero' ? 25 : 20">
          <component :is="icon" />
        </el-icon>
      </div>
      <div class="stat-card__body">
        <div class="stat-card__label">{{ label }}</div>
        <div class="stat-card__value">
          <count-to v-if="animate && typeof value === 'number'" :end-val="value" :duration="1100" :decimals="decimals" />
          <template v-else>{{ displayValue }}</template>
        </div>
        <div v-if="tip" class="stat-card__tip">{{ tip }}</div>
        <div v-if="trend !== undefined" class="stat-card__trend" :class="trend >= 0 ? 'is-up' : 'is-down'">
          <el-icon aria-hidden="true">
            <CaretTop v-if="trend >= 0" />
            <CaretBottom v-else />
          </el-icon>
          <span>{{ Math.abs(trend) }}%</span>
          <span class="stat-card__period">{{ t('common.vsLastMonth') }}</span>
        </div>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import CountTo from '@/components/CountTo/index.vue';
import { CaretBottom, CaretTop } from '@element-plus/icons-vue';
import type { Component } from 'vue';
import { useI18n } from 'vue-i18n';

const { t } = useI18n();
const props = withDefaults(
  defineProps<{
    label: string;
    value: number | string;
    tip?: string;
    icon?: Component | string;
    tone?: 'primary' | 'success' | 'warning' | 'danger' | 'info';
    trend?: number;
    animate?: boolean;
    decimals?: number;
    size?: 'default' | 'hero';
  }>(),
  {
    tone: 'primary',
    animate: true,
    decimals: 0,
    size: 'default'
  }
);

const displayValue = computed(() => props.value);
</script>

<style lang="scss" scoped>
.stat-card {
  --stat-tone: var(--el-color-primary);
  position: relative;
  height: 100%;
  margin: 0;
  overflow: hidden;
  border: 1px solid color-mix(in srgb, var(--border-light, #e5e7eb) 88%, transparent);
  border-radius: 12px;
  background: var(--bg-card, #ffffff);
  color: var(--text-primary, #0f172a);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.035);
  transition:
    border-color var(--transition-fast, 0.2s ease),
    box-shadow var(--transition-fast, 0.2s ease);

  &::before {
    content: '';
    position: absolute;
    top: 0;
    bottom: 0;
    left: 0;
    width: 3px;
    background: var(--stat-tone);
    opacity: 0.78;
  }

  &:hover {
    border-color: color-mix(in srgb, var(--stat-tone) 30%, var(--border-light, #e5e7eb));
    box-shadow: 0 8px 22px rgba(15, 23, 42, 0.065);
  }

  &.tone-success {
    --stat-tone: var(--semantic-success, #16a34a);
  }

  &.tone-warning {
    --stat-tone: var(--semantic-warning, #d97706);
  }

  &.tone-danger {
    --stat-tone: var(--semantic-danger, #dc2626);
  }

  &.tone-info {
    --stat-tone: var(--semantic-info, #6366f1);
  }

  :deep(.el-card__body) {
    height: 100%;
    padding: 21px 22px;
  }

  &__inner {
    display: flex;
    align-items: center;
    gap: 16px;
    height: 100%;
  }

  &__icon {
    display: flex;
    flex: 0 0 48px;
    align-items: center;
    justify-content: center;
    width: 48px;
    height: 48px;
    border-radius: 11px;
    background: color-mix(in srgb, var(--stat-tone) 9%, transparent);
    color: var(--stat-tone);
  }

  &__body {
    min-width: 0;
  }

  &__label {
    overflow: hidden;
    color: var(--text-secondary, #64748b);
    font-size: 12px;
    font-weight: 520;
    line-height: 1.45;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__value {
    margin: 5px 0 3px;
    overflow: hidden;
    color: var(--text-primary, #0f172a);
    font-variant-numeric: tabular-nums;
    font-size: 27px;
    font-weight: 700;
    letter-spacing: -0.035em;
    line-height: 1.2;
    text-overflow: ellipsis;
  }

  &__tip {
    overflow: hidden;
    color: var(--text-muted, #94a3b8);
    font-size: 11px;
    line-height: 1.45;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  &__trend {
    display: flex;
    align-items: center;
    gap: 2px;
    margin-top: 4px;
    color: var(--text-secondary, #64748b);
    font-size: 11px;

    &.is-up {
      color: var(--semantic-success, #16a34a);
    }

    &.is-down {
      color: var(--semantic-danger, #dc2626);
    }
  }

  &__period {
    margin-left: 4px;
    color: var(--text-muted, #94a3b8);
  }

  &--hero {
    min-height: 136px;

    .stat-card__icon {
      flex-basis: 54px;
      width: 54px;
      height: 54px;
      border-radius: 12px;
    }

    .stat-card__value {
      font-size: clamp(28px, 2.2vw, 34px);
    }
  }
}

@media (max-width: 767px) {
  .stat-card {
    &--hero {
      min-height: 122px;
    }

    :deep(.el-card__body) {
      padding: 18px;
    }
  }
}

@media (prefers-reduced-motion: reduce) {
  .stat-card {
    transition: none;
  }
}
</style>
