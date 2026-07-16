<template>
  <div>
    <el-alert type="warning" :closable="false" show-icon class="mb-3" :title="t('rpmTerminate.alert')" />

    <el-alert
      v-if="projectStatus === 'TERMINATED'"
      type="info"
      :closable="false"
      show-icon
      class="mb-3"
      :title="t('rpmTerminate.restoreHint')"
    >
      <template #default>
        <el-button
          v-hasPermi="['rpm:terminate:approve']"
          type="primary"
          plain
          class="mt-2"
          :loading="restoreLoading"
          @click="openRestore"
        >
          {{ t('rpmTerminate.restoreInProgress') }}
        </el-button>
      </template>
    </el-alert>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          v-if="projectStatus !== 'TERMINATED'"
          v-hasPermi="['rpm:terminate:add']"
          type="warning"
          plain
          icon="Plus"
          @click="openSubmit"
          >{{ t('rpmTerminate.submitApply') }}</el-button
        >
      </el-col>
    </el-row>

    <el-table v-if="!isMobile" v-loading="loading" border :data="dataList">
      <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
      <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
      <el-table-column :label="t('rpmTerminate.applyReason')" prop="applyReason" min-width="200" show-overflow-tooltip />
      <el-table-column :label="t('rpmTerminate.terminateStatus')" prop="terminateStatus" width="110">
        <template #default="scope">
          <el-tag v-if="scope.row.terminateStatus === 'SUBMITTED'" type="warning">{{ t('rpmTerminate.statusSubmitted') }}</el-tag>
          <el-tag v-else-if="scope.row.terminateStatus === 'APPROVED'" type="success">{{ t('rpmTerminate.statusApproved') }}</el-tag>
          <el-tag v-else-if="scope.row.terminateStatus === 'REJECTED'" type="danger">{{ t('rpmTerminate.statusRejected') }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column :label="t('rpmTerminate.submitTime')" prop="submitTime" width="170" />
      <el-table-column :label="t('workflowTaskWait.actions')" width="120" fixed="right">
        <template #default="scope">
          <el-button
            v-if="scope.row.terminateStatus === 'SUBMITTED'"
            v-hasPermi="['rpm:terminate:approve']"
            link
            type="primary"
            @click="openApprove(scope.row)"
            >{{ t('workflowTaskWait.approve') }}</el-button
          >
        </template>
      </el-table-column>
    </el-table>

    <div v-else v-loading="loading" class="mobile-card-list">
      <MobileDataCard
        v-for="row in dataList"
        :key="row.terminateId"
        :title="row.projectName"
        :subtitle="row.projectNo"
        :fields="[
          { label: t('rpmTerminate.applyReason'), value: row.applyReason },
          { label: t('rpmTerminate.submitTime'), value: row.submitTime }
        ]"
      >
        <template #status>
          <el-tag v-if="row.terminateStatus === 'SUBMITTED'" type="warning" size="small">{{ t('rpmTerminate.statusSubmitted') }}</el-tag>
          <el-tag v-else-if="row.terminateStatus === 'APPROVED'" type="success" size="small">{{ t('rpmTerminate.statusApproved') }}</el-tag>
          <el-tag v-else-if="row.terminateStatus === 'REJECTED'" type="danger" size="small">{{ t('rpmTerminate.statusRejected') }}</el-tag>
        </template>
        <template #actions>
          <el-button
            v-if="row.terminateStatus === 'SUBMITTED'"
            v-hasPermi="['rpm:terminate:approve']"
            link
            type="primary"
            size="small"
            @click="openApprove(row)"
          >
            {{ t('workflowTaskWait.approve') }}
          </el-button>
        </template>
      </MobileDataCard>
      <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
    </div>

    <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />

    <el-dialog v-model="submitDialog.visible" :title="t('rpmTerminate.submitDialogTitle')" width="520px" append-to-body destroy-on-close>
      <el-form ref="submitRef" :model="submitForm" :rules="submitRules" label-width="110px">
        <el-form-item v-if="!projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select v-model="submitForm.projectId" filterable clearable style="width: 100%">
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmTerminate.applyReason')" prop="applyReason">
          <el-input v-model="submitForm.applyReason" type="textarea" :rows="4" maxlength="2000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="submitLoading" type="primary" @click="doSubmit">{{ t('workflowTaskWait.submit') }}</el-button>
        <el-button @click="submitDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approveDialog.visible" :title="t('rpmTerminate.approveDialogTitle')" width="480px" append-to-body destroy-on-close>
      <el-form label-width="100px">
        <el-form-item :label="t('rpmTerminate.conclusion')">
          <el-radio-group v-model="approveForm.approved">
            <el-radio :label="true">{{ t('rpmTerminate.pass') }}</el-radio>
            <el-radio :label="false">{{ t('rpmTerminate.reject') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('rpmTerminate.approveRemark')">
          <el-input v-model="approveForm.approveRemark" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="approveLoading" type="primary" @click="doApprove">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="approveDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="restoreDialog.visible" :title="t('rpmTerminate.restoreDialogTitle')" width="480px" append-to-body destroy-on-close>
      <el-form label-width="100px">
        <el-form-item :label="t('rpmTerminate.restoreRemark')">
          <el-input
            v-model="restoreForm.restoreRemark"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            :placeholder="t('rpmTerminate.restoreRemarkOptional')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="restoreLoading" type="primary" @click="doRestore">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="restoreDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { useI18n } from 'vue-i18n';
import { getProject, listProject } from '@/api/rpm/project';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  approveTerminate,
  listTerminate,
  restoreFromTerminate,
  submitTerminateRequest,
  TerminateForm,
  TerminateVO
} from '@/api/rpm/project/terminate';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const props = defineProps<{
  projectId?: string | number;
}>();

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<TerminateVO[]>([]);
const loading = ref(false);
const total = ref(0);
const submitLoading = ref(false);
const approveLoading = ref(false);
const restoreLoading = ref(false);
const projectStatus = ref<string | undefined>();

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10
});

