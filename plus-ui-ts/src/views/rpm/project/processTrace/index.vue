<template>
  <div :class="embedded ? 'project-workspace-embedded' : 'page-container'">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-col gap-3">
          <span>{{ t('rpmProcessTrace.title') }}</span>
          <div class="flex flex-wrap items-center gap-2">
            <span class="text-xs text-gray-500 shrink-0">{{ t('rpmProcessTrace.filterGroup') }}</span>
            <el-select
              v-if="!boundProject"
              v-model="selectedProjectId"
              filterable
              clearable
              :placeholder="t('rpmCommon.filterProjectOptional')"
              class="page-filter-select"
              @change="handleProjectChange"
            >
              <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
            <el-select
              v-model="traceType"
              clearable
              :placeholder="t('rpmProcessTrace.traceTypeFilter')"
              class="page-filter-select"
              @change="handleTraceTypeChange"
            >
              <el-option :label="t('rpmProcessTrace.traceTypeAll')" value="" />
              <el-option v-for="opt in traceTypeOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
            <el-button v-if="isMobile" text type="primary" @click="filterCollapsed = !filterCollapsed">
              {{ filterCollapsed ? t('common.expandFilter') : t('common.collapseFilter') }}
            </el-button>
            <template v-if="!isMobile || !filterCollapsed">
              <el-date-picker
                v-model="operateTimeRange"
                type="daterange"
                value-format="YYYY-MM-DD"
                :start-placeholder="t('rpmProcessTrace.operateTimeStart')"
                :end-placeholder="t('rpmProcessTrace.operateTimeEnd')"
                range-separator="-"
                class="page-filter-select"
                clearable
                @change="handleDateRangeChange"
              />
              <el-select
                v-model="operatorUserId"
                filterable
                remote
                clearable
                :remote-method="searchOperators"
                :placeholder="t('rpmProcessTrace.operatorFilterPh')"
                class="page-filter-select"
                @change="handleOperatorChange"
              >
                <el-option v-for="opt in operatorOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
              </el-select>
              <el-button-group>
                <el-button size="small" @click="applyDateShortcut(7)">{{ t('rpmProcessTrace.dateShortcut7') }}</el-button>
                <el-button size="small" @click="applyDateShortcut(30)">{{ t('rpmProcessTrace.dateShortcut30') }}</el-button>
                <el-button size="small" @click="applyDateShortcut(90)">{{ t('rpmProcessTrace.dateShortcut90') }}</el-button>
              </el-button-group>
            </template>
          </div>
          <div class="flex flex-wrap items-center gap-2">
            <span class="text-xs text-gray-500 shrink-0">{{ t('rpmProcessTrace.actionGroup') }}</span>
            <el-button icon="Refresh" @click="loadTrace">{{ t('rpmProcessTrace.refresh') }}</el-button>
            <el-tooltip v-if="!selectedProjectId" :content="t('rpmProcessTrace.exportNeedProject')" placement="top">
              <span class="inline-flex">
                <el-button v-hasPermi="['rpm:processRecord:edit']" type="primary" plain icon="Download" disabled>
                  {{ t('rpmProcessTrace.exportExcel') }}
                </el-button>
              </span>
            </el-tooltip>
            <el-button v-else v-hasPermi="['rpm:processRecord:edit']" type="primary" plain icon="Download" @click="exportTrace">
              {{ t('rpmProcessTrace.exportExcel') }}
            </el-button>
          </div>
          <div v-if="selectedProjectId && flowInstanceOptions.length" class="flex flex-wrap items-center gap-2">
            <span class="text-xs text-gray-500 shrink-0">{{ t('rpmProcessTrace.flowGroup') }}</span>
            <el-select v-model="selectedFlowInstanceId" :placeholder="t('rpmProcessTrace.flowInstancePlaceholder')" class="page-filter-select">
              <el-option v-for="opt in flowInstanceOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
            </el-select>
            <el-button type="primary" plain :disabled="!selectedFlowInstanceId" @click="openFlowChart(selectedFlowInstanceId!)">
              {{ t('rpmProcessTrace.viewFlowChart') }}
            </el-button>
          </div>
        </div>
      </template>

      <feature-hint storage-key="rpm-processTrace-subtitle" :title="t('rpmProcessTrace.subtitle')" />
      <feature-hint v-if="!selectedProjectId" storage-key="rpm-processTrace-portfolio" :title="t('rpmProcessTrace.portfolioAlert')" />
      <feature-hint storage-key="rpm-processTrace-readonly" :title="t('rpmProcessTrace.readOnlyHint')" />

      <div v-if="traceListAll.length" class="mb-2 flex flex-wrap items-center gap-2">
        <span class="text-sm text-gray-500">{{ t('rpmProcessTrace.recordCount', { count: traceListAll.length }) }}</span>
        <span v-if="!selectedProjectId" class="text-sm text-gray-400">{{ t('rpmProcessTrace.portfolioCapHint', { count: 300 }) }}</span>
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

      <div v-if="!selectedProjectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{
          t('rpmProcessTrace.goProjectManage')
        }}</el-button>
        <el-button v-hasPermi="['rpm:projectFile:list']" type="primary" plain @click="goProjectFile">{{
          t('rpmProcessTrace.goProjectFile')
        }}</el-button>
      </div>

      <div v-loading="loading">
        <el-timeline v-if="traceListAll.length">
          <el-timeline-item v-for="row in traceListAll" :key="traceRowKey(row)" :timestamp="row.occurTime || '-'" placement="top">
            <el-card shadow="never" class="trace-card">
              <div v-if="!selectedProjectId && row.projectId" class="text-xs text-gray-500 mb-1">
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
              <div class="mt-2 flex flex-wrap items-center gap-2">
                <el-button v-if="canJumpTrace(row.traceType)" link type="primary" @click="goSource(row)">{{
                  t('rpmProcessTrace.goSource')
                }}</el-button>
                <el-button v-if="row.flowInstanceId" link type="primary" @click="openFlowChart(row.flowInstanceId!)">{{
                  t('rpmProcessTrace.viewFlowChart')
                }}</el-button>
              </div>
            </el-card>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else :description="emptyDescription" />
      </div>
    </el-card>

    <flow-route-dialog ref="routeDialogRef" />
  </div>
