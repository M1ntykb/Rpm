<template>
  <el-dialog
    v-model="visible"
    draggable
    :title="t('workflowProcessComponents.processIntervention')"
    :width="props.width"
    :height="props.height"
    :close-on-click-modal="false"
  >
    <el-descriptions v-loading="loading" class="margin-top" :title="`${task.flowName}(${task.flowCode})`" :column="2" border>
      <el-descriptions-item :label="t('workflowTaskWait.taskName')">{{ task.nodeName }}</el-descriptions-item>
      <el-descriptions-item :label="t('workflowProcessComponents.descNodeCode')">{{ task.nodeCode }}</el-descriptions-item>
      <el-descriptions-item :label="t('workflowProcessComponents.descStartTime')">{{ task.createTime }}</el-descriptions-item>
      <el-descriptions-item :label="t('workflowProcessComponents.descInstanceId')">{{ task.instanceId }}</el-descriptions-item>
      <el-descriptions-item :label="t('workflowProcessComponents.descVersion')">{{ task.version }}.0</el-descriptions-item>
      <el-descriptions-item :label="t('workflowProcessComponents.descBusinessId')">{{ task.businessId }}</el-descriptions-item>
    </el-descriptions>
    <template #footer>
      <span class="dialog-footer">
        <el-button v-if="task.flowStatus === 'waiting'" :disabled="buttonDisabled" type="primary" @click="openTransferTask">{{
          t('workflowProcessComponents.transfer')
        }}</el-button>
        <el-button
          v-if="task.flowStatus === 'waiting' && Number(task.nodeRatio) > 0"
          :disabled="buttonDisabled"
          type="primary"
          @click="openMultiInstanceUser"
        >
          {{ t('workflowProcessComponents.addSign') }}
        </el-button>
        <el-button
          v-if="task.flowStatus === 'waiting' && Number(task.nodeRatio) > 0"
          :disabled="buttonDisabled"
          type="primary"
          @click="handleTaskUser"
        >
          {{ t('workflowProcessComponents.subSign') }}
        </el-button>
        <el-button v-if="task.flowStatus === 'waiting'" :disabled="buttonDisabled" type="danger" @click="handleTerminationTask">{{
          t('workflowProcessComponents.terminate')
        }}</el-button>
      </span>
    </template>
    <!-- 转办 -->
    <UserSelect ref="transferTaskRef" :multiple="false" @confirm-call-back="handleTransferTask"></UserSelect>
    <!-- 加签组件 -->
    <UserSelect ref="multiInstanceUserRef" :multiple="true" @confirm-call-back="addMultiInstanceUser"></UserSelect>
    <el-dialog
      v-model="deleteSignatureVisible"
      draggable
      :title="t('workflowProcessComponents.removeSignTitle')"
      width="700px"
      height="400px"
      append-to-body
      :close-on-click-modal="false"
      ><div>
        <el-table :data="deleteUserList" border>
          <el-table-column prop="nodeName" :label="t('workflowTaskWait.taskName')" />
          <el-table-column prop="nickName" :label="t('workflowTaskWait.assignee')" />
          <el-table-column :label="t('workflowTaskWait.actions')" align="center" width="160">
            <template #default="scope">
              <el-button type="danger" size="small" icon="Delete" @click="deleteMultiInstanceUser(scope.row)">{{
                t('workflowProcessComponents.deleteRow')
              }}</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
  </el-dialog>
</template>
<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { propTypes } from '@/utils/propTypes';
import { FlowTaskVO, TaskOperationBo } from '@/api/workflow/task/types';
import UserSelect from '@/components/UserSelect';

