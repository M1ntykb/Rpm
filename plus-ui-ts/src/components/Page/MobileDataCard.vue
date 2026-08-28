<template>
  <div class="mobile-data-card">
    <div class="mobile-data-card__header">
      <div class="mobile-data-card__titles">
        <div class="mobile-data-card__title" :title="title">{{ title || '—' }}</div>
        <div v-if="subtitle" class="mobile-data-card__subtitle">{{ subtitle }}</div>
      </div>
      <div v-if="$slots.status" class="mobile-data-card__status">
        <slot name="status" />
      </div>
    </div>

    <div v-if="fields.length || $slots.fields" class="mobile-data-card__fields">
      <slot name="fields">
        <div v-for="(f, i) in fields" :key="i" class="mobile-data-card__field">
          <span class="label">{{ f.label }}</span>
          <span class="value">{{ f.value ?? '—' }}</span>
        </div>
      </slot>
    </div>

    <div v-if="$slots.actions || ($slots.more && moreVisible)" class="mobile-data-card__actions" @click.stop>
      <slot name="actions" />
      <el-dropdown v-if="$slots.more && moreVisible" trigger="click">
        <el-button link type="primary" size="small">
          {{ $t('common.more') }}
          <el-icon class="el-icon--right"><ArrowDown /></el-icon>
        </el-button>
        <template #dropdown>
          <el-dropdown-menu>
            <slot name="more" />
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ArrowDown } from '@element-plus/icons-vue';

export interface MobileDataCardField {
  label: string;
  value?: string | number | null;
}

withDefaults(
  defineProps<{
    title?: string;
    subtitle?: string;
    fields?: MobileDataCardField[];
    /** 为 false 时隐藏「更多」下拉（避免空菜单） */
    moreVisible?: boolean;
  }>(),
  {
    title: '',
    subtitle: '',
    fields: () => [],
    moreVisible: true
  }
);
</script>

<style scoped lang="scss">
.mobile-data-card {
  background: var(--bg-card, #fff);
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: 12px;
  padding: 12px 14px;
  margin-bottom: 10px;

  &__header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 8px;
    margin-bottom: 8px;
  }

  &__title {
    font-size: 15px;
    font-weight: 600;
    color: var(--text-primary, #1e293b);
    line-height: 1.35;
    word-break: break-word;
  }

  &__subtitle {
    margin-top: 2px;
    font-size: 12px;
    color: var(--text-secondary, #64748b);
  }

  &__fields {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 6px 10px;
    margin-bottom: 10px;
  }

  @media (max-width: 480px) {
    &__fields {
      grid-template-columns: 1fr;
    }
  }

  &__field {
    font-size: 12px;
    min-width: 0;

    .label {
      display: block;
      color: var(--text-secondary, #64748b);
      margin-bottom: 2px;
    }

    .value {
      color: var(--text-primary, #1e293b);
      word-break: break-word;
    }
  }

  &__actions {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 4px 8px;
    border-top: 1px solid var(--border-light, #e2e8f0);
    padding-top: 8px;
  }
}
</style>