</template>

<script setup name="RpmProjectProcessTrace" lang="ts">
import { useI18n } from 'vue-i18n';
import { useMobileListView } from '@/composables/useMobileListView';
import FlowRouteDialog from '@/components/Process/FlowRouteDialog.vue';
import { listProject, getProject, listProjectProcessTrace, listProjectProcessTraceQuery } from '@/api/rpm/project';
import { listProjectChangeRequest } from '@/api/rpm/project/changeRequest';
import { listStatusRequest } from '@/api/rpm/project/statusRequest';
import { listTerminate } from '@/api/rpm/project/terminate';
import { listAcceptance } from '@/api/rpm/project/acceptance';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectProcessTraceVO, ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { listUser, optionSelect } from '@/api/system/user';
import { UserQuery, UserVO } from '@/api/system/user/types';
import { download } from '@/utils/request';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';
import { projectWorkspaceForTrace, resolveWorkspaceProjectId, type ProjectWorkspaceKey } from '@/utils/rpm/projectWorkspace';

const props = withDefaults(defineProps<{ projectId?: string | number; embedded?: boolean }>(), { embedded: false });
const emit = defineEmits<{
  (e: 'navigate', target: ProjectWorkspaceKey): void;
}>();
const boundProject = computed(() => props.embedded || props.projectId != null);

