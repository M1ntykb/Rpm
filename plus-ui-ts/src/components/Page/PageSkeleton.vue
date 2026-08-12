<template>
  <!-- 页面级骨架屏：替代 v-loading 整页遮罩，加载期间保持版式结构 -->
  <div class="page-skeleton">
    <el-skeleton v-if="search" animated class="page-skeleton__search">
      <template #template>
        <el-skeleton-item variant="rect" style="width: 100%; height: 56px; border-radius: var(--card-radius, 12px)" />
      </template>
    </el-skeleton>

    <div v-if="cards > 0" class="page-skeleton__cards" :style="{ gridTemplateColumns: `repeat(${cards}, minmax(0, 1fr))` }">
      <el-skeleton v-for="i in cards" :key="i" animated>
        <template #template>
          <el-skeleton-item variant="rect" style="width: 100%; height: 110px; border-radius: var(--card-radius, 12px)" />
        </template>
      </el-skeleton>
    </div>

    <el-skeleton animated class="page-skeleton__table">
      <template #template>
        <el-skeleton-item variant="rect" style="width: 100%; height: 44px; border-radius: var(--input-radius, 6px)" />
        <el-skeleton-item
          v-for="i in rows"
          :key="i"
          variant="rect"
          style="width: 100%; height: 36px; margin-top: 10px; border-radius: var(--input-radius, 6px)"
        />
      </template>
    </el-skeleton>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    /** 顶部搜索栏占位 */
    search?: boolean;
    /** 统计卡占位数量（0 不显示） */
    cards?: number;
    /** 表格行占位数量 */
    rows?: number;
  }>(),
  {
    search: true,
    cards: 0,
    rows: 6
  }
);
</script>

<style lang="scss" scoped>
.page-skeleton {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-lg, 16px);

  &__cards {
    display: grid;
    gap: var(--spacing-lg, 16px);

    @media (max-width: 991px) {
      grid-template-columns: 1fr !important;
    }
  }
}
</style>
