<template>
  <el-card shadow="never" class="stat-card" :class="{ 'stat-card--hero': size === 'hero' }" :style="{ '--card-bg': gradient }">
    <div class="stat-card__inner">
      <div v-if="icon" class="stat-card__icon">
        <el-icon :size="size === 'hero' ? 30 : 22">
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
    gradient?: string;
    trend?: number;
    animate?: boolean;
    decimals?: number;
    /** hero 大卡：更大数字与图标，用于 Bento 核心 KPI 位 */
    size?: 'default' | 'hero';
  }>(),
  {
    gradient: 'var(--card-gradient-total)',
    animate: true,
    decimals: 0,
    size: 'default'
  }
);

const displayValue = computed(() => props.value);
</script>

<style lang="scss" scoped>
.stat-card {
  border: none;
  border-radius: var(--card-radius, 12px);
  background: var(--card-bg);
  color: #fff;
  transition:
    transform var(--transition-base, 0.25s ease),
    box-shadow var(--transition-base, 0.25s ease);
  margin-bottom: 16px;

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 12px 24px rgba(0, 0, 0, 0.15);
  }

  &__inner {
    display: flex;
    align-items: center;
    gap: 16px;
  }

  &__icon {
    display: flex;
    align-items: center;
    justify-content: center;
    width: 48px;
    height: 48px;
    border-radius: 12px;
    background: rgba(255, 255, 255, 0.2);
    flex-shrink: 0;
  }

  &__label {
    font-size: 13px;
    opacity: 0.85;
  }

  &__value {
    font-size: 26px;
    font-weight: 700;
    line-height: 1.2;
    margin: 4px 0;
  }

  &__tip {
    font-size: 12px;
    opacity: 0.75;
  }

  &__trend {
    font-size: 12px;
    display: flex;
    align-items: center;
    gap: 2px;
    opacity: 0.9;
    margin-top: 2px;
  }

  &__period {
    margin-left: 4px;
    opacity: 0.7;
  }

  // hero 大卡（Bento 核心 KPI 位）
  &--hero {
    .stat-card__inner {
      gap: 20px;
    }

    .stat-card__icon {
      width: 64px;
      height: 64px;
      border-radius: 16px;
    }

    .stat-card__label {
      font-size: 14px;
    }

    .stat-card__value {
      font-size: 40px;
      margin: 6px 0;
    }
  }
}
</style>
