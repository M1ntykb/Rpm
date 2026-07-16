<template>
  <!-- 已归档：字典若被 Redis 旧缓存成「无 list_class」时，dict-tag 会退化为纯文本；此处固定为与已结题一致的浅色 Tag + 独立配色 -->
  <el-tag v-if="value === 'ARCHIVED'" type="success" class="rpm-project-status-archived" effect="light">
    {{ label }}
  </el-tag>
  <dict-tag v-else :options="options" :value="value" />
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';

const props = defineProps<{
  value?: string | null;
  options: DictDataOption[];
}>();

const { t, te, locale } = useI18n();

const label = computed(() => {
  void locale.value;
  const v = props.value;
  if (v === undefined || v === null || v === '') return '';
  const hit = props.options?.find((o) => o.value == v);
  const raw = hit?.label ?? String(v);
  const key = `dictLabel.${raw}`;
  if (te(key)) {
    return String(t(key));
  }
  return raw;
});
</script>