const { t } = useI18n();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
import { getTask, taskOperation, currentTaskAllUser, terminationTask } from '@/api/workflow/task';
const props = defineProps({
  width: propTypes.string.def('50%'),
  height: propTypes.string.def('100%')
});
const emits = defineEmits(['submitCallback']);
const transferTaskRef = ref<InstanceType<typeof UserSelect>>();
const multiInstanceUserRef = ref<InstanceType<typeof UserSelect>>();
//遮罩层
const loading = ref(true);
//按钮
const buttonDisabled = ref(true);
const visible = ref(false);
//减签弹窗
const deleteSignatureVisible = ref(false);
//可减签的人员
const deleteUserList = ref<any>([]);
//任务
const task = ref<FlowTaskVO>({
  id: undefined,
  createTime: undefined,
  updateTime: undefined,
  tenantId: undefined,
  definitionId: undefined,
  instanceId: undefined,
  flowName: undefined,
  businessId: undefined,
  nodeCode: undefined,
  nodeName: undefined,
  flowCode: undefined,
  flowStatus: undefined,
  formCustom: undefined,
  formPath: undefined,
  nodeType: undefined,
  nodeRatio: undefined,
  version: undefined,
  applyNode: undefined,
  buttonList: []
});

const open = (taskId: string) => {
  visible.value = true;
  getTask(taskId).then((response) => {
    loading.value = false;
    buttonDisabled.value = false;
    task.value = response.data;
  });
};

//打开转办
const openTransferTask = () => {
  transferTaskRef.value.open();
};
//转办
const handleTransferTask = async (data) => {
  if (data && data.length > 0) {
    const taskOperationBo = reactive<TaskOperationBo>({
      userId: data[0].userId,
      taskId: task.value.id,
      message: ''
    });
    await proxy?.$modal.confirm(t('workflowTaskWait.confirmSubmit'));
    loading.value = true;
    buttonDisabled.value = true;
    await taskOperation(taskOperationBo, 'transferTask').finally(() => {
      loading.value = false;
      buttonDisabled.value = false;
    });
    visible.value = false;
    emits('submitCallback');
    proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
  } else {
    proxy?.$modal.msgWarning(t('workflowProcessComponents.selectUserWarn'));
  }
};
//加签
const openMultiInstanceUser = async () => {
  multiInstanceUserRef.value.open();
};
//加签
const addMultiInstanceUser = async (data) => {
  if (data && data.length > 0) {
    const taskOperationBo = reactive<TaskOperationBo>({
      userIds: data.map((e) => e.userId),
      taskId: task.value.id,
      message: ''
    });
    await proxy?.$modal.confirm(t('workflowTaskWait.confirmSubmit'));
    loading.value = true;
    buttonDisabled.value = true;
    await taskOperation(taskOperationBo, 'addSignature').finally(() => {
      loading.value = false;
      buttonDisabled.value = false;
    });
    visible.value = false;
    emits('submitCallback');
    proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
  } else {
    proxy?.$modal.msgWarning(t('workflowProcessComponents.selectUserWarn'));
  }
};
//减签
const deleteMultiInstanceUser = async (row) => {
  await proxy?.$modal.confirm(t('workflowTaskWait.confirmSubmit'));
  loading.value = true;
  buttonDisabled.value = true;
  const taskOperationBo = reactive<TaskOperationBo>({
    userIds: [row.userId],
    taskId: task.value.id,
    message: ''
  });
  await taskOperation(taskOperationBo, 'reductionSignature').finally(() => {
    loading.value = false;
    buttonDisabled.value = false;
  });
  visible.value = false;
  emits('submitCallback');
  proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
};
//获取办理人
const handleTaskUser = async () => {
  const data = await currentTaskAllUser(task.value.id);
  deleteUserList.value = data.data;
  if (deleteUserList.value && deleteUserList.value.length > 0) {
    deleteUserList.value.forEach((e) => {
      e.nodeName = task.value.nodeName;
    });
  }
  deleteSignatureVisible.value = true;
};

//终止任务
const handleTerminationTask = async () => {
  const params = {
    taskId: task.value.id,
    comment: ''
  };
  await proxy?.$modal.confirm(t('workflowProcessComponents.confirmTerminate'));
  loading.value = true;
  buttonDisabled.value = true;
  await terminationTask(params).finally(() => {
    loading.value = false;
    buttonDisabled.value = false;
  });
  visible.value = false;
  emits('submitCallback');
  proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
};
/**
 * 对外暴露子组件方法
 */
defineExpose({
  open
});
</script>
