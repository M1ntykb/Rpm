<template>
  <div class="empty-state">
    <el-empty :description="resolvedDescription" :image-size="imageSize">
      <template v-if="$slots.default" #default>
        <slot />
      </template>
    </el-empty>
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';

const props = withDefaults(
  defineProps<{
    description?: string;
    imageSize?: number;
  }>(),
  {
    imageSize: 120
  }
);

const { t } = useI18n();
const resolvedDescription = computed(() => props.description || t('common.empty'));
</script>

<style lang="scss" scoped>
.empty-state {
  padding: 24px 0;
}
</style>