const route = useRoute();
const router = useRouter();
const { t } = useI18n();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });
const filterCollapsed = ref(true);
const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const selectedProjectId = ref<string | number | undefined>(resolveWorkspaceProjectId(props.projectId, undefined));
const traceType = ref('');
const operateTimeRange = ref<[string, string] | undefined>(undefined);
const operatorUserId = ref<string | number | undefined>(undefined);
const operatorOptions = ref<{ label: string; value: string | number }[]>([]);
const traceListAll = ref<ProjectProcessTraceVO[]>([]);
const traceDistributionSource = ref<ProjectProcessTraceVO[]>([]);
const loading = ref(false);
const routeDialogRef = ref<InstanceType<typeof FlowRouteDialog>>();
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
    params.operateTimeBegin = `${operateTimeRange.value[0]} 00:00:00`;
    params.operateTimeEnd = `${operateTimeRange.value[1]} 23:59:59`;
  }
  if (traceType.value) {
    params.traceType = traceType.value;
  }
  if (operatorUserId.value !== undefined && operatorUserId.value !== null && operatorUserId.value !== '') {
    params.operatorUserId = operatorUserId.value;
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

const traceTagTypeMap: Record<string, 'success' | 'warning' | 'danger' | 'info' | 'primary'> = {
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

const traceTagType = (type?: string): 'success' | 'warning' | 'danger' | 'info' | 'primary' => traceTagTypeMap[type || ''] ?? 'info';

const traceRowKey = (row: ProjectProcessTraceVO) =>
  `${row.traceType ?? ''}-${row.refId ?? ''}-${row.projectId ?? ''}-${row.occurTime ?? ''}-${row.title ?? ''}`;

const traceTypeLabelMap = computed(() => Object.fromEntries(traceTypeOptions.value.map((opt) => [opt.value, opt.label])));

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

const emptyDescription = computed(() => {
  const hasFilter =
    !!traceType.value ||
    !!(operateTimeRange.value && operateTimeRange.value.length === 2) ||
    (operatorUserId.value !== undefined && operatorUserId.value !== null && operatorUserId.value !== '');
  if (!selectedProjectId.value && !hasFilter) {
    return t('rpmProcessTrace.emptyNoProject');
  }
  if (hasFilter) {
    return t('rpmProcessTrace.emptyFiltered');
  }
  if (selectedProjectId.value) {
    return t('rpmProcessTrace.emptyProject');
  }
  return t('rpmProcessTrace.emptyNoProject');
});

type JumpableTraceType = 'ACHIEVEMENT' | 'PROJECT_FILE' | 'PERIOD_RECORD' | 'BUDGET_EXEC' | 'MILESTONE';

const isJumpableTraceType = (type?: string): type is JumpableTraceType =>
  type === 'ACHIEVEMENT' || type === 'PROJECT_FILE' || type === 'PERIOD_RECORD' || type === 'BUDGET_EXEC' || type === 'MILESTONE';

const canJumpTrace = (type?: string) => isJumpableTraceType(type);

const goSource = (row: ProjectProcessTraceVO) => {
  const type = row.traceType;
  if (!isJumpableTraceType(type)) return;
  if (props.embedded) {
    const target = projectWorkspaceForTrace(type);
    if (target) emit('navigate', target);
    return;
  }
  const pid = row.projectId ?? selectedProjectId.value;
  const query: Record<string, string> = {};
  if (pid !== undefined && pid !== null && pid !== '') {
    query.projectId = String(pid);
  }
  switch (type) {
    case 'ACHIEVEMENT':
      router.push({ path: '/rpm/achv/achievement', query });
      return;
    case 'PROJECT_FILE':
      router.push({ path: '/rpm/execution/projectFile', query });
      return;
    case 'PERIOD_RECORD':
      router.push({ path: '/rpm/execution/periodRecord', query });
      return;
    case 'BUDGET_EXEC':
      router.push({ path: '/rpm/funding/budgetExecution', query });
      return;
    case 'MILESTONE':
      router.push({ path: pid ? '/rpm/milestoneDetail' : '/rpm/execution/milestone', query });
      return;
    default: {
      const _never: never = type;
      return _never;
    }
  }
};

const pad2 = (n: number) => String(n).padStart(2, '0');

const formatYmd = (d: Date) => `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}`;

const applyDateShortcut = (days: number) => {
  const end = new Date();
  const start = new Date();
  start.setDate(end.getDate() - (days - 1));
  operateTimeRange.value = [formatYmd(start), formatYmd(end)];
  loadTrace();
  syncRouteQuery();
};

const handleDateRangeChange = () => {
  loadTrace();
  syncRouteQuery();
};

const syncRouteQuery = () => {
  if (props.embedded) return;
  const query: Record<string, string> = {};
  if (selectedProjectId.value !== undefined && selectedProjectId.value !== null && selectedProjectId.value !== '') {
    query.projectId = String(selectedProjectId.value);
  }
  if (traceType.value) {
    query.traceType = traceType.value;
  }
  if (operateTimeRange.value && operateTimeRange.value.length === 2) {
    query.operateTimeBegin = operateTimeRange.value[0];
    query.operateTimeEnd = operateTimeRange.value[1];
  }
  if (operatorUserId.value !== undefined && operatorUserId.value !== null && operatorUserId.value !== '') {
    query.operatorUserId = String(operatorUserId.value);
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

const handleOperatorChange = () => {
  loadTrace();
  syncRouteQuery();
};

const mergeOperatorOptions = (rows: ProjectProcessTraceVO[]) => {
  const map = new Map(operatorOptions.value.map((o) => [String(o.value), o]));
  for (const row of rows) {
    if (row.operatorUserId === undefined || row.operatorUserId === null || row.operatorUserId === '') {
      continue;
    }
    const label = row.operatorNickName || String(row.operatorUserId);
    map.set(String(row.operatorUserId), { value: row.operatorUserId, label });
  }
  operatorOptions.value = Array.from(map.values());
};

const searchOperators = async (query: string) => {
  const keyword = query.trim();
  if (!keyword) return;
  try {
    const res = await listUser({ pageNum: 1, pageSize: 30, nickName: keyword } as UserQuery);
    const rows = (res.rows || []) as UserVO[];
    const map = new Map(operatorOptions.value.map((o) => [String(o.value), o]));
    for (const u of rows) {
      if (u.userId == null) continue;
      map.set(String(u.userId), { value: u.userId, label: u.nickName || u.userName || String(u.userId) });
    }
    operatorOptions.value = Array.from(map.values());
  } catch {
    // 无用户列表权限时仍可用时间线里已出现的操作人
  }
};

const ensureOperatorOption = async (userId: string | number) => {
  if (operatorOptions.value.some((o) => String(o.value) === String(userId))) {
    return;
  }
  try {
    const res = await optionSelect([userId]);
    const u = (res.data || [])[0] as UserVO | undefined;
    operatorOptions.value = [...operatorOptions.value, { value: userId, label: u?.nickName || u?.userName || String(userId) }];
  } catch {
    operatorOptions.value = [...operatorOptions.value, { value: userId, label: String(userId) }];
  }
};

const selectProjectFromTrace = (pid: string | number) => {
  selectedProjectId.value = pid;
  handleProjectChange();
  syncRouteQuery();
};

const openFlowChart = (instanceId: string | number) => {
  routeDialogRef.value?.open(instanceId);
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
    projectStatusIn: `${RPM_PROJECT_STATUS_IN_RESEARCH_MODULES},TERMINATED`
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const loadTrace = async () => {
  if (boundProject.value && !resolveWorkspaceProjectId(props.projectId, undefined)) {
    traceListAll.value = [];
    traceDistributionSource.value = [];
    flowInstanceOptions.value = [];
    return;
  }
  loading.value = true;
  try {
    const params = traceQueryParams();
    if (selectedProjectId.value === undefined || selectedProjectId.value === null || selectedProjectId.value === '') {
      traceListAll.value = [];
      flowInstanceOptions.value = [];
      selectedFlowInstanceId.value = undefined;
      const res = await listProjectProcessTraceQuery(params);
      traceListAll.value = res.data || [];
    } else {
      const res = await listProjectProcessTrace(selectedProjectId.value, params);
      traceListAll.value = res.data || [];
      await loadFlowInstanceOptions(selectedProjectId.value);
    }
    mergeOperatorOptions(traceListAll.value);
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
  if (!selectedProjectId.value) {
    proxy?.$modal?.msgWarning(t('rpmProcessTrace.exportNeedProject'));
    return;
  }
  const params = traceExportParams();
  download(
    '/rpm/project/' + selectedProjectId.value + '/processTrace/export',
    params,
    `rpm_process_record_${selectedProjectId.value}_${Date.now()}.xlsx`
  );
};

const goProjectManage = () => {
  router.push({ path: '/rpm/execution/projectManage' });
};

const goProjectFile = () => {
  router.push({
    path: '/rpm/execution/projectFile',
    query: selectedProjectId.value ? { projectId: String(selectedProjectId.value) } : {}
  });
};

const applyProjectIdFromRoute = (): boolean =>
  applyRouteProjectIdToQuery(
    resolveWorkspaceProjectId(props.projectId, route.query.projectId, props.embedded),
    selectedProjectId.value,
    (id) => {
      selectedProjectId.value = id;
    },
    projectOptions.value
  );

onMounted(async () => {
  if (!boundProject.value) await loadProjectOptions();
  applyProjectIdFromRoute();
  if (props.embedded) {
    if (selectedProjectId.value) await loadTrace();
    return;
  }
  const tt = route.query.traceType;
  if (tt) {
    traceType.value = (Array.isArray(tt) ? tt[0] : tt) as string;
  }
  const begin = route.query.operateTimeBegin;
  const end = route.query.operateTimeEnd;
  const beginStr = Array.isArray(begin) ? begin[0] : begin;
  const endStr = Array.isArray(end) ? end[0] : end;
  if (beginStr && endStr) {
    operateTimeRange.value = [String(beginStr).slice(0, 10), String(endStr).slice(0, 10)];
  }
  const op = route.query.operatorUserId;
  const opId = Array.isArray(op) ? op[0] : op;
  if (opId != null && String(opId) !== '') {
    operatorUserId.value = opId as string | number;
    await ensureOperatorOption(operatorUserId.value);
  }
  await loadTrace();
});

watch(
  () => [props.projectId, boundProject.value ? undefined : route.query.projectId],
  async () => {
    if (boundProject.value && !resolveWorkspaceProjectId(props.projectId, undefined)) {
      selectedProjectId.value = undefined;
      traceListAll.value = [];
      traceDistributionSource.value = [];
      return;
    }
    if (!applyProjectIdFromRoute()) {
      return;
    }
    await loadTrace();
  }
);
</script>

<style scoped>
.trace-card {
  --el-card-padding: 12px;
}
</style>
