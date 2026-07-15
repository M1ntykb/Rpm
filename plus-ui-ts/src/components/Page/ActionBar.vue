<template>
  <div class="action-bar">
    <div class="action-bar__left">
      <slot />
    </div>
    <div v-if="$slots.right" class="action-bar__right">
      <slot name="right" />
    </div>
  </div>
</template>

<style lang="scss" scoped>
.action-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;

  &__left,
  &__right {
    display: flex;
    align-items: center;
    flex-wrap: wrap;
    gap: 8px;
  }
}

@media (max-width: 991px) {
  .action-bar {
    flex-direction: column;
    align-items: stretch;

    &__left,
    &__right {
      width: 100%;
      justify-content: flex-start;
    }
  }
}
</style>
