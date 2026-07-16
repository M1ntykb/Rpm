<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmAcceptance.title') }}</span>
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

      <el-alert
        v-if="!queryParams.projectId"
        type="info"
        :closable="false"
        show-icon
        class="mb-3"
        :title="t('rpmAcceptance.portfolioOverviewHint')"
      />
      <el-alert type="info" :closable="false" show-icon class="mb-3" :title="t('rpmAcceptance.alert')" />

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:acceptance:add']" type="primary" plain icon="Plus" @click="openSubmit">{{
            t('rpmAcceptance.submitApply')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList">
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmAcceptance.applyReason')" prop="applyReason" min-width="200" show-overflow-tooltip />
        <el-table-column :label="t('rpmAcceptance.acceptanceStatus')" prop="acceptanceStatus" width="110">
          <template #default="scope">
            <el-tag v-if="scope.row.acceptanceStatus === 'SUBMITTED'" type="warning">{{ t('rpmAcceptance.statusSubmitted') }}</el-tag>
            <el-tag v-else-if="scope.row.acceptanceStatus === 'APPROVED'" type="success">{{ t('rpmAcceptance.statusApproved') }}</el-tag>
            <el-tag v-else-if="scope.row.acceptanceStatus === 'REJECTED'" type="danger">{{ t('rpmAcceptance.statusRejected') }}</el-tag>
            <span v-else>{{ scope.row.acceptanceStatus }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmAcceptance.submitTime')" prop="submitTime" width="170" />
        <el-table-column :label="t('rpmAcceptance.actions')" width="160" fixed="right">
          <template #default="scope">
            <el-button
              v-if="scope.row.acceptanceStatus === 'SUBMITTED'"
              v-hasPermi="['rpm:acceptance:approve']"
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
          :key="row.acceptanceId"
          :title="row.projectName"
          :subtitle="row.projectNo"
          :fields="[
            { label: t('rpmAcceptance.applyReason'), value: row.applyReason },
            { label: t('rpmAcceptance.submitTime'), value: row.submitTime }
          ]"
        >
          <template #status>
            <el-tag v-if="row.acceptanceStatus === 'SUBMITTED'" type="warning" size="small">{{ t('rpmAcceptance.statusSubmitted') }}</el-tag>
            <el-tag v-else-if="row.acceptanceStatus === 'APPROVED'" type="success" size="small">{{ t('rpmAcceptance.statusApproved') }}</el-tag>
            <el-tag v-else-if="row.acceptanceStatus === 'REJECTED'" type="danger" size="small">{{ t('rpmAcceptance.statusRejected') }}</el-tag>
            <span v-else>{{ row.acceptanceStatus }}</span>
          </template>
          <template #actions>
            <el-button
              v-if="row.acceptanceStatus === 'SUBMITTED'"
              v-hasPermi="['rpm:acceptance:approve']"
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

    <el-dialog v-model="submitDialog.visible" :title="t('rpmAcceptance.submitDialogTitle')" width="520px" append-to-body destroy-on-close>
      <el-form ref="submitRef" :model="submitForm" :rules="submitRules" label-width="110px">
        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select
            v-model="submitForm.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.validationProjectRequired')"
            style="width: 100%"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmAcceptance.applyReason')" prop="applyReason">
          <el-input v-model="submitForm.applyReason" type="textarea" :rows="4" maxlength="2000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="submitLoading" type="primary" @click="doSubmit">{{ t('workflowTaskWait.submit') }}</el-button>
        <el-button @click="submitDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approveDialog.visible" :title="t('rpmAcceptance.approveDialogTitle')" width="480px" append-to-body destroy-on-close>
      <el-form label-width="100px">
        <el-form-item :label="t('rpmAcceptance.conclusion')">
          <el-radio-group v-model="approveForm.approved">
            <el-radio :label="true">{{ t('rpmAcceptance.pass') }}</el-radio>
            <el-radio :label="false">{{ t('rpmAcceptance.reject') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('rpmAcceptance.approveRemark')">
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

<script setup name="RpmProjectAcceptance" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  approveAcceptance,
  AcceptanceForm,
  AcceptanceVO,
  listAcceptance,
  submitAcceptance
} from '@/api/rpm/project/acceptance';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<AcceptanceVO[]>([]);
const loading = ref(false);
const total = ref(0);
const submitLoading = ref(false);
const approveLoading = ref(false);
const submitRef = ref<ElFormInstance>();
const PROJECT_OPTION_PAGE_SIZE = 200;
const PROJECT_OPTION_MAX_PAGES = 50;

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const submitDialog = reactive({ visible: false });
const approveDialog = reactive({ visible: false });

const submitForm = reactive<AcceptanceForm>({
  projectId: undefined,
  applyReason: undefined
});

const submitRules = computed(() => ({
  projectId: [
    {
      validator: (_r: unknown, _v: unknown, cb: (e?: Error) => void) => {
        if (!queryParams.projectId && (submitForm.projectId === undefined || submitForm.projectId === null || submitForm.projectId === '')) {
          cb(new Error(t('rpmCommon.validationProjectRequired')));
          return;
        }
        cb();
      },
      trigger: 'change'
    }
  ],
  applyReason: [{ required: true, message: t('rpmAcceptance.validationApplyReason'), trigger: 'blur' }]
}));

const approveForm = reactive({
  acceptanceId: undefined as string | number | undefined,
  approved: true,
  approveRemark: undefined as string | undefined
});

const loadProjectOptions = async () => {
  const options: { label: string; value: string | number }[] = [];
  for (let pageNum = 1; pageNum <= PROJECT_OPTION_MAX_PAGES; pageNum++) {
    const res = await listProject({
      pageNum,
      pageSize: PROJECT_OPTION_PAGE_SIZE,
      applyStatusNe: '0',
      projectStatusIn: 'IN_PROGRESS'
    } as ProjectQuery);
    const rows = res.rows || [];
    options.push(
      ...rows.map((p: ProjectVO) => ({
        label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
        value: p.projectId as string | number
      }))
    );
    if (rows.length < PROJECT_OPTION_PAGE_SIZE) {
      break;
    }
  }
  projectOptions.value = options;
};

const getList = async () => {
  loading.value = true;
  try {
    const params: Record<string, unknown> = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      params.projectId = queryParams.projectId;
    }
    const res = await listAcceptance(params);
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
  submitForm.applyReason = undefined;
  submitDialog.visible = true;
  nextTick(() => submitRef.value?.resetFields());
};

const doSubmit = () => {
  submitRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const pid = queryParams.projectId ?? submitForm.projectId;
    if (pid === undefined || pid === null || pid === '') return;
    submitLoading.value = true;
    try {
      submitForm.projectId = pid;
      await submitAcceptance(submitForm);
      proxy?.$modal.msgSuccess(t('rpmAcceptance.submitSuccess'));
      submitDialog.visible = false;
      await getList();
    } finally {
      submitLoading.value = false;
    }
  });
};

const openApprove = (row: AcceptanceVO) => {
  approveForm.acceptanceId = row.acceptanceId;
  approveForm.approved = true;
  approveForm.approveRemark = undefined;
  approveDialog.visible = true;
};

const doApprove = async () => {
  if (!approveForm.acceptanceId) return;
  approveLoading.value = true;
  try {
    await approveAcceptance({
      acceptanceId: approveForm.acceptanceId,
      approved: approveForm.approved,
      approveRemark: approveForm.approveRemark
    });
    proxy?.$modal.msgSuccess(t('rpmAcceptance.approveSuccess'));
    approveDialog.visible = false;
    await getList();
  } finally {
    approveLoading.value = false;
  }
};

onMounted(async () => {
  await loadProjectOptions();
  const q = route.query.projectId;
  if (q) {
    const id = Array.isArray(q) ? q[0] : q;
    if (id != null && String(id) !== '') {
      queryParams.projectId = id as string | number;
    }
  }
  await getList();
});
</script>
