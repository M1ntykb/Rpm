<template>
  <div class="task-card-list">
    <div v-for="item in items" :key="item.key" class="task-card" :class="{ 'is-urgent': item.urgent }" @click="emit('select', item)">
      <div class="task-card__badge" :class="item.urgent ? 'is-urgent' : 'is-normal'">
        {{ item.urgent ? t('common.urgent') : t('common.normal') }}
      </div>
      <div class="task-card__body">
        <div class="task-card__title">{{ item.title }}</div>
        <div class="task-card__meta">
          <span v-if="item.applicant">{{ item.applicant }}</span>
          <span v-if="item.dept">· {{ item.dept }}</span>
          <span v-if="item.time">· {{ item.time }}</span>
        </div>
        <div v-if="item.flowName" class="task-card__flow">{{ item.flowName }} · {{ item.nodeName }}</div>
      </div>
      <el-button type="primary" size="small" @click.stop="emit('handle', item)">{{ actionText }}</el-button>
    </div>
    <empty-state v-if="!items.length" :description="t('profile.noTodo')" />
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';

export interface TaskCardItem {
  key: string | number;
  title: string;
  applicant?: string;
  dept?: string;
  time?: string;
  flowName?: string;
  nodeName?: string;
  urgent?: boolean;
  raw?: any;
}

const { t } = useI18n();

const props = withDefaults(
  defineProps<{
    items: TaskCardItem[];
    actionLabel?: string;
  }>(),
  {
    actionLabel: ''
  }
);

const actionText = computed(() => props.actionLabel || t('common.handle'));

const emit = defineEmits<{
  select: [item: TaskCardItem];
  handle: [item: TaskCardItem];
}>();
</script>

<style lang="scss" scoped>
.task-card-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.task-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  background: var(--bg-card, #fff);
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: var(--card-radius, 12px);
  cursor: pointer;
  transition:
    transform var(--transition-base, 0.25s ease),
    box-shadow var(--transition-base, 0.25s ease),
    border-color var(--transition-base, 0.25s ease);

  &:hover {
    transform: translateY(-2px);
    border-color: var(--brand-primary, #4361ee);
    box-shadow: 0 4px 12px rgba(67, 97, 238, 0.12);
  }

  @media (hover: none) {
    &:hover {
      transform: none;
    }
  }

  @media (max-width: 991px) {
    flex-wrap: wrap;
    align-items: flex-start;
    gap: 10px;
    padding: 12px;

    .el-button {
      width: 100%;
    }
  }

  &__badge {
    flex-shrink: 0;
    padding: 2px 10px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 600;

    &.is-urgent {
      background: rgba(239, 68, 68, 0.12);
      color: var(--semantic-danger, #ef4444);
    }

    &.is-normal {
      background: rgba(99, 102, 241, 0.12);
      color: var(--semantic-info, #6366f1);
    }
  }

  &__body {
    flex: 1;
    min-width: 0;
  }

  &__title {
    font-weight: 600;
    font-size: 14px;
    color: var(--text-primary, #1e293b);
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  @media (max-width: 991px) {
    &__title {
      white-space: normal;
      word-break: break-word;
    }
  }

  &__meta,
  &__flow {
    font-size: 12px;
    color: var(--text-muted, #94a3b8);
    margin-top: 4px;
  }
}
</style>
