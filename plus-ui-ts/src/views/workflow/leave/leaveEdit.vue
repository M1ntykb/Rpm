<template>
  <div class="page-container">
    <el-card shadow="never">
      <!-- mode用于直接后端发起流程 不同接口实现方式可查看具体后端代码 -->
      <!-- 默认前端发起 前端发起更多样性 比如可以选审批人 选抄送人 上传附件等等 后端发起需要用户自行编写代码传这些参数 -->
      <approvalButton
        @submitForm="submitForm"
        @approvalVerifyOpen="approvalVerifyOpen"
        @handleApprovalRecord="handleApprovalRecord"
        :buttonLoading="buttonLoading"
        :id="form.id"
        :status="form.status"
        :pageType="routeParams.type"
        :mode="false"
      />
    </el-card>
    <el-card shadow="never" style="height: 78vh; overflow-y: auto">
      <el-form
        ref="leaveFormRef"
        v-loading="loading"
        :disabled="routeParams.type === 'view'"
        :model="form"
        :rules="leaveFormRules"
        label-width="80px"
      >
        <el-form-item :label="t('workflowLeave.formFlowCode')" v-if="routeParams.type === 'add'">
          <el-select v-model="flowCode" :placeholder="t('workflowLeave.formFlowCodePh')" style="width: 100%">
            <el-option v-for="item in flowTemplateOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('workflowLeave.leaveType')" prop="leaveType">
          <el-select v-model="form.leaveType" :placeholder="t('workflowLeave.leaveTypePh')" style="width: 100%">
            <el-option v-for="item in leaveTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('workflowLeave.leaveTime')" required>
          <el-date-picker
            v-model="leaveTime"
            value-format="YYYY-MM-DD HH:mm:ss"
            type="daterange"
            :range-separator="t('workflowLeave.rangeTo')"
            :start-placeholder="t('workflowLeave.leaveTimeStartPh')"
            :end-placeholder="t('workflowLeave.leaveTimeEndPh')"
            :default-time="[new Date(2000, 1, 1, 0, 0, 0), new Date(2000, 1, 1, 23, 59, 59)]"
            @change="changeLeaveTime()"
          />
        </el-form-item>
        <el-form-item :label="t('workflowLeave.leaveDays')" prop="leaveDays">
          <el-input v-model="form.leaveDays" disabled type="number" :placeholder="t('workflowLeave.leaveDaysPh')" />
        </el-form-item>
        <el-form-item :label="t('workflowLeave.leaveReason')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="3" :placeholder="t('workflowLeave.remarkPh')" />
        </el-form-item>
      </el-form>
    </el-card>
    <!-- 提交组件 -->
    <submitVerify ref="submitVerifyRef" :task-variables="taskVariables" @submit-callback="submitCallback" />
    <!-- 审批记录 -->
    <approvalRecord ref="approvalRecordRef" />
  </div>
</template>

<script setup name="Leave" lang="ts">
import { computed } from 'vue';
import { useI18n } from 'vue-i18n';
import { addLeave, getLeave, submitAndFlowStart, updateLeave } from '@/api/workflow/leave';
import { LeaveForm, LeaveQuery, LeaveVO } from '@/api/workflow/leave/types';
import { startWorkFlow } from '@/api/workflow/task';
import SubmitVerify from '@/components/Process/submitVerify.vue';
import ApprovalRecord from '@/components/Process/approvalRecord.vue';
import ApprovalButton from '@/components/Process/approvalButton.vue';
import { StartProcessBo } from '@/api/workflow/workflowCommon/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();

const buttonLoading = ref(false);
const loading = ref(true);
const leaveTime = ref<Array<string>>([]);
//路由参数
const routeParams = ref<Record<string, any>>({});
const leaveTypeOptions = computed(() => [
  { value: '1', label: t('workflowLeave.typePersonal') },
  { value: '2', label: t('workflowLeave.typeCompensatory') },
  { value: '3', label: t('workflowLeave.typeSick') },
  { value: '4', label: t('workflowLeave.typeMarriage') }
]);

const flowTemplateOptions = computed(() => [
  { value: 'leave1', label: t('workflowLeave.flowOrdinary') },
  { value: 'leave2', label: t('workflowLeave.flowExclusive') },
  { value: 'leave3', label: t('workflowLeave.flowParallel') },
  { value: 'leave4', label: t('workflowLeave.flowCountersign') },
  { value: 'leave5', label: t('workflowLeave.flowParallelCountersign') },
  { value: 'leave6', label: t('workflowLeave.flowMixed') }
]);
// 自定义流程可不选择 直接填写flowCode 例如 'leave1'
const flowCode = ref<string>('leave1');

//提交组件
const submitVerifyRef = ref<InstanceType<typeof SubmitVerify>>();
//审批记录组件
const approvalRecordRef = ref<InstanceType<typeof ApprovalRecord>>();

const leaveFormRef = ref<ElFormInstance>();

const submitFormData = ref<StartProcessBo>({
  businessId: '',
  flowCode: '',
  variables: {},
  bizExt: {}
});
const taskVariables = ref<Record<string, any>>({});
const bizExt = ref<Record<string, any>>({});

