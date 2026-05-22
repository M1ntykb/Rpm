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

      <el-alert v-if="!projectId" type="info" :closable="false" show-icon class="mb-3" :title="t('rpmProcessTrace.portfolioAlert')" />

      <div v-if="!projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{ t('rpmProcessTrace.goProjectManage') }}</el-button>
        <el-button v-hasPermi="['rpm:projectFile:list']" type="primary" plain @click="goProjectFile">{{ t('rpmProcessTrace.goProjectFile') }}</el-button>
      </div>

      <div v-loading="loading">
        <el-timeline v-if="traceList.length">
          <el-timeline-item v-for="row in traceList" :key="row.traceType + '-' + row.refId + '-' + (row.projectId ?? '')" :timestamp="row.occurTime || '-'" placement="top">
            <el-card shadow="never" class="trace-card">
              <div v-if="!projectId && (row.projectNo || row.projectName)" class="text-xs text-gray-500 mb-1">
                {{ t('rpmProcessTrace.projectLabel') }}：{{ row.projectNo || '' }} {{ row.projectName || '' }}
              </div>
              <div class="flex flex-wrap items-center gap-2 mb-1">
                <el-tag v-if="row.traceType === 'STATUS_LOG'" type="info" size="small">{{ t('rpmProcessTrace.statusLog') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'APPROVAL'" type="warning" size="small">{{ t('rpmProcessTrace.approvalTrace') }}</el-tag>
                <el-tag v-else-if="row.traceType === 'WORKFLOW_TASK'" type="success" size="small">{{ t('rpmProcessTrace.workflowTask') }}</el-tag>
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
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectProcessTraceVO, ProjectQuery, ProjectVO } from '@/api/rpm/project/types';

const route = useRoute();
const router = useRouter();
const { t } = useI18n();
const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const projectId = ref<string | number | undefined>(undefined);
const traceList = ref<ProjectProcessTraceVO[]>([]);
const loading = ref(false);
const flowChartVisible = ref(false);
const flowChartInsId = ref<string | number | null>(null);
const flowInstanceOptions = ref<{ label: string; value: string | number }[]>([]);
const selectedFlowInstanceId = ref<string | number | undefined>(undefined);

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
    const [statusRes, changeRes] = await Promise.all([
      listStatusRequest({ projectId: pid, pageNum: 1, pageSize: 100 }),
      listProjectChangeRequest({ projectId: pid, pageNum: 1, pageSize: 100 })
    ]);
    for (const row of statusRes.rows || []) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceStatusRequest', { id: row.requestId }));
    }
    for (const row of changeRes.rows || []) {
      pushInstance(row.flowInstanceId, t('rpmProcessTrace.flowInstanceChange', { id: row.changeId }));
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
    if (projectId.value === undefined || projectId.value === null || projectId.value === '') {
      traceList.value = [];
      flowInstanceOptions.value = [];
      selectedFlowInstanceId.value = undefined;
      const res = await listProjectProcessTraceQuery({});
      traceList.value = res.data || [];
    } else {
      const res = await listProjectProcessTrace(projectId.value);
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
