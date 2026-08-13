<template>
  <el-dialog
    :model-value="modelValue"
    :title="title"
    width="480px"
    append-to-body
    destroy-on-close
    @update:model-value="emit('update:modelValue', $event)"
  >
    <el-form label-width="100px">
      <el-form-item :label="t('rpmApproveDialog.conclusion')">
        <el-radio-group :model-value="approved" @update:model-value="onApprovedChange">
          <el-radio :value="true">{{ t('rpmApproveDialog.pass') }}</el-radio>
          <el-radio :value="false">{{ t('rpmApproveDialog.reject') }}</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item :label="t('rpmApproveDialog.remark')">
        <el-input
          :model-value="remark"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          :placeholder="t('rpmApproveDialog.remarkPh')"
          @update:model-value="emit('update:remark', $event)"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button :loading="loading" type="primary" @click="emit('confirm')">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
      <el-button @click="emit('update:modelValue', false)">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';

withDefaults(
  defineProps<{
    modelValue: boolean;
    title: string;
    approved: boolean;
    remark?: string;
    loading?: boolean;
  }>(),
  {
    remark: undefined,
    loading: false
  }
);

const emit = defineEmits<{
  'update:modelValue': [value: boolean];
  'update:approved': [value: boolean];
  'update:remark': [value: string | undefined];
  confirm: [];
}>();

const { t } = useI18n();

const onApprovedChange = (value: string | number | boolean | undefined) => {
  emit('update:approved', value === true);
};
</script>
