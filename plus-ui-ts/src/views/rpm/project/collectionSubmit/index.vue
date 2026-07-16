<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmCollectionSubmit.title') }}</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.filterProjectOptional')"
            style="width: 360px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <el-alert type="info" :closable="false" show-icon class="mb-3" :title="t('rpmCollectionSubmit.alert')" />

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:collectionSubmit:add']" type="primary" plain icon="Plus" @click="openSubmit">{{
            t('rpmCollectionSubmit.submitApply')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList">
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmChangeRequest.changeTitle')" prop="changeTitle" min-width="200" show-overflow-tooltip />
        <el-table-column :label="t('rpmCollectionSubmit.summary')" prop="changeContent" min-width="220" show-overflow-tooltip />
        <el-table-column :label="t('rpmChangeRequest.requestStatus')" prop="changeStatus" width="110">
          <template #default="scope">
            <el-tag v-if="scope.row.changeStatus === 'APPROVING'" type="warning">{{ t('rpmChangeRequest.statusApproving') }}</el-tag>
            <el-tag v-else-if="scope.row.changeStatus === 'APPROVED'" type="success">{{ t('rpmChangeRequest.statusApproved') }}</el-tag>
            <el-tag v-else-if="scope.row.changeStatus === 'REJECTED'" type="danger">{{ t('rpmChangeRequest.statusRejected') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmChangeRequest.submitTime')" prop="applyTime" width="170" />
        <el-table-column :label="t('workflowTaskWait.actions')" width="120" fixed="right">
          <template #default="scope">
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

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.changeId"
          :title="row.changeTitle || row.projectName"
          :subtitle="row.projectNo"
          :fields="[
            { label: t('projectManage.tableColumns.projectName'), value: row.projectName },
            { label: t('rpmCollectionSubmit.summary'), value: row.changeContent },
            { label: t('rpmChangeRequest.submitTime'), value: row.applyTime }
          ]"
        >
          <template #status>
            <el-tag v-if="row.changeStatus === 'APPROVING'" type="warning" size="small">{{ t('rpmChangeRequest.statusApproving') }}</el-tag>
            <el-tag v-else-if="row.changeStatus === 'APPROVED'" type="success" size="small">{{ t('rpmChangeRequest.statusApproved') }}</el-tag>
            <el-tag v-else-if="row.changeStatus === 'REJECTED'" type="danger" size="small">{{ t('rpmChangeRequest.statusRejected') }}</el-tag>
          </template>
          <template #actions>
            <el-button
              v-if="row.changeStatus === 'APPROVING'"
              v-hasPermi="['rpm:changeReq:approve']"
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
    </el-card>

    <el-dialog v-model="submitDialog.visible" :title="t('rpmCollectionSubmit.submitDialogTitle')" width="520px" append-to-body destroy-on-close>
      <el-form ref="submitRef" :model="submitForm" :rules="submitRules" label-width="110px">
        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select v-model="submitForm.projectId" filterable clearable style="width: 100%">
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmCollectionSubmit.collectionType')" prop="collectionType">
          <el-select v-model="submitForm.collectionType" style="width: 100%">
            <el-option :label="t('rpmCollectionSubmit.typeBudget')" value="BUDGET" />
            <el-option :label="t('rpmCollectionSubmit.typeAchievement')" value="ACHIEVEMENT" />
            <el-option :label="t('rpmCollectionSubmit.typeBoth')" value="BOTH" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmCollectionSubmit.applyReason')" prop="applyReason">
          <el-input v-model="submitForm.applyReason" type="textarea" :rows="3" maxlength="2000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="submitLoading" type="primary" @click="doSubmit">{{ t('workflowTaskWait.submit') }}</el-button>
        <el-button @click="submitDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approveDialog.visible" :title="t('rpmCollectionSubmit.approveDialogTitle')" width="480px" append-to-body destroy-on-close>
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
  </div>
</template>

<script setup name="RpmCollectionSubmit" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  approveProjectChangeRequest,
  listProjectChangeRequest,
  ProjectChangeRequestVO
} from '@/api/rpm/project/changeRequest';
import { CollectionSubmitForm, submitCollectionSubmit } from '@/api/rpm/project/collectionSubmit';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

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

const submitForm = reactive<CollectionSubmitForm>({
  projectId: undefined,
  collectionType: 'BOTH',
  applyReason: undefined
});

const submitRules = computed(() => ({
  collectionType: [{ required: true, message: t('rpmCollectionSubmit.validationType'), trigger: 'change' }]
}));

const approveForm = reactive({
  changeId: undefined as string | number | undefined,
  approved: true,
  approveRemark: undefined as string | undefined
});

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 200,
    applyStatusNe: '0',
    projectStatusIn: 'IN_PROGRESS,COMPLETED,CLOSED,ARCHIVED,SUSPENDED,PENDING_ACCEPTANCE'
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
      pageSize: queryParams.pageSize,
      changeKind: 'COLLECTION_SUBMIT'
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      params.projectId = queryParams.projectId;
    }
    const res = await listProjectChangeRequest(params);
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
  submitForm.projectId = queryParams.projectId ?? undefined;
  submitForm.collectionType = 'BOTH';
  submitForm.applyReason = undefined;
  submitDialog.visible = true;
};

const doSubmit = () => {
  submitRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const pid = queryParams.projectId ?? submitForm.projectId;
    if (pid === undefined || pid === null || pid === '') return;
    submitLoading.value = true;
    try {
      await submitCollectionSubmit({ ...submitForm, projectId: pid });
      proxy?.$modal.msgSuccess(t('rpmCollectionSubmit.submitSuccess'));
      submitDialog.visible = false;
      await getList();
    } finally {
      submitLoading.value = false;
    }
  });
};

const openApprove = (row: ProjectChangeRequestVO) => {
  approveForm.changeId = row.changeId;
  approveForm.approved = true;
  approveForm.approveRemark = undefined;
  approveDialog.visible = true;
};

const doApprove = async () => {
  if (!approveForm.changeId) return;
  approveLoading.value = true;
  try {
    await approveProjectChangeRequest({
      changeId: approveForm.changeId,
      approved: approveForm.approved,
      approveRemark: approveForm.approveRemark
    });
    proxy?.$modal.msgSuccess(t('rpmCollectionSubmit.approveSuccess'));
    approveDialog.visible = false;
    await getList();
  } finally {
    approveLoading.value = false;
  }
};

onMounted(async () => {
  await loadProjectOptions();
  const q = route.query.projectId;
  const id = Array.isArray(q) ? q[0] : q;
  if (id != null && String(id) !== '') {
    const matched = projectOptions.value.find((opt) => String(opt.value) === String(id));
    queryParams.projectId = matched ? matched.value : id;
  }
  await getList();
});
</script>
