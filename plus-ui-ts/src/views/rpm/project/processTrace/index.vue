<template>
  <div class="page-container">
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
            @change="handleTraceTypeChange"
          >
            <el-option :label="t('rpmProcessTrace.traceTypeAll')" value="" />
            <el-option v-for="opt in traceTypeOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <el-date-picker
            v-model="operateTimeRange"
            type="datetimerange"
            value-format="YYYY-MM-DD HH:mm:ss"
            :start-placeholder="t('rpmProcessTrace.operateTimeStart')"
            :end-placeholder="t('rpmProcessTrace.operateTimeEnd')"
            range-separator="-"
            style="width: 360px"
            clearable
            @change="loadTrace"
          />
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

      <div v-if="traceListAll.length" class="mb-2 flex flex-wrap items-center gap-2">
        <span class="text-sm text-gray-500">{{ t('rpmProcessTrace.recordCount', { count: traceListAll.length }) }}</span>
        <span v-if="traceType" class="text-sm text-gray-400">{{ t('rpmProcessTrace.filteredHint') }}</span>
        <template v-if="traceTypeDistribution.length > 1">
          <span class="text-sm text-gray-400">|</span>
          <span class="text-sm text-gray-500">{{ t('rpmProcessTrace.traceTypeDistribution') }}：</span>
          <el-tag
            v-for="item in traceTypeDistribution"
            :key="item.type"
            size="small"
            :type="traceType === item.type ? 'primary' : 'info'"
            class="cursor-pointer"
            @click="filterByTraceType(item.type)"
          >
            {{ traceTypeLabel(item.type) }} {{ item.count }}
          </el-tag>
          <el-button v-if="traceType" link type="primary" size="small" @click="filterByTraceType('')">{{
            t('rpmProcessTrace.traceTypeAll')
          }}</el-button>
        </template>
      </div>

      <div v-if="!projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{ t('rpmProcessTrace.goProjectManage') }}</el-button>
        <el-button v-hasPermi="['rpm:projectFile:list']" type="primary" plain @click="goProjectFile">{{ t('rpmProcessTrace.goProjectFile') }}</el-button>
      </div>

      <div v-loading="loading">
        <el-timeline v-if="traceListAll.length">
          <el-timeline-item
            v-for="row in traceListAll"
            :key="traceRowKey(row)"
            :timestamp="row.occurTime || '-'"
            placement="top"
          >
            <el-card shadow="never" class="trace-card">
              <div v-if="!projectId && row.projectId" class="text-xs text-gray-500 mb-1">
                {{ t('rpmProcessTrace.projectLabel') }}：
                <el-button link type="primary" size="small" class="!align-baseline" @click="selectProjectFromTrace(row.projectId!)">
                  {{ row.projectNo || '' }} {{ row.projectName || '' }}
                </el-button>
              </div>
              <div class="flex flex-wrap items-center gap-2 mb-1">
                <el-tag :type="traceTagType(row.traceType)" size="small">
                  {{ traceTypeLabel(row.traceType || '-') }}
                </el-tag>
                <span class="font-medium">{{ row.title || '-' }}</span>
              </div>
              <div v-if="row.summary" class="text-sm text-gray-600 whitespace-pre-wrap">{{ row.summary }}</div>
              <div v-if="row.operatorNickName" class="text-xs text-gray-500 mt-2">
                {{ row.workflowWaiting ? t('rpmProcessTrace.pendingAssignee') : t('rpmProcessTrace.operator') }}{{ row.operatorNickName }}
              </div>
              <div v-if="row.flowInstanceId" class="mt-2">
                <el-button link type="primary" @click="openFlowChart(row.flowInstanceId!)">{{ t('rpmProcessTrace.viewFlowChart') }}</el-button>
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
const operateTimeRange = ref<[string, string] | undefined>(undefined);
const traceListAll = ref<ProjectProcessTraceVO[]>([]);
const traceDistributionSource = ref<ProjectProcessTraceVO[]>([]);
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
  { value: 'CLOSURE_APPLY', label: t('rpmProcessTrace.closureApply') },
  { value: 'TERMINATE_RESTORE', label: t('rpmProcessTrace.terminateRestore') },
  { value: 'TERMINATE_EFFECT', label: t('rpmProcessTrace.terminateEffect') },
  { value: 'PERIOD_RECORD', label: t('rpmProcessTrace.periodRecord') },
  { value: 'PROJECT_FILE', label: t('rpmProcessTrace.projectFile') },
  { value: 'ACHIEVEMENT', label: t('rpmProcessTrace.achievement') },
  { value: 'BUDGET_EXEC', label: t('rpmProcessTrace.budgetExec') }
]);

const traceQueryParams = () => {
  const params: Record<string, unknown> = {};
  if (operateTimeRange.value && operateTimeRange.value.length === 2) {
    params.operateTimeBegin = operateTimeRange.value[0];
    params.operateTimeEnd = operateTimeRange.value[1];
  }
  if (traceType.value) {
    params.traceType = traceType.value;
  }
  return params;
};

const traceExportParams = () => {
  const params = traceQueryParams();
  if (traceType.value) {
    params.traceType = traceType.value;
  }
  return params;
};

