<template>
  <!-- 已归档：字典若被 Redis 旧缓存成「无 list_class」时，dict-tag 会退化为纯文本；此处固定为与已结题一致的浅色 Tag + 独立配色 -->
  <el-tag v-if="value === 'ARCHIVED'" type="success" class="rpm-project-status-archived" effect="light">
    {{ label }}
  </el-tag>
  <dict-tag v-else :options="options" :value="value" />
</template>

<script setup lang="ts">
const props = defineProps<{
  value?: string | null;
  options: DictDataOption[];
}>();

const label = computed(() => {
  const v = props.value;
  if (v === undefined || v === null || v === '') return '';
  const hit = props.options?.find((o) => o.value == v);
  return hit?.label ?? String(v);
});
</script>
