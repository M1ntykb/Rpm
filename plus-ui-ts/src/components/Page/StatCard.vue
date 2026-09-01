<template>
  <el-card shadow="never" class="stat-card" :class="{ 'stat-card--hero': size === 'hero' }">
    <div class="stat-card__inner">
      <div v-if="icon" class="stat-card__icon" :class="`tone-${tone}`">
        <el-icon :size="size === 'hero' ? 30 : 20">
          <component :is="icon" />
        </el-icon>
      </div>
      <div class="stat-card__body">
        <div class="stat-card__label">{{ label }}</div>
        <div class="stat-card__value">
          <count-to v-if="animate && typeof value === 'number'" :end-val="value" :duration="1500" :decimals="decimals" />
          <template v-else>{{ displayValue }}</template>
        </div>
        <div v-if="tip" class="stat-card__tip">{{ tip }}</div>
        <div v-if="trend !== undefined" class="stat-card__trend">
          <el-icon>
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
import { CaretBottom, CaretTop } from '@element-plus/icons-vue';
import { useI18n } from 'vue-i18n';
import CountTo from '@/components/CountTo/index.vue';
import type { Component } from 'vue';

const { t } = useI18n();
const props = withDefaults(
  defineProps<{
    label: string;
    value: number | string;
    tip?: string;
    icon?: Component | string;
    /** 图标块色调：浅色语义底 + 语义色图标（方案 B 浅色统计卡） */
    tone?: 'primary' | 'success' | 'warning' | 'danger' | 'info';
    trend?: number;
    animate?: boolean;
    decimals?: number;
    /** hero 大卡：更大数字与图标，用于 Bento 核心 KPI 位 */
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
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: var(--card-radius, 12px);
  background: var(--bg-card, #fff);
  box-shadow: var(--shadow-sm);
  color: var(--text-primary, #1e293b);
  transition:
    transform var(--transition-base, 0.25s ease),
    box-shadow var(--transition-base, 0.25s ease);
  margin-bottom: 16px;

  &:hover {
    transform: translateY(-2px);
    box-shadow: var(--shadow-md);
  }

  &__inner {
    display: flex;
    align-items: center;
    gap: 14px;
  }

  &__icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 44px;
    height: 44px;
    border-radius: 10px;
    flex-shrink: 0;

    &.tone-primary {
      background: var(--el-color-primary-light-9);
      color: var(--el-color-primary);
    }
    &.tone-success {
      background: var(--semantic-success-light);
      color: var(--semantic-success);
    }
    &.tone-warning {
      background: var(--semantic-warning-light);
      color: var(--semantic-warning);
    }
    &.tone-danger {
      background: var(--semantic-danger-light);
      color: var(--semantic-danger);
    }
    &.tone-info {
      background: var(--semantic-info-light);
      color: var(--semantic-info);
    }
  }

  &__label {
    font-size: 13px;
    color: var(--text-secondary, #64748b);
  }

  &__value {
    font-size: 24px;
    font-weight: 600;
    line-height: 1.2;
    letter-spacing: -0.3px;
    margin: 4px 0;
    color: var(--text-primary, #1e293b);
  }

  &__tip {
    font-size: 12px;
    color: var(--text-muted, #94a3b8);
  }

  &__trend {
    font-size: 12px;
    display: flex;
    align-items: center;
    gap: 2px;
    color: var(--text-secondary, #64748b);
    margin-top: 2px;
  }

  &__period {
    margin-left: 4px;
    color: var(--text-muted, #94a3b8);
  }

  // hero 大卡（Bento 核心 KPI 位）
  &--hero {
    .stat-card__inner {
      gap: 18px;
    }

    .stat-card__icon {
      width: 56px;
      height: 56px;
      border-radius: 14px;
    }

    .stat-card__label {
      font-size: 14px;
    }

    .stat-card__value {
      font-size: 34px;
      margin: 6px 0;
    }
  }
}
</style>
