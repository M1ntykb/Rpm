<template>
  <div class="approval-button-bar" :class="{ 'is-end': align === 'end' }">
    <div>
      <el-button v-if="submitButtonShow" :loading="props.buttonLoading" @click="submitForm('draft', mode)">{{
        t('workflowProcessComponents.draft')
      }}</el-button>
      <el-button v-if="submitButtonShow" :loading="props.buttonLoading" type="primary" @click="submitForm('submit', mode)">{{
        t('workflowProcessComponents.submitForm')
      }}</el-button>
      <el-button v-if="approvalButtonShow" :loading="props.buttonLoading" type="primary" @click="approvalVerifyOpen">{{
        t('workflowProcessComponents.approve')
      }}</el-button>
      <el-button v-if="props.id && props.status !== 'draft'" @click="handleApprovalRecord">{{
        t('workflowProcessComponents.flowProgress')
      }}</el-button>
      <slot />
    </div>
    <div>
      <el-button @click="goBack()">{{ t('workflowProcessComponents.backNav') }}</el-button>
    </div>
  </div>
</template>
<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { propTypes } from '@/utils/propTypes';

const { t } = useI18n();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const props = defineProps({
  status: propTypes.string.def(''),
  pageType: propTypes.string.def(''),
  buttonLoading: propTypes.bool.def(false),
  id: propTypes.string.def('') || propTypes.number.def(),
  mode: propTypes.bool.def(false),
  align: propTypes.string.def('between')
});
const emits = defineEmits(['submitForm', 'approvalVerifyOpen', 'handleApprovalRecord']);
//暂存，提交
const submitForm = async (type, mode) => {
  emits('submitForm', type, mode);
};
//审批
const approvalVerifyOpen = async () => {
  emits('approvalVerifyOpen');
};
//审批记录
const handleApprovalRecord = () => {
  emits('handleApprovalRecord');
};

//校验提交按钮是否显示
const submitButtonShow = computed(() => {
  return (
    props.pageType === 'add' ||
    (props.pageType === 'update' && props.status && (props.status === 'draft' || props.status === 'cancel' || props.status === 'back'))
  );
});

//校验审批按钮是否显示
const approvalButtonShow = computed(() => {
  return props.pageType === 'approval' && props.status && props.status === 'waiting';
});

//返回
const goBack = () => {
  proxy.$tab.closePage(proxy.$route);
  proxy.$router.go(-1);
};
</script>

<style scoped lang="scss">
.approval-button-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  width: 100%;

  &.is-end {
    justify-content: flex-end;
  }

  > div {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 8px;
  }

  :deep(.el-button) {
    margin: 0;
  }
}
</style>
