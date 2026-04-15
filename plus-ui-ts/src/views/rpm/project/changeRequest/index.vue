<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmChangeRequest.title') }}</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            :placeholder="t('rpmChangeRequest.projectPlaceholder')"
            style="width: 360px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <el-alert type="info" :closable="false" show-icon class="mb-3" :title="t('rpmChangeRequest.alert')" />

      <el-row v-if="queryParams.projectId" :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:changeReq:add']" type="primary" plain icon="Plus" @click="openSubmit">{{
            t('rpmChangeRequest.submitApply')
          }}</el-button>
        </el-col>
      </el-row>

      <el-empty v-if="!queryParams.projectId" :description="t('rpmProjectFile.emptySelectProject')" />
      <template v-else>
        <el-table v-loading="loading" border :data="dataList">
          <el-table-column :label="t('rpmChangeRequest.changeTitle')" prop="changeTitle" min-width="220" show-overflow-tooltip />
          <el-table-column :label="t('rpmChangeRequest.applyReason')" prop="changeContent" min-width="180" show-overflow-tooltip />
          <el-table-column :label="t('rpmChangeRequest.requestStatus')" prop="changeStatus" width="110">
            <template #default="scope">
              <el-tag v-if="scope.row.changeStatus === 'APPROVING'" type="warning">{{ t('rpmChangeRequest.statusApproving') }}</el-tag>
              <el-tag v-else-if="scope.row.changeStatus === 'APPROVED'" type="success">{{ t('rpmChangeRequest.statusApproved') }}</el-tag>
              <el-tag v-else-if="scope.row.changeStatus === 'REJECTED'" type="danger">{{ t('rpmChangeRequest.statusRejected') }}</el-tag>
              <span v-else>{{ scope.row.changeStatus }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmChangeRequest.submitTime')" prop="applyTime" width="170" />
          <el-table-column :label="t('workflowTaskWait.actions')" width="200" fixed="right">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:changeReq:query']" link type="primary" @click="openDetail(scope.row)">{{
                t('rpmApproval.table.detail')
              }}</el-button>
              <el-button
                v-if="scope.row.changeStatus === 'APPROVING'"
                v-hasPermi="['rpm:changeReq:approve']"
                link
                type="primary"
                @click="openApprove(scope.row)"
                >{{ t('workflowTaskWait.approve') }}</el-button
              >
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
    </el-card>

    <el-dialog v-model="submitDialog.visible" :title="t('rpmChangeRequest.submitDialogTitle')" width="680px" append-to-body destroy-on-close>
      <el-form ref="submitRef" :model="submitForm" :rules="submitRules" label-width="130px">
        <el-form-item :label="t('rpmChangeRequest.applyReason')" prop="changeContent">
          <el-input v-model="submitForm.changeContent" type="textarea" :rows="3" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('rpmChangeRequest.targetLeaderUserId')">
          <el-input-number v-model="submitForm.targetLeaderUserId" :min="1" controls-position="right" style="width: 220px" />
        </el-form-item>
        <el-form-item :label="t('rpmChangeRequest.targetUndertakingDeptId')">
          <el-input-number v-model="submitForm.targetUndertakingDeptId" :min="1" controls-position="right" style="width: 220px" />
        </el-form-item>
        <el-form-item :label="t('rpmChangeRequest.targetPlanEndDate')">
          <el-date-picker v-model="submitForm.targetPlanEndDate" type="date" value-format="YYYY-MM-DD" style="width: 220px" />
        </el-form-item>
        <el-form-item :label="t('rpmChangeRequest.targetTotalBudgetAmount')">
          <el-input-number v-model="submitForm.targetTotalBudgetAmount" :min="0" :precision="2" controls-position="right" style="width: 220px" />
        </el-form-item>
        <el-form-item :label="t('rpmChangeRequest.targetProgressPlan')">
          <el-input v-model="submitForm.targetProgressPlan" type="textarea" :rows="3" maxlength="4000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="submitLoading" type="primary" @click="doSubmit">{{ t('workflowTaskWait.submit') }}</el-button>
        <el-button @click="submitDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approveDialog.visible" :title="t('rpmChangeRequest.approveDialogTitle')" width="480px" append-to-body destroy-on-close>
      <el-form label-width="100px">
        <el-form-item :label="t('rpmStatusRequest.conclusion')">
          <el-radio-group v-model="approveForm.approved">
            <el-radio :label="true">{{ t('rpmStatusRequest.pass') }}</el-radio>
            <el-radio :label="false">{{ t('rpmStatusRequest.reject') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('rpmStatusRequest.approveRemark')">
          <el-input v-model="approveForm.approveRemark" type="textarea" :rows="3" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="approveLoading" type="primary" @click="doApprove">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="approveDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailDialog.visible" :title="t('rpmChangeRequest.detailDialogTitle')" width="760px" append-to-body destroy-on-close>
      <el-descriptions v-if="detailRow" :column="1" border size="small">
        <el-descriptions-item :label="t('rpmChangeRequest.changeTitle')">{{
          detailRow.changeTitle || t('rpmWorkflowHandle.empty')
        }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmChangeRequest.applyReason')">{{
          detailRow.changeContent || t('rpmWorkflowHandle.empty')
        }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmChangeRequest.beforeSnapshot')">
          <pre class="snapshot-pre">{{ detailRow.beforeSnapshot || t('rpmWorkflowHandle.empty') }}</pre>
        </el-descriptions-item>
        <el-descriptions-item :label="t('rpmChangeRequest.afterSnapshot')">
          <pre class="snapshot-pre">{{ detailRow.afterSnapshot || t('rpmWorkflowHandle.empty') }}</pre>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailDialog.visible = false">{{ t('rpmChangeRequest.close') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectChangeRequest" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  approveProjectChangeRequest,
  getProjectChangeRequest,
  listProjectChangeRequest,
  ProjectChangeApproveForm,
  ProjectChangeRequestForm,
  ProjectChangeRequestVO,
  submitProjectChangeRequest
} from '@/api/rpm/project/changeRequest';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<ProjectChangeRequestVO[]>([]);
const loading = ref(false);
const total = ref(0);
const submitLoading = ref(false);
const approveLoading = ref(false);
const submitRef = ref<ElFormInstance>();

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const submitDialog = reactive({ visible: false });
const approveDialog = reactive({ visible: false });
const detailDialog = reactive({ visible: false });
const detailRow = ref<ProjectChangeRequestVO>();

const submitForm = reactive<ProjectChangeRequestForm>({
  projectId: undefined,
  changeContent: undefined,
  targetLeaderUserId: undefined,
  targetUndertakingDeptId: undefined,
  targetPlanEndDate: undefined,
  targetTotalBudgetAmount: undefined,
  targetProgressPlan: undefined
});

const submitRules = computed(() => ({
  changeContent: [{ required: true, message: t('rpmStatusRequest.validationApplyReason'), trigger: 'blur' }]
}));

const approveForm = reactive({
  changeId: undefined as string | number | undefined,
  approved: true,
  approveRemark: undefined
});

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 200,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const getList = async () => {
  if (!queryParams.projectId) return;
  loading.value = true;
  try {
    const res = await listProjectChangeRequest({
      projectId: queryParams.projectId,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    });
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  getList();
};

const openSubmit = () => {
  submitForm.projectId = queryParams.projectId;
  submitForm.changeContent = undefined;
  submitForm.targetLeaderUserId = undefined;
  submitForm.targetUndertakingDeptId = undefined;
  submitForm.targetPlanEndDate = undefined;
  submitForm.targetTotalBudgetAmount = undefined;
  submitForm.targetProgressPlan = undefined;
  submitDialog.visible = true;
  nextTick(() => submitRef.value?.resetFields());
};

const doSubmit = () => {
  submitRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId) return;
    submitLoading.value = true;
    try {
      submitForm.projectId = queryParams.projectId;
      await submitProjectChangeRequest(submitForm);
      proxy?.$modal.msgSuccess(t('rpmStatusRequest.submitSuccess'));
      submitDialog.visible = false;
      await getList();
    } finally {
      submitLoading.value = false;
    }
  });
};

const openApprove = (row: ProjectChangeRequestVO) => {
  approveForm.changeId = row.changeId!;
  approveForm.approved = true;
  approveForm.approveRemark = undefined;
  approveDialog.visible = true;
};

const doApprove = async () => {
  if (!approveForm.changeId) return;
  approveLoading.value = true;
  try {
    await approveProjectChangeRequest({
      changeId: approveForm.changeId as string | number,
      approved: approveForm.approved,
      approveRemark: approveForm.approveRemark
    });
    proxy?.$modal.msgSuccess(t('rpmStatusRequest.approveSuccess'));
    approveDialog.visible = false;
    await getList();
  } finally {
    approveLoading.value = false;
  }
};

const openDetail = async (row: ProjectChangeRequestVO) => {
  const res = await getProjectChangeRequest(row.changeId!);
  detailRow.value = res.data;
  detailDialog.visible = true;
};

onMounted(loadProjectOptions);
</script>

<style scoped>
.snapshot-pre {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