const initFormData: LeaveForm = {
  id: undefined,
  leaveType: undefined,
  startDate: undefined,
  endDate: undefined,
  leaveDays: undefined,
  remark: undefined,
  status: undefined
};
const data = reactive<PageData<LeaveForm, LeaveQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    startLeaveDays: undefined,
    endLeaveDays: undefined
  },
  rules: {}
});

const { form } = toRefs(data);

const leaveFormRules = computed(() => ({
  id: [{ required: true, message: t('workflowLeave.validationId'), trigger: 'blur' }],
  leaveType: [{ required: true, message: t('workflowLeave.validationLeaveType'), trigger: 'blur' }],
  leaveTime: [{ required: true, message: t('workflowLeave.validationLeaveTime'), trigger: 'blur' }],
  leaveDays: [{ required: true, message: t('workflowLeave.validationLeaveDays'), trigger: 'blur' }]
}));

/** 表单重置 */
const reset = () => {
  form.value = { ...initFormData };
  leaveTime.value = [];
  leaveFormRef.value?.resetFields();
};

const changeLeaveTime = () => {
  const startDate = new Date(leaveTime.value[0]).getTime();
  const endDate = new Date(leaveTime.value[1]).getTime();
  const diffInMilliseconds = endDate - startDate;
  form.value.leaveDays = Math.floor(diffInMilliseconds / (1000 * 60 * 60 * 24)) + 1;
};
/** 获取详情 */
const getInfo = () => {
  loading.value = true;
  buttonLoading.value = false;
  nextTick(async () => {
    const res = await getLeave(routeParams.value.id);
    Object.assign(form.value, res.data);
    leaveTime.value = [];
    leaveTime.value.push(form.value.startDate);
    leaveTime.value.push(form.value.endDate);
    loading.value = false;
    buttonLoading.value = false;
  });
};

/** 提交按钮 */
const submitForm = (status: string, mode: boolean) => {
  if (leaveTime.value.length === 0) {
    proxy?.$modal.msgError(t('workflowLeave.errLeaveTimeRequired'));
    return;
  }
  try {
    leaveFormRef.value?.validate(async (valid: boolean) => {
      form.value.startDate = leaveTime.value[0];
      form.value.endDate = leaveTime.value[1];
      if (valid) {
        buttonLoading.value = true;
        // 设置后端发起和不等于草稿状态 直接走流程发起
        if (mode && status != 'draft') {
          const res = await submitAndFlowStart(form.value).finally(() => (buttonLoading.value = false));
          form.value = res.data;
          buttonLoading.value = false;
          proxy?.$modal.msgSuccess(t('workflowTaskWait.operationSuccess'));
          proxy.$tab.closePage(proxy.$route);
          proxy.$router.go(-1);
        } else {
          let res;
          if (form.value.id) {
            res = await updateLeave(form.value).finally(() => (buttonLoading.value = false));
          } else {
            res = await addLeave(form.value).finally(() => (buttonLoading.value = false));
          }
          form.value = res.data;
          if (status === 'draft') {
            buttonLoading.value = false;
            proxy?.$modal.msgSuccess(t('workflowLeave.draftSaved'));
            proxy.$tab.closePage(proxy.$route);
            proxy.$router.go(-1);
          } else {
            await handleStartWorkFlow(res.data);
          }
        }
      }
    });
  } finally {
    buttonLoading.value = false;
  }
};

//提交申请
const handleStartWorkFlow = async (data: LeaveForm) => {
  try {
    submitFormData.value.flowCode = flowCode.value;
    submitFormData.value.businessId = data.id;
    //流程变量
    taskVariables.value = {
      // leave2/6 使用的流程变量
      leaveDays: data.leaveDays,
      // leave4/5 使用的流程变量
      userList: ['1', '3', '4']
    };
    //流程实例业务扩展字段
    bizExt.value = {
      businessTitle: t('workflowLeave.businessTitle'),
      businessCode: data.applyCode
    };
    submitFormData.value.variables = taskVariables.value;
    submitFormData.value.bizExt = bizExt.value;
    const resp = await startWorkFlow(submitFormData.value);
    if (submitVerifyRef.value) {
      buttonLoading.value = false;
      submitVerifyRef.value.openDialog(resp.data.taskId);
    }
  } finally {
    buttonLoading.value = false;
  }
};
//审批记录
const handleApprovalRecord = () => {
  approvalRecordRef.value.init(form.value.id);
};
//提交回调
const submitCallback = async () => {
  await proxy.$tab.closePage(proxy.$route);
  proxy.$router.go(-1);
};
//审批
const approvalVerifyOpen = async () => {
  submitVerifyRef.value.openDialog(routeParams.value.taskId);
};

onMounted(() => {
  nextTick(async () => {
    routeParams.value = proxy.$route.query;
    reset();
    loading.value = false;
    if (routeParams.value.type === 'update' || routeParams.value.type === 'view' || routeParams.value.type === 'approval') {
      getInfo();
    }
  });
});
</script>
