<template>
  <div class="empty-state">
    <el-empty :description="description" :image-size="imageSize">
      <template v-if="$slots.default" #default>
        <slot />
      </template>
    </el-empty>
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    description?: string;
    imageSize?: number;
  }>(),
  {
    description: '暂无数据',
    imageSize: 120
  }
);
</script>

<style lang="scss" scoped>
.empty-state {
  padding: 24px 0;
}
</style>
