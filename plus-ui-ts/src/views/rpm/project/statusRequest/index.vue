<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmStatusRequest.hubTitle') }}</span>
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

      <el-tabs v-model="activeTab" class="mb-3">
        <el-tab-pane :label="t('rpmStatusRequest.tabStatusChange')" name="status" />
        <el-tab-pane :label="t('rpmStatusRequest.tabTerminate')" name="terminate" />
      </el-tabs>

      <template v-if="activeTab === 'status'">
        <el-alert
          v-if="!queryParams.projectId"
          type="info"
          :closable="false"
          show-icon
          class="mb-3"
          :title="t('rpmStatusRequest.portfolioOverviewHint')"
        />
        <el-alert type="info" :closable="false" show-icon class="mb-3" :title="t('rpmStatusRequest.alert')" />

        <div v-if="!queryParams.projectId" class="mb-3 flex flex-wrap gap-2">
          <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{ t('rpmStatusRequest.goProjectManage') }}</el-button>
          <el-button v-hasPermi="['rpm:processRecord:query']" type="primary" plain @click="goProcessTrace">{{ t('rpmStatusRequest.goProcessTrace') }}</el-button>
        </div>

        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:statusReq:add']" type="primary" plain icon="Plus" @click="openSubmit">{{
              t('rpmStatusRequest.submitApply')
            }}</el-button>
          </el-col>
        </el-row>

        <el-table v-if="!isMobile" v-loading="loading" border :data="dataList">
          <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
          <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
          <el-table-column :label="t('rpmStatusRequest.targetStatus')" prop="toProjectStatus" width="120">
            <template #default="scope">
              <dict-tag :options="rpm_project_status" :value="scope.row.toProjectStatus" />
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmStatusRequest.fromStatus')" prop="fromProjectStatus" width="120">
            <template #default="scope">
              <dict-tag :options="rpm_project_status" :value="scope.row.fromProjectStatus" />
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmStatusRequest.applyReason')" prop="applyReason" min-width="200" show-overflow-tooltip />
          <el-table-column :label="t('rpmStatusRequest.requestStatus')" prop="requestStatus" width="110">
            <template #default="scope">
              <el-tag v-if="scope.row.requestStatus === 'SUBMITTED'" type="warning">{{ t('rpmStatusRequest.statusSubmitted') }}</el-tag>
              <el-tag v-else-if="scope.row.requestStatus === 'APPROVED'" type="success">{{ t('rpmStatusRequest.statusApproved') }}</el-tag>
              <el-tag v-else-if="scope.row.requestStatus === 'REJECTED'" type="danger">{{ t('rpmStatusRequest.statusRejected') }}</el-tag>
              <span v-else>{{ scope.row.requestStatus }}</span>
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmStatusRequest.submitTime')" prop="submitTime" width="170" />
          <el-table-column :label="t('rpmStatusRequest.actions')" width="160" fixed="right">
            <template #default="scope">
              <el-button
                v-if="scope.row.requestStatus === 'SUBMITTED'"
                v-hasPermi="['rpm:statusReq:approve']"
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
            :key="row.requestId"
            :title="row.projectName"
            :subtitle="row.projectNo"
            :fields="[
              { label: t('rpmStatusRequest.targetStatus'), value: dictLabel(rpm_project_status, row.toProjectStatus) },
              { label: t('rpmStatusRequest.fromStatus'), value: dictLabel(rpm_project_status, row.fromProjectStatus) },
              { label: t('rpmStatusRequest.applyReason'), value: row.applyReason },
              { label: t('rpmStatusRequest.submitTime'), value: row.submitTime }
            ]"
          >
            <template #status>
              <el-tag v-if="row.requestStatus === 'SUBMITTED'" type="warning" size="small">{{ t('rpmStatusRequest.statusSubmitted') }}</el-tag>
              <el-tag v-else-if="row.requestStatus === 'APPROVED'" type="success" size="small">{{ t('rpmStatusRequest.statusApproved') }}</el-tag>
              <el-tag v-else-if="row.requestStatus === 'REJECTED'" type="danger" size="small">{{ t('rpmStatusRequest.statusRejected') }}</el-tag>
              <span v-else>{{ row.requestStatus }}</span>
            </template>
            <template #actions>
              <el-button
                v-if="row.requestStatus === 'SUBMITTED'"
                v-hasPermi="['rpm:statusReq:approve']"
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
      </template>

      <ProjectTerminatePanel v-else :project-id="queryParams.projectId" />
    </el-card>

    <el-dialog v-model="submitDialog.visible" :title="t('rpmStatusRequest.submitDialogTitle')" width="520px" append-to-body destroy-on-close>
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
        <el-form-item :label="t('rpmStatusRequest.targetStatus')" prop="toProjectStatus">
          <el-select v-model="submitForm.toProjectStatus" :placeholder="t('rpmStatusRequest.targetStatusPlaceholder')" style="width: 100%">
            <el-option v-for="d in targetProjectStatusOptions" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmStatusRequest.applyReason')" prop="applyReason">
          <el-input v-model="submitForm.applyReason" type="textarea" :rows="4" maxlength="2000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="submitLoading" type="primary" @click="doSubmit">{{ t('workflowTaskWait.submit') }}</el-button>
        <el-button @click="submitDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="approveDialog.visible" :title="t('rpmStatusRequest.approveDialogTitle')" width="480px" append-to-body destroy-on-close>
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

