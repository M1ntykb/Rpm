<template>
  <el-dialog v-model="visible" :title="dialogTitle" width="50%" draggable :before-close="cancel" center :close-on-click-modal="false">
    <el-form v-loading="loading" ref="ruleFormRef" :model="form" :rules="formRules" label-width="120px">
      <el-form-item :label="t('workflowProcessComponents.messageNotify')" prop="messageType">
        <el-checkbox-group v-model="form.messageType">
          <el-checkbox value="1" name="type" disabled>{{ t('workflowProcessComponents.siteMail') }}</el-checkbox>
          <el-checkbox value="2" name="type">{{ t('workflowProcessComponents.email') }}</el-checkbox>
          <el-checkbox value="3" name="type">{{ t('workflowProcessComponents.sms') }}</el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <el-form-item :label="t('workflowProcessComponents.msgContent')" prop="message">
        <el-input v-model="form.message" type="textarea" resize="none" />
      </el-form-item>
    </el-form>
    <template #footer>
      <div class="dialog-footer" style="float: right; padding-bottom: 20px">
        <el-button :disabled="buttonDisabled" type="primary" @click="submit(ruleFormRef)">{{
          t('workflowProcessDefinition.msgBoxConfirm')
        }}</el-button>
        <el-button :disabled="buttonDisabled" @click="cancel">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </div>
    </template>
  </el-dialog>
</template>
<script setup lang="ts">
import { computed, ref } from 'vue';
import { useI18n } from 'vue-i18n';
import { FormInstance } from 'element-plus';

const { t } = useI18n();
const emits = defineEmits(['submitCallback', 'cancelCallback']);
const props = defineProps({
  title: {
    type: String,
    default: ''
  }
});
const dialogTitle = computed(() => props.title || t('workflowProcessDefinition.hint'));
const ruleFormRef = ref<FormInstance>();
const loading = ref(true);
const visible = ref(false);
const buttonDisabled = ref(true);
const form = ref<Record<string, any>>({
  message: undefined,
  messageType: ['1']
});
const formRules = computed(() => ({
  messageType: [{ required: true, message: t('workflowProcessComponents.msgTypeRequired'), trigger: 'change' }],
  message: [{ required: true, message: t('workflowProcessComponents.msgContentRequired'), trigger: 'blur' }]
}));
//确认
//打开弹窗
const open = async () => {
  reset();
  visible.value = true;
  loading.value = false;
  buttonDisabled.value = false;
};
//关闭弹窗
const close = async () => {
  reset();
  visible.value = false;
};
const submit = async (formEl: FormInstance | undefined) => {
  if (!formEl) return;
  await formEl.validate((valid, fields) => {
    if (valid) {
      emits('submitCallback', form.value);
    }
  });
};
//取消
const cancel = async () => {
  visible.value = false;
  buttonDisabled.value = false;
  emits('cancelCallback');
};
//重置
const reset = async () => {
  form.value.taskIdList = [];
  form.value.message = '';
  form.value.messageType = ['1'];
};
/**
 * 对外暴露子组件方法
 */
defineExpose({
  open,
  close
});
</script>