const traceTagTypeMap: Record<string, '' | 'success' | 'warning' | 'danger' | 'info' | 'primary'> = {
  STATUS_LOG: 'info',
  APPROVAL: 'warning',
  WORKFLOW_TASK: 'success',
  PERIOD_RECORD: 'primary',
  ACHIEVEMENT: 'success',
  BUDGET_EXEC: 'warning',
  MILESTONE: 'primary',
  STATUS_REQUEST: 'warning',
  CHANGE_REQUEST: 'warning',
  TERMINATE_REQUEST: 'danger',
  ACCEPTANCE_REVIEW: 'success',
  BUDGET_REVISION: 'warning',
  ARCHIVE: 'info',
  CLOSURE_APPLY: 'success',
  TERMINATE_RESTORE: 'danger',
  TERMINATE_EFFECT: 'danger'
};

const traceTagType = (type?: string) => traceTagTypeMap[type || ''] ?? '';

const traceRowKey = (row: ProjectProcessTraceVO) =>
  `${row.traceType ?? ''}-${row.refId ?? ''}-${row.projectId ?? ''}-${row.occurTime ?? ''}-${row.title ?? ''}`;

const traceTypeLabelMap = computed(() =>
  Object.fromEntries(traceTypeOptions.value.map((opt) => [opt.value, opt.label]))
);

const traceTypeLabel = (type: string) => traceTypeLabelMap.value[type] || type;

const traceTypeDistribution = computed(() => {
  const map = new Map<string, number>();
  for (const row of traceDistributionSource.value) {
    const type = row.traceType || '-';
    map.set(type, (map.get(type) || 0) + 1);
  }
  return Array.from(map.entries())
    .map(([type, count]) => ({ type, count }))
    .sort((a, b) => b.count - a.count);
});

const syncRouteQuery = () => {
  const query: Record<string, string> = {};
  if (projectId.value !== undefined && projectId.value !== null && projectId.value !== '') {
    query.projectId = String(projectId.value);
  }
  if (traceType.value) {
    query.traceType = traceType.value;
  }
  router.replace({ path: route.path, query });
};

const filterByTraceType = (type: string) => {
  traceType.value = type;
  loadTrace();
  syncRouteQuery();
};

const handleTraceTypeChange = () => {
  loadTrace();
  syncRouteQuery();
};

const selectProjectFromTrace = (pid: string | number) => {
  projectId.value = pid;
  handleProjectChange();
  syncRouteQuery();
};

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
    const safeList = async (fn: () => Promise<{ rows?: unknown[] }>) => {
      try {
        return (await fn()).rows || [];
      } catch {
        return [];
      }
    };
    const [statusRows, changeRows, terminateRows, acceptanceRows] = await Promise.all([
      safeList(() => listStatusRequest({ projectId: pid, pageNum: 1, pageSize: 100 })),
      safeList(() => listProjectChangeRequest({ projectId: pid, pageNum: 1, pageSize: 100 })),
      safeList(() => listTerminate({ projectId: pid, pageNum: 1, pageSize: 100 })),
      safeList(() => listAcceptance({ projectId: pid, pageNum: 1, pageSize: 100 }))
    ]);
    for (const row of statusRows as Array<{ flowInstanceId?: string | number; requestId?: string | number }>) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceStatusRequest', { id: row.requestId }));
    }
    for (const row of changeRows as Array<{ flowInstanceId?: string | number; changeId?: string | number }>) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceChange', { id: row.changeId }));
    }
    for (const row of terminateRows as Array<{ flowInstanceId?: string | number; terminateId?: string | number }>) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceTerminate', { id: row.terminateId }));
    }
    for (const row of acceptanceRows as Array<{ flowInstanceId?: string | number; acceptanceId?: string | number }>) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceAcceptance', { id: row.acceptanceId }));
    }
    for (const row of traceListAll.value) {
      if (row.flowInstanceId) {
        const label = `${traceTypeLabel(row.traceType || '')} · ${row.title || row.refId || ''}`.trim();
        pushInstance(row.flowInstanceId, label);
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
      traceListAll.value = [];
      flowInstanceOptions.value = [];
      selectedFlowInstanceId.value = undefined;
      const res = await listProjectProcessTraceQuery(params);
      traceListAll.value = res.data || [];
    } else {
      const res = await listProjectProcessTrace(projectId.value, params);
      traceListAll.value = res.data || [];
      await loadFlowInstanceOptions(projectId.value);
    }
    if (!traceType.value) {
      traceDistributionSource.value = traceListAll.value;
    }
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  loadTrace();
  syncRouteQuery();
};

const exportTrace = () => {
  if (!projectId.value) {
    proxy?.$modal?.msgWarning(t('rpmProcessTrace.exportNeedProject'));
    return;
  }
  const params = traceExportParams();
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
  const tt = route.query.traceType;
  if (tt) {
    traceType.value = (Array.isArray(tt) ? tt[0] : tt) as string;
  }
  await loadTrace();
});
</script>

<style scoped>
.trace-card {
  --el-card-padding: 12px;
}
</style>
