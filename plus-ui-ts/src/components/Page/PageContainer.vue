<template>
  <div class="page-container" :class="{ 'page-container--flush': flush }">
    <div v-if="title || $slots.extra" class="page-container__header">
      <div class="page-container__title-wrap">
        <h2 v-if="title" class="page-container__title">{{ title }}</h2>
        <p v-if="subtitle" class="page-container__subtitle">{{ subtitle }}</p>
      </div>
      <div v-if="$slots.extra" class="page-container__extra">
        <slot name="extra" />
      </div>
    </div>
    <slot />
  </div>
</template>

<script setup lang="ts">
defineProps<{
  title?: string;
  subtitle?: string;
  flush?: boolean;
}>();
</script>

<style lang="scss" scoped>
.page-container__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.page-container__title {
  margin: 0;
  font-size: var(--font-size-xl, 20px);
  font-weight: 600;
  color: var(--text-primary, #1e293b);
  line-height: 1.4;
}

.page-container__subtitle {
  margin: 4px 0 0;
  font-size: var(--font-size-sm, 13px);
  line-height: 1.5;
  color: var(--text-secondary, #64748b);
}

.page-container__extra {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 8px;
}
</style>
