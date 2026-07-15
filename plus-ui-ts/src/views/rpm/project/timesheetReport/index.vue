<template>
  <div class="page-container rpm-timesheet-report">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmTimesheetReport.title') }}</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.filterProjectOptional')"
            style="width: 380px"
            @change="handleSearch"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <el-alert v-if="!queryParams.projectId" type="info" :closable="false" show-icon class="mb-3" :title="t('rpmTimesheetReport.portfolioHint')" />

      <el-form :inline="true" class="mb-3">
        <el-form-item :label="t('rpmTimesheetReport.monthBegin')">
          <el-date-picker
            v-model="queryParams.bizYearMonthBegin"
            type="month"
            value-format="YYYY-MM"
            clearable
            :placeholder="t('rpmTimesheetReport.monthBeginPlaceholder')"
            @change="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('rpmTimesheetReport.monthEnd')">
          <el-date-picker
            v-model="queryParams.bizYearMonthEnd"
            type="month"
            value-format="YYYY-MM"
            clearable
            :placeholder="t('rpmTimesheetReport.monthEndPlaceholder')"
            @change="handleSearch"
          />
        </el-form-item>
        <el-form-item :label="t('rpmTimesheetReport.personName')">
          <el-input
            v-model="queryParams.personName"
            clearable
            maxlength="64"
            :placeholder="t('rpmTimesheetReport.personNamePlaceholder')"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleSearch">{{ t('workflowProcessDefinition.search') }}</el-button>
          <el-button icon="Refresh" @click="resetQuery">{{ t('workflowProcessDefinition.reset') }}</el-button>
        </el-form-item>
      </el-form>

      <div v-if="!queryParams.projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:periodRecord:list']" type="primary" plain @click="goPeriodRecord">{{ t('rpmTimesheetReport.goPeriodRecord') }}</el-button>
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{ t('rpmTimesheetReport.goProjectManage') }}</el-button>
      </div>

      <el-row v-if="reportSummary" :gutter="12" class="mb-3">
        <el-col :xs="24" :sm="8">
          <el-card shadow="never" class="metric-card">
            <div class="metric-title">{{ t('rpmTimesheetReport.metricTotalHours') }}</div>
            <div class="metric-value">{{ reportSummary.totalWorkHours ?? 0 }}</div>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="8">
          <el-card shadow="never" class="metric-card">
            <div class="metric-title">{{ t('rpmTimesheetReport.metricPersonCount') }}</div>
            <div class="metric-value">{{ reportSummary.distinctPersonCount ?? 0 }}</div>
          </el-card>
        </el-col>
        <el-col :xs="24" :sm="8">
          <el-card shadow="never" class="metric-card">
            <div class="metric-title">{{ t('rpmTimesheetReport.metricLineCount') }}</div>
            <div class="metric-value">{{ reportSummary.total ?? 0 }}</div>
          </el-card>
        </el-col>
      </el-row>

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:periodRecord:query']" type="warning" plain icon="Download" @click="handleExport">{{
            t('rpmTimesheetReport.export')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-loading="loading" border stripe :data="dataList">
        <el-table-column v-if="!queryParams.projectId" :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column v-if="!queryParams.projectId" :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmPeriodRecord.bizYearMonth')" prop="bizYearMonth" width="110" />
        <el-table-column :label="t('rpmPeriodRecord.phaseName')" prop="phaseName" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('rpmPeriodRecord.type')" prop="recordModeLabel" width="100" />
        <el-table-column :label="t('rpmTimesheetReport.personName')" prop="personName" width="100" />
        <el-table-column :label="t('rpmPeriodRecord.roleTitle')" prop="roleTitle" min-width="100" show-overflow-tooltip />
        <el-table-column :label="t('rpmPeriodRecord.workHours')" prop="workHours" width="100" align="right" />
        <el-table-column :label="t('rpmPeriodRecord.workContent')" prop="workContent" min-width="180" show-overflow-tooltip />
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
  </div>
</template>

<script setup name="RpmTimesheetReport" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { getTimesheetReport, TimesheetQuery, TimesheetReport, TimesheetRow } from '@/api/rpm/project/periodRecord';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();
const router = useRouter();

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<TimesheetRow[]>([]);
const reportSummary = ref<TimesheetReport | null>(null);
const loading = ref(false);
const total = ref(0);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined,
  bizYearMonthBegin: undefined as string | undefined,
  bizYearMonthEnd: undefined as string | undefined,
  personName: undefined as string | undefined
});

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 400,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const getList = async () => {
  loading.value = true;
  try {
    const q: TimesheetQuery = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize,
      bizYearMonthBegin: queryParams.bizYearMonthBegin,
      bizYearMonthEnd: queryParams.bizYearMonthEnd,
      personName: queryParams.personName
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      q.projectId = queryParams.projectId;
    }
    const res = await getTimesheetReport(q);
    const data = (res.data || {}) as TimesheetReport;
    dataList.value = data.rows || [];
    total.value = data.total ?? 0;
    reportSummary.value = data;
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.bizYearMonthBegin = undefined;
  queryParams.bizYearMonthEnd = undefined;
  queryParams.personName = undefined;
  queryParams.pageNum = 1;
  getList();
};

const handleExport = () => {
  const params: Record<string, unknown> = {
    bizYearMonthBegin: queryParams.bizYearMonthBegin,
    bizYearMonthEnd: queryParams.bizYearMonthEnd,
    personName: queryParams.personName
  };
  if (queryParams.projectId != null && queryParams.projectId !== '') {
    params.projectId = queryParams.projectId;
  }
  proxy?.download('/rpm/project/periodRecord/timesheet/export', params, `rpm_timesheet_${Date.now()}.xlsx`);
};

const goPeriodRecord = () => {
  const q = queryParams.projectId ? { projectId: String(queryParams.projectId) } : {};
  router.push({ path: '/rpm/periodRecord', query: q });
};

const goProjectManage = () => {
  router.push({ path: '/rpm/projectManage' });
};

onMounted(async () => {
  await loadProjectOptions();
  const q = route.query.projectId;
  if (q) {
    const id = Array.isArray(q) ? q[0] : q;
    const inList = projectOptions.value.some((o) => String(o.value) === String(id));
    if (inList) {
      queryParams.projectId = id as string | number;
    }
  }
  await getList();
});
</script>

<style scoped>
.metric-card {
  text-align: center;
}
.metric-title {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
.metric-value {
  font-size: 24px;
  font-weight: 600;
  margin-top: 8px;
}
</style>
