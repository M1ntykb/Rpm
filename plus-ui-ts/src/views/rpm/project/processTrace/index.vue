<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmProcessTrace.title') }}</span>
          <el-select
            v-model="projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.filterProjectOptional')"
            style="width: 420px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <el-select
            v-model="traceType"
            clearable
            :placeholder="t('rpmProcessTrace.traceTypeFilter')"
            style="width: 200px"
            @change="loadTrace"
          >
            <el-option :label="t('rpmProcessTrace.traceTypeAll')" value="" />
            <el-option v-for="opt in traceTypeOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <el-button icon="Refresh" @click="loadTrace">{{ t('rpmProcessTrace.refresh') }}</el-button>
          <el-button
            v-hasPermi="['rpm:processRecord:edit']"
            type="primary"
            plain
            icon="Download"
            :disabled="!projectId"
            @click="exportTrace"
          >
            {{ t('rpmProcessTrace.exportExcel') }}
          </el-button>
          <template v-if="projectId && flowInstanceOptions.length">
            <el-select
              v-model="selectedFlowInstanceId"
              :placeholder="t('rpmProcessTrace.flowInstancePlaceholder')"
              style="width: 280px"
            >
              <el-option
                v-for="opt in flowInstanceOptions"
                :key="opt.value"
                :label="opt.label"
                :value="opt.value"
              />
            </el-select>
            <el-button type="primary" plain :disabled="!selectedFlowInstanceId" @click="openFlowChart(selectedFlowInstanceId!)">
              {{ t('rpmProcessTrace.viewFlowChart') }}
            </el-button>
          </template>
        </div>
      </template>

      <el-alert type="info" :closable="false" show-icon class="mb-3" :title="t('rpmProcessTrace.subtitle')" />
      <el-alert v-if="!projectId" type="info" :closable="false" show-icon class="mb-3" :title="t('rpmProcessTrace.portfolioAlert')" />
      <el-alert type="warning" :closable="false" show-icon class="mb-3" :title="t('rpmProcessTrace.readOnlyHint')" />

      <div v-if="!projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{ t('rpmProcessTrace.goProjectManage') }}</el-button>
        <el-button v-hasPermi="['rpm:projectFile:list']" type="primary" plain @click="goProjectFile">{{ t('rpmProcessTrace.goProjectFile') }}</el-button>
      </div>

      <div v-loading="loading">
        <el-timeline v-if="traceList.length">
          <el-timeline-item
            v-for="row in traceList"
            :key="traceRowKey(row)"
            :timestamp="row.occurTime || '-'"
            placement="top"
          >
            <el-card shadow="never" class="trace-card">
              <div v-if="!projectId && (row.projectNo || row.projectName)" class="text-xs text-gray-500 mb-1">
                {{ t('rpmProcessTrace.projectLabel') }}：{{ row.projectNo || '' }} {{ row.projectName || '' }}
              </div>
              <div class="flex flex-wrap items-center gap-2 mb-1">
                <el-tag v-if="row.traceType === 'STATUS_LOG'" type="info" size="small">{{ t('rpmProcessTrace.statusLog') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'APPROVAL'" type="warning" size="small">{{ t('rpmProcessTrace.approvalTrace') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'WORKFLOW_TASK'" type="success" size="small">{{ t('rpmProcessTrace.workflowTask') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'PERIOD_RECORD'" type="primary" size="small">{{ t('rpmProcessTrace.periodRecord') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'PROJECT_FILE'" size="small">{{ t('rpmProcessTrace.projectFile') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'ACHIEVEMENT'" type="success" size="small">{{ t('rpmProcessTrace.achievement') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'BUDGET_EXEC'" type="warning" size="small">{{ t('rpmProcessTrace.budgetExec') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'MILESTONE'" type="primary" size="small">{{ t('rpmProcessTrace.milestone') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'STATUS_REQUEST'" type="warning" size="small">{{ t('rpmProcessTrace.statusRequest') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'CHANGE_REQUEST'" type="warning" size="small">{{ t('rpmProcessTrace.changeRequest') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'TERMINATE_REQUEST'" type="danger" size="small">{{ t('rpmProcessTrace.terminateRequest') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'ACCEPTANCE_REVIEW'" type="success" size="small">{{ t('rpmProcessTrace.acceptanceReview') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'BUDGET_REVISION'" type="warning" size="small">{{ t('rpmProcessTrace.budgetRevision') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'ARCHIVE'" type="info" size="small">{{ t('rpmProcessTrace.archive') }}</el-tag>
                <el-tag v-else size="small">{{ row.traceType || '-' }}</el-tag>
                <span class="font-medium">{{ row.title || '-' }}</span>
              </div>
              <div v-if="row.summary" class="text-sm text-gray-600 whitespace-pre-wrap">{{ row.summary }}</div>
              <div v-if="row.operatorNickName" class="text-xs text-gray-500 mt-2">
                {{ row.workflowWaiting ? t('rpmProcessTrace.pendingAssignee') : t('rpmProcessTrace.operator') }}{{ row.operatorNickName }}
              </div>
              <div v-if="row.traceType === 'WORKFLOW_TASK' && row.flowInstanceId" class="mt-2">
                <el-button link type="primary" @click="openFlowChart(row.flowInstanceId)">{{ t('rpmProcessTrace.viewFlowChart') }}</el-button>
              </div>
            </el-card>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else :description="t('rpmProcessTrace.emptyData')" />
      </div>
    </el-card>

    <el-dialog v-model="flowChartVisible" :title="t('rpmProcessTrace.flowChartTitle')" width="85%" destroy-on-close append-to-body>
      <flow-chart v-if="flowChartInsId" :ins-id="flowChartInsId" />
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectProcessTrace" lang="ts">
import { useI18n } from 'vue-i18n';
import FlowChart from '@/components/Process/flowChart.vue';
import { listProject, getProject, listProjectProcessTrace, listProjectProcessTraceQuery } from '@/api/rpm/project';
import { listProjectChangeRequest } from '@/api/rpm/project/changeRequest';
import { listStatusRequest } from '@/api/rpm/project/statusRequest';
import { listTerminate } from '@/api/rpm/project/terminate';
import { listAcceptance } from '@/api/rpm/project/acceptance';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectProcessTraceVO, ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { download } from '@/utils/request';

const route = useRoute();
const router = useRouter();
const { t } = useI18n();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const projectId = ref<string | number | undefined>(undefined);
const traceType = ref('');
const traceList = ref<ProjectProcessTraceVO[]>([]);
const loading = ref(false);
const flowChartVisible = ref(false);
const flowChartInsId = ref<string | number | null>(null);
const flowInstanceOptions = ref<{ label: string; value: string | number }[]>([]);
const selectedFlowInstanceId = ref<string | number | undefined>(undefined);

const traceTypeOptions = computed(() => [
  { value: 'STATUS_LOG', label: t('rpmProcessTrace.statusLog') },
  { value: 'APPROVAL', label: t('rpmProcessTrace.approvalTrace') },
  { value: 'WORKFLOW_TASK', label: t('rpmProcessTrace.workflowTask') },
  { value: 'MILESTONE', label: t('rpmProcessTrace.milestone') },
  { value: 'STATUS_REQUEST', label: t('rpmProcessTrace.statusRequest') },
  { value: 'CHANGE_REQUEST', label: t('rpmProcessTrace.changeRequest') },
  { value: 'TERMINATE_REQUEST', label: t('rpmProcessTrace.terminateRequest') },
  { value: 'ACCEPTANCE_REVIEW', label: t('rpmProcessTrace.acceptanceReview') },
  { value: 'BUDGET_REVISION', label: t('rpmProcessTrace.budgetRevision') },
  { value: 'ARCHIVE', label: t('rpmProcessTrace.archive') },
  { value: 'PERIOD_RECORD', label: t('rpmProcessTrace.periodRecord') },
  { value: 'PROJECT_FILE', label: t('rpmProcessTrace.projectFile') },
  { value: 'ACHIEVEMENT', label: t('rpmProcessTrace.achievement') },
  { value: 'BUDGET_EXEC', label: t('rpmProcessTrace.budgetExec') }
]);

const traceQueryParams = () => {
  const params: Record<string, unknown> = {};
  if (traceType.value) {
    params.traceType = traceType.value;
  }
  return params;
};

const traceRowKey = (row: ProjectProcessTraceVO) =>
  `${row.traceType ?? ''}-${row.refId ?? ''}-${row.projectId ?? ''}-${row.occurTime ?? ''}-${row.title ?? ''}`;

const openFlowChart = (instanceId: string | number) => {
  flowChartInsId.value = instanceId;
  flowChartVisible.value = true;
};

const loadFlowInstanceOptions = async (pid: string | number) => {
  flowInstanceOptions.value = [];
  selectedFlowInstanceId.value = undefined;
  const seen = new Set<string>();
  const options: { label: string; value: string | number }[] = [];
  const pushInstance = (instanceId: string | number | undefined | null, label: string) => {
    if (instanceId === undefined || instanceId === null || instanceId === '') {
      return;
    }
    const key = String(instanceId);
    if (seen.has(key)) {
      return;
    }
    seen.add(key);
    options.push({ label, value: instanceId });
  };

  try {
    const projectRes = await getProject(pid);
    pushInstance(projectRes.data?.flowInstanceId, t('rpmProcessTrace.flowInstanceProject'));
    const [statusRes, changeRes, terminateRes, acceptanceRes] = await Promise.all([
      listStatusRequest({ projectId: pid, pageNum: 1, pageSize: 100 }),
      listProjectChangeRequest({ projectId: pid, pageNum: 1, pageSize: 100 }),
      listTerminate({ projectId: pid, pageNum: 1, pageSize: 100 }),
      listAcceptance({ projectId: pid, pageNum: 1, pageSize: 100 })
    ]);
    for (const row of statusRes.rows || []) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceStatusRequest', { id: row.requestId }));
    }
    for (const row of changeRes.rows || []) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceChange', { id: row.changeId }));
    }
    for (const row of terminateRes.rows || []) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceTerminate', { id: row.terminateId }));
    }
    for (const row of acceptanceRes.rows || []) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceAcceptance', { id: row.acceptanceId }));
    }
    for (const row of traceList.value) {
      if (row.traceType === 'WORKFLOW_TASK') {
        pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceTrace', { id: row.refId }));
      }
    }
  } finally {
    flowInstanceOptions.value = options;
    if (options.length === 1) {
      selectedFlowInstanceId.value = options[0].value;
    }
  }
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 400,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_IN_RESEARCH_MODULES
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const loadTrace = async () => {
  loading.value = true;
  try {
    const params = traceQueryParams();
    if (projectId.value === undefined || projectId.value === null || projectId.value === '') {
      traceList.value = [];
      flowInstanceOptions.value = [];
      selectedFlowInstanceId.value = undefined;
      const res = await listProjectProcessTraceQuery(params);
      traceList.value = res.data || [];
    } else {
      const res = await listProjectProcessTrace(projectId.value, params);
      traceList.value = res.data || [];
      await loadFlowInstanceOptions(projectId.value);
    }
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  loadTrace();
};

const exportTrace = () => {
  if (!projectId.value) {
    proxy?.$modal?.msgWarning(t('rpmProcessTrace.exportNeedProject'));
    return;
  }
  const params = traceQueryParams();
  download(
    '/rpm/project/' + projectId.value + '/processTrace/export',
    params,
    `rpm_process_record_${projectId.value}_${Date.now()}.xlsx`
  );
};

const goProjectManage = () => {
  router.push({ path: '/rpm/projectManage' });
};

const goProjectFile = () => {
  router.push({ path: '/rpm/projectFile' });
};

onMounted(async () => {
  await loadProjectOptions();
  const q = route.query.projectId;
  if (q) {
    const id = Array.isArray(q) ? q[0] : q;
    projectId.value = id as string | number;
  }
  await loadTrace();
});
</script>

<style scoped>
.trace-card {
  --el-card-padding: 12px;
}
</style>
