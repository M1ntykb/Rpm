<template>
  <section class="correction-editor">
    <p class="correction-editor__description">{{ t('correction.description') }}</p>
    <el-alert v-if="invalid" :title="t('correction.invalid')" type="error" :closable="false" class="mb-3" />
    <div v-for="(item, index) in modelValue" :key="index" class="correction-editor__item">
      <div class="correction-editor__target">
        <el-select :model-value="item.targetType" :aria-label="t('correction.type')" @update:model-value="changeType(index, $event)">
          <el-option v-for="type in targetTypes" :key="type" :value="type" :label="t(`correction.${type}`)" />
        </el-select>
        <el-select
          :model-value="item.targetCode"
          filterable
          :aria-label="t('correction.target')"
          @update:model-value="changeItem(index, { targetCode: String($event) })"
        >
          <el-option v-for="code in targetCodes(item.targetType)" :key="code" :value="code" :label="t(`correction.${code}`)" />
        </el-select>
        <el-button type="danger" link @click="removeItem(index)">{{ t('correction.remove') }}</el-button>
      </div>
      <el-input
        :model-value="item.instruction"
        type="textarea"
        :rows="2"
        maxlength="500"
        show-word-limit
        :placeholder="t('correction.instruction')"
        :aria-label="t('correction.instruction')"
        @update:model-value="changeItem(index, { instruction: $event })"
      />
    </div>
    <el-button :disabled="modelValue.length >= 30" @click="addItem">{{ t('correction.add') }}</el-button>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { useI18n } from 'vue-i18n';
import type { CorrectionTargetType, ProjectCorrectionItem } from '@/api/rpm/project/correction';
import { correctionFieldCodes, rpmProjectCorrectionZh, rpmProjectCorrectionEn } from '@/lang/rpmProjectCorrection';

const props = defineProps<{ modelValue: ProjectCorrectionItem[] }>();
const emit = defineEmits<{ 'update:modelValue': [items: ProjectCorrectionItem[]] }>();
const { t } = useI18n({ messages: { zh_CN: { correction: rpmProjectCorrectionZh }, en_US: { correction: rpmProjectCorrectionEn } } });
const invalid = ref(false);
const targetTypes: CorrectionTargetType[] = ['FIELD', 'MATERIAL', 'MEMBERS', 'BUDGET'];
const targetCodes = (type: CorrectionTargetType): readonly string[] => {
  switch (type) {
    case 'FIELD':
      return correctionFieldCodes;
    case 'MATERIAL':
      return ['applyAttachmentOssIds', 'TASK_BOOK', 'IMPLEMENTATION_PLAN', 'materials'];
    case 'MEMBERS':
      return ['members'];
    case 'BUDGET':
      return ['budget', 'totalBudgetAmount', 'appliedBudgetAmount'];
    default: {
      const exhaustive: never = type;
      return exhaustive;
    }
  }
};
const changeItem = (index: number, patch: Partial<ProjectCorrectionItem>) => {
  emit(
    'update:modelValue',
    props.modelValue.map((item, i) => (i === index ? { ...item, ...patch } : item))
  );
};
const changeType = (index: number, type: CorrectionTargetType) => changeItem(index, { targetType: type, targetCode: targetCodes(type)[0] });
const addItem = () => emit('update:modelValue', [...props.modelValue, { targetType: 'FIELD', targetCode: 'project', instruction: '' }]);
const removeItem = (index: number) =>
  emit(
    'update:modelValue',
    props.modelValue.filter((_, i) => i !== index)
  );
const validate = () => {
  invalid.value =
    props.modelValue.length === 0 || props.modelValue.length > 30 || props.modelValue.some((item) => !item.targetCode || !item.instruction.trim());
  return !invalid.value;
};
defineExpose({ validate });
</script>

<style scoped>
.correction-editor__description {
  margin: 0 0 12px;
  color: var(--el-text-color-secondary);
}
.correction-editor__item {
  margin-bottom: 16px;
}
.correction-editor__target {
  display: grid;
  grid-template-columns: 140px minmax(140px, 1fr) auto;
  gap: 8px;
  margin-bottom: 8px;
}
@media (max-width: 600px) {
  .correction-editor__target {
    grid-template-columns: 1fr;
  }
}
</style>