<script setup name="RpmProjectStatusRequest" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import {
  RPM_PROJECT_STATUS_FORBIDDEN_STATUS_REQUEST_TARGET,
  RPM_PROJECT_STATUS_STATUS_REQUEST_DROPDOWN
} from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { approveStatusRequest, listStatusRequest, StatusRequestForm, StatusRequestVO, submitStatusRequest } from '@/api/rpm/project/statusRequest';
import ProjectTerminatePanel from '@/views/rpm/project/components/ProjectTerminatePanel.vue';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();
const router = useRouter();
const { rpm_project_status } = toRefs<any>(proxy?.useDict('rpm_project_status') ?? { rpm_project_status: [] });

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const dictLabel = (options: Array<{ label: string; value: string | number }> | undefined, value?: string | number | null) => {
  if (value === undefined || value === null || value === '') return undefined;
  const hit = (options || []).find((d) => String(d.value) === String(value));
  return hit?.label ?? String(value);
};

const activeTab = ref('status');

const forbiddenTargetSet = new Set<string>(RPM_PROJECT_STATUS_FORBIDDEN_STATUS_REQUEST_TARGET);

const targetProjectStatusOptions = computed(() => {
  const opts = (rpm_project_status.value || []) as { label: string; value: string }[];
  return opts.filter((d) => d.value && !forbiddenTargetSet.has(String(d.value)));
});

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<StatusRequestVO[]>([]);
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

const submitForm = reactive<StatusRequestForm>({
  projectId: undefined,
  toProjectStatus: undefined,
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
  toProjectStatus: [{ required: true, message: t('rpmStatusRequest.validationTargetStatus'), trigger: 'change' }],
  applyReason: [{ required: true, message: t('rpmStatusRequest.validationApplyReason'), trigger: 'blur' }]
}));

const approveForm = reactive({
  requestId: undefined as string | number | undefined,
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
      projectStatusIn: RPM_PROJECT_STATUS_STATUS_REQUEST_DROPDOWN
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
    const res = await listStatusRequest(params);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  if (activeTab.value === 'status') {
    getList();
  }
};

const goProjectManage = () => {
  router.push({ path: '/rpm/projectManage' });
};

const goProcessTrace = () => {
  const query: Record<string, string> = {};
  const pid = queryParams.projectId;
  if (pid !== undefined && pid !== null && pid !== '') {
    query.projectId = String(pid);
  }
  router.push({ path: '/rpm/processTrace', query });
};

const openSubmit = () => {
  submitForm.projectId = queryParams.projectId ?? undefined;
  submitForm.toProjectStatus = undefined;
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
      await submitStatusRequest(submitForm);
      proxy?.$modal.msgSuccess(t('rpmStatusRequest.submitSuccess'));
      submitDialog.visible = false;
      await getList();
    } finally {
      submitLoading.value = false;
    }
  });
};

const openApprove = (row: StatusRequestVO) => {
  approveForm.requestId = row.requestId;
  approveForm.approved = true;
  approveForm.approveRemark = undefined;
  approveDialog.visible = true;
};

const doApprove = async () => {
  if (!approveForm.requestId) return;
  approveLoading.value = true;
  try {
    await approveStatusRequest({
      requestId: approveForm.requestId,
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

watch(
  () => route.query.tab,
  (tab) => {
    if (tab === 'terminate') {
      activeTab.value = 'terminate';
    }
  },
  { immediate: true }
);

onMounted(async () => {
  await loadProjectOptions();
  const q = route.query.projectId;
  if (q) {
    const id = Array.isArray(q) ? q[0] : q;
    if (id != null && String(id) !== '') {
      queryParams.projectId = id as string | number;
    }
  }
  if (activeTab.value === 'status') {
    await getList();
  }
});
</script>