const submitDialog = reactive({ visible: false });
const approveDialog = reactive({ visible: false });
const restoreDialog = reactive({ visible: false });
const submitRef = ref<ElFormInstance>();

const submitForm = reactive<TerminateForm>({
  projectId: undefined,
  applyReason: undefined
});

const submitRules = computed(() => ({
  projectId: [
    {
      validator: (_r: unknown, _v: unknown, cb: (e?: Error) => void) => {
        if (!props.projectId && (submitForm.projectId === undefined || submitForm.projectId === null || submitForm.projectId === '')) {
          cb(new Error(t('rpmCommon.validationProjectRequired')));
          return;
        }
        cb();
      },
      trigger: 'change'
    }
  ],
  applyReason: [{ required: true, message: t('rpmTerminate.validationApplyReason'), trigger: 'blur' }]
}));

const approveForm = reactive({
  terminateId: undefined as string | number | undefined,
  approved: true,
  approveRemark: undefined as string | undefined
});

const restoreForm = reactive({
  restoreRemark: undefined as string | undefined
});

const loadProjectStatus = async () => {
  if (props.projectId === undefined || props.projectId === null || props.projectId === '') {
    projectStatus.value = undefined;
    return;
  }
  const res = await getProject(props.projectId);
  projectStatus.value = res.data?.projectStatus;
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 200,
    projectStatusIn: 'IN_PROGRESS'
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const getList = async () => {
  loading.value = true;
  try {
    const params: Record<string, unknown> = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    };
    if (props.projectId != null && props.projectId !== '') {
      params.projectId = props.projectId;
    }
    const res = await listTerminate(params);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const openSubmit = () => {
  submitForm.projectId = props.projectId ?? undefined;
  submitForm.applyReason = undefined;
  submitDialog.visible = true;
  nextTick(() => submitRef.value?.clearValidate());
};

const doSubmit = () => {
  submitRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const pid = props.projectId ?? submitForm.projectId;
    if (pid === undefined || pid === null || pid === '') return;
    submitLoading.value = true;
    try {
      await submitTerminateRequest({ projectId: pid, applyReason: submitForm.applyReason });
      proxy?.$modal.msgSuccess(t('rpmTerminate.submitSuccess'));
      submitDialog.visible = false;
      await getList();
    } finally {
      submitLoading.value = false;
    }
  });
};

const openApprove = (row: TerminateVO) => {
  approveForm.terminateId = row.terminateId;
  approveForm.approved = true;
  approveForm.approveRemark = undefined;
  approveDialog.visible = true;
};

const doApprove = async () => {
  if (!approveForm.terminateId) return;
  approveLoading.value = true;
  try {
    await approveTerminate({
      terminateId: approveForm.terminateId,
      approved: approveForm.approved,
      approveRemark: approveForm.approveRemark
    });
    proxy?.$modal.msgSuccess(t('rpmTerminate.approveSuccess'));
    approveDialog.visible = false;
    await getList();
    await loadProjectStatus();
  } finally {
    approveLoading.value = false;
  }
};

const openRestore = () => {
  restoreForm.restoreRemark = undefined;
  restoreDialog.visible = true;
};

const doRestore = async () => {
  const pid = props.projectId;
  if (pid === undefined || pid === null || pid === '') return;
  restoreLoading.value = true;
  try {
    await restoreFromTerminate(pid, restoreForm.restoreRemark);
    proxy?.$modal.msgSuccess(t('rpmTerminate.restoreSuccess'));
    restoreDialog.visible = false;
    await loadProjectStatus();
    await getList();
  } finally {
    restoreLoading.value = false;
  }
};

watch(
  () => props.projectId,
  () => {
    queryParams.pageNum = 1;
    getList();
    loadProjectStatus();
  }
);

onMounted(async () => {
  await loadProjectOptions();
  await loadProjectStatus();
  await getList();
});

defineExpose({ openSubmit, refresh: getList });
</script>
