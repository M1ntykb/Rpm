<template>
  <div class="page-container rpm-budget-manage">
    <div class="hero mb-4">
      <div>
        <div class="hero-title">{{ t('rpmBudgetManage.heroTitle') }}</div>
        <div class="hero-subtitle">{{ t('rpmBudgetManage.heroSubtitle') }}</div>
      </div>
    </div>

    <search-panel :collapsible="false" @search="loadDashboard" @reset="resetDashboardFilter">
      <el-form-item :label="t('rpmCommon.ownerProject')">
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
      </el-form-item>
      <el-form-item :label="t('rpmBudgetManage.executionTrendTitle')">
        <el-select v-model="recentExecMonths" style="width: 140px" @change="loadDashboard">
          <el-option :value="6" :label="t('rpmBudgetManage.recentMonths', { n: 6 })" />
          <el-option :value="12" :label="t('rpmBudgetManage.recentMonths', { n: 12 })" />
          <el-option :value="24" :label="t('rpmBudgetManage.recentMonths', { n: 24 })" />
        </el-select>
      </el-form-item>
    </search-panel>

    <el-card shadow="hover" class="chart-card mb-4">
      <template #header>
        <div class="trend-header">
          <span>{{ t('rpmBudgetManage.executionTrendTitle') }}</span>
        </div>
      </template>

      <feature-hint v-if="!projectId" storage-key="rpm-budgetManage-portfolio" :title="t('rpmBudgetManage.portfolioOverviewHint')" />

      <div ref="execTrendChartRef" class="exec-trend-chart" v-loading="dashboardLoading"></div>
    </el-card>

    <el-card shadow="never" class="manage-card">
      <template v-if="dashboard">
        <el-row :gutter="12" class="mb-3">
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">{{ t('rpmBudgetManage.metricBudgetVersions') }}</div>
              <div class="metric-value">{{ dashboard.budgetVersionCount ?? 0 }}</div>
              <div class="metric-desc">{{ t('rpmBudgetManage.metricBudgetVersionsDesc') }}</div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">{{ t('rpmBudgetManage.metricExecutionRecords') }}</div>
              <div class="metric-value">{{ dashboard.executionRecordCount ?? 0 }}</div>
              <div class="metric-desc">{{ t('rpmBudgetManage.metricExecutionRecordsDesc') }}</div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">{{ t('rpmBudgetManage.metricCurrentItemRows') }}</div>
              <div class="metric-value">{{ dashboard.currentVersionItemCount ?? 0 }}</div>
              <div class="metric-desc">{{ t('rpmBudgetManage.metricCurrentItemRowsDesc') }}</div>
            </el-card>
          </el-col>
        </el-row>

        <el-descriptions
          v-if="projectId && dashboard.overview"
          :title="t('rpmBudgetManage.overviewTitle')"
          :column="3"
          border
          size="small"
          class="mb-3"
        >
          <el-descriptions-item :label="t('rpmBudget.selectedVersion')">
            {{
              dashboard.overview?.versionNo != null ? `${t('rpmBudget.versionPrefix')}${dashboard.overview.versionNo}` : t('rpmWorkflowHandle.empty')
            }}
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmBudget.budgetStatus')">
            <dict-tag v-if="dashboard.overview?.budgetStatus != null" :options="rpm_budget_status" :value="dashboard.overview.budgetStatus" />
            <span v-else>{{ t('rpmWorkflowHandle.empty') }}</span>
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmBudget.totalAmountYuan')">{{
            formatAmount(dashboard.overview?.budgetTotalAmount)
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmBudget.itemAmountSumYuan')">{{ formatAmount(dashboard.overview?.itemAmountSum) }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmBudget.executedAmountYuan')">{{
            formatAmount(dashboard.overview?.executedAmount)
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmBudget.executionRate')">
            {{ dashboard.overview?.executionRatePercent != null ? dashboard.overview.executionRatePercent + '%' : t('rpmWorkflowHandle.empty') }}
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="projectId && (dashboard.subjectExecutions || []).length" class="mb-3">
          <div class="text-sm text-gray-600 mb-2">{{ t('rpmBudgetManage.subjectProgressTitle') }}</div>
          <div v-for="row in dashboard.subjectExecutions" :key="row.subjectCode" class="subject-progress-row">
            <div class="subject-progress-head">
              <span class="subject-name">{{ row.subjectName || row.subjectCode }}</span>
              <span class="subject-amounts">{{ formatAmount(row.executedAmount) }} / {{ formatAmount(row.budgetAmount) }}</span>
            </div>
            <el-progress :percentage="subjectProgressPercent(row.ratePercent)" :status="subjectProgressStatus(row.ratePercent)" :stroke-width="14">
              <span class="subject-rate">{{ row.ratePercent ?? 0 }}%</span>
            </el-progress>
          </div>
        </div>

        <div class="mb-3 action-panel">
          <template v-if="projectId">
            <el-button v-hasPermi="['rpm:budget:list']" type="primary" plain @click="goBudget">{{ t('rpmBudgetManage.goBudget') }}</el-button>
            <el-button v-hasPermi="['rpm:budgetItem:list']" type="primary" plain @click="goBudgetItem">{{
              t('rpmBudgetManage.goBudgetItem')
            }}</el-button>
            <el-button v-hasPermi="['rpm:budgetExec:list']" type="primary" plain @click="goBudgetExecution">{{
              t('rpmBudgetManage.goBudgetExecution')
            }}</el-button>
            <el-button v-hasPermi="['rpm:budget:export']" type="warning" plain icon="Download" @click="exportBudgetCollection">{{
              t('rpmBudgetManage.exportBudgetCollection')
            }}</el-button>
            <el-button v-hasPermi="['rpm:budget:export']" type="warning" plain icon="Download" @click="exportMonthlyExecutionCollection">
              {{ t('rpmBudgetManage.exportMonthlyCollection') }}
            </el-button>
          </template>
          <template v-else>
            <el-button v-hasPermi="['rpm:budget:list']" type="primary" plain @click="router.push({ path: '/rpm/funding/budget' })">{{
              t('rpmBudgetManage.goBudget')
            }}</el-button>
            <el-button v-hasPermi="['rpm:budgetItem:list']" type="primary" plain @click="router.push({ path: '/rpm/funding/budgetItem' })">{{
              t('rpmBudgetManage.goBudgetItem')
            }}</el-button>
            <el-button v-hasPermi="['rpm:budgetExec:list']" type="primary" plain @click="router.push({ path: '/rpm/funding/budgetExecution' })">{{
              t('rpmBudgetManage.goBudgetExecution')
            }}</el-button>
            <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="router.push({ path: '/rpm/execution/projectManage' })">{{
              t('rpmBudgetManage.goProjectManage')
            }}</el-button>
            <span class="ml-2 text-xs text-gray-500">{{ t('rpmBudgetManage.exportNeedProject') }}</span>
          </template>
        </div>

        <div class="text-sm text-gray-600 mb-2 mt-4">{{ t('rpmBudgetManage.recentBudgetVersions') }}</div>
        <el-table v-if="!isMobile" v-loading="dashboardLoading" border stripe :data="dashboard.recentBudgets || []" size="small">
          <el-table-column
            v-if="!projectId"
            :label="t('projectManage.tableColumns.projectNo')"
            prop="projectNo"
            min-width="120"
            show-overflow-tooltip
          />
          <el-table-column
            v-if="!projectId"
            :label="t('projectManage.tableColumns.projectName')"
            prop="projectName"
            min-width="140"
            show-overflow-tooltip
          />
          <el-table-column :label="t('rpmBudget.versionNo')" prop="versionNo" width="88" />
          <el-table-column :label="t('rpmBudget.budgetName')" prop="budgetName" min-width="140" show-overflow-tooltip />
          <el-table-column :label="t('rpmBudget.totalAmountYuanShort')" prop="totalAmount" width="140">
            <template #default="scope">
              {{ formatAmount(scope.row.totalAmount) }}
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmMilestone.status')" prop="budgetStatus" width="100">
            <template #default="scope">
              <dict-tag :options="rpm_budget_status" :value="scope.row.budgetStatus" />
            </template>
          </el-table-column>
        </el-table>

        <div v-else v-loading="dashboardLoading" class="mobile-card-list">
          <MobileDataCard
            v-for="row in dashboard.recentBudgets || []"
            :key="row.budgetId"
            :title="row.budgetName || `${t('rpmBudget.versionPrefix')}${row.versionNo ?? ''}`"
            :subtitle="projectId ? undefined : row.projectNo"
            :fields="[
              ...(projectId ? [] : [{ label: t('projectManage.tableColumns.projectName'), value: row.projectName }]),
              { label: t('rpmBudget.versionNo'), value: row.versionNo != null ? String(row.versionNo) : undefined },
              { label: t('rpmBudget.totalAmountYuanShort'), value: formatAmount(row.totalAmount) },
              { label: t('rpmMilestone.status'), value: dictLabel(rpm_budget_status, row.budgetStatus) }
            ]"
          />
          <el-empty v-if="!dashboardLoading && !(dashboard.recentBudgets || []).length" :description="$t('common.empty')" />
        </div>
      </template>
      <div v-else-if="dashboardLoading" class="min-h-[200px]" v-loading="true" />
      <el-empty v-else :description="t('rpmCommon.filterProjectOptional')" />
    </el-card>
  </div>
</template>

<script setup name="RpmBudgetManage" lang="ts">
import { nextTick } from 'vue';
import { useI18n } from 'vue-i18n';
import * as echarts from 'echarts';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { BudgetManageDashboardVO, getBudgetManageDashboard, getBudgetManagePortfolioDashboard } from '@/api/rpm/project/budgetManage';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { getCssVar } from '@/utils/theme';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t, locale } = useI18n();
const { rpm_budget_status } = toRefs<any>(proxy?.useDict('rpm_budget_status'));
const route = useRoute();
const router = useRouter();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const dictLabel = (options: Array<{ label: string; value: string | number }> | undefined, value?: string | number | null) => {
  if (value === undefined || value === null || value === '') return undefined;
  const hit = (options || []).find((d) => String(d.value) === String(value));
  return hit?.label ?? String(value);
};

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const projectId = ref<string | number | undefined>();
const dashboard = ref<BudgetManageDashboardVO | null>(null);
const dashboardLoading = ref(false);
const recentExecMonths = ref<number>(12);
const execTrendChartRef = ref<HTMLElement>();
let execTrendChart: echarts.ECharts | null = null;

const formatAmount = (value?: number | string | null) => {
  if (value === null || value === undefined || value === '') return '0';
  const num = Number(value);
  if (Number.isNaN(num)) return String(value);
  const localeTag = locale.value === 'en_US' ? 'en-US' : 'zh-CN';
  return new Intl.NumberFormat(localeTag, { maximumFractionDigits: 2 }).format(num);
};

/** 科目进度条：超支（>=100）红色警示，>=80% 黄色预警（与后端 rpm.budget-warn.rate-threshold-percent 默认一致） */
const subjectProgressPercent = (rate?: number | string) => Math.min(Math.max(Number(rate ?? 0), 0), 100);
const subjectProgressStatus = (rate?: number | string) => {
  const r = Number(rate ?? 0);
  if (r >= 100) return 'exception';
  if (r >= 80) return 'warning';
  return '';
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 300,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_IN_RESEARCH_MODULES
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const renderExecTrendChart = () => {
  if (!execTrendChartRef.value) {
    return;
  }
  if (!execTrendChart) {
    execTrendChart = echarts.init(execTrendChartRef.value);
  }
  const rows = dashboard.value?.monthlyExecutionSummaries || [];
  const months = rows.map((item) => item.bizYearMonth || '');
  const executedAmounts = rows.map((item) => Number(item.executedAmount ?? 0));
  const cumulativeAmounts = rows.map((item) => Number(item.cumulativeExecutedAmount ?? 0));
  const executedLabel = t('rpmBudgetManage.executedAmountYuan');
  const cumulativeLabel = t('rpmBudgetManage.cumulativeExecutedAmountYuan');

  execTrendChart.setOption(
    {
      tooltip: { trigger: 'axis' },
      legend: { data: [executedLabel, cumulativeLabel] },
      grid: { left: 36, right: 36, top: 40, bottom: 30, containLabel: true },
      xAxis: {
        type: 'category',
        data: months
      },
      yAxis: [
        {
          type: 'value',
          name: executedLabel
        },
        {
          type: 'value',
          name: cumulativeLabel,
          axisLabel: {
            formatter: (val: number) => formatAmount(val)
          }
        }
      ],
      series: [
        {
          name: executedLabel,
          type: 'bar',
          data: executedAmounts,
          itemStyle: { color: getCssVar('--el-color-primary', '#4361ee') }
        },
        {
          name: cumulativeLabel,
          type: 'line',
          smooth: true,
          yAxisIndex: 1,
          data: cumulativeAmounts,
          itemStyle: { color: getCssVar('--semantic-success', '#10b981') }
        }
      ]
    },
    true
  );
};

const loadDashboard = async () => {
  dashboardLoading.value = true;
  try {
    if (!projectId.value) {
      const res = await getBudgetManagePortfolioDashboard(recentExecMonths.value);
      dashboard.value = res.data || null;
    } else {
      const res = await getBudgetManageDashboard(projectId.value, recentExecMonths.value);
      dashboard.value = res.data || null;
    }
  } catch {
    dashboard.value = null;
  } finally {
    dashboardLoading.value = false;
    await nextTick();
    renderExecTrendChart();
    execTrendChart?.resize();
  }
};

const resetDashboardFilter = () => {
  projectId.value = undefined;
  recentExecMonths.value = 12;
  handleProjectChange();
};

const handleProjectChange = () => {
  loadDashboard();
};

const goBudget = () => {
  if (!projectId.value) return;
  router.push({ path: '/rpm/funding/budget', query: { projectId: String(projectId.value) } });
};

const goBudgetItem = () => {
  if (!projectId.value) return;
  const q: Record<string, string> = { projectId: String(projectId.value) };
  const bid = dashboard.value?.overview?.budgetId;
  if (bid != null) q.budgetId = String(bid);
  router.push({ path: '/rpm/funding/budgetItem', query: q });
};

const goBudgetExecution = () => {
  if (!projectId.value) return;
  router.push({ path: '/rpm/funding/budgetExecution', query: { projectId: String(projectId.value) } });
};

const exportBudgetCollection = () => {
  if (!projectId.value) return;
  proxy?.download('/rpm/project/budget/export/' + projectId.value, {}, `rpm_budget_collection_${projectId.value}_${new Date().getTime()}.xlsx`);
};

const exportMonthlyExecutionCollection = () => {
  if (!projectId.value) return;
  proxy?.download(
    '/rpm/project/budgetManage/monthlyExecution/export/' + projectId.value,
    { recentExecMonths: recentExecMonths.value },
    `rpm_budget_monthly_collection_${projectId.value}_${recentExecMonths.value}m_${new Date().getTime()}.xlsx`
  );
};

const onWindowResize = () => {
  execTrendChart?.resize();
};

watch(
  () => locale.value,
  async () => {
    await loadDashboard();
    await nextTick();
    renderExecTrendChart();
  }
);

const applyProjectIdFromRoute = (): boolean =>
  applyRouteProjectIdToQuery(
    route.query.projectId,
    projectId.value,
    (id) => {
      projectId.value = id;
    },
    projectOptions.value
  );

onMounted(async () => {
  await loadProjectOptions();
  applyProjectIdFromRoute();
  await loadDashboard();
  window.addEventListener('resize', onWindowResize);
});

watch(
  () => route.query.projectId,
  async () => {
    if (!applyProjectIdFromRoute()) {
      return;
    }
    await loadDashboard();
  }
);

onBeforeUnmount(() => {
  window.removeEventListener('resize', onWindowResize);
  execTrendChart?.dispose();
  execTrendChart = null;
});
</script>

<style scoped>
.rpm-budget-manage {
  background: transparent;
}

.hero {
  padding: 20px 24px;
  border-radius: var(--card-radius, 12px);
  background: var(--brand-gradient, linear-gradient(135deg, #4361ee 0%, #3f8cff 100%));
  color: #fff;
}

.hero-title {
  font-size: var(--font-size-xl, 20px);
  font-weight: 700;
  line-height: 1.2;
}

.hero-subtitle {
  margin-top: 8px;
  color: rgba(255, 255, 255, 0.85);
  font-size: var(--font-size-sm, 13px);
}

.manage-card {
  border-radius: var(--card-radius, 12px);
}

.chart-card {
  border-radius: var(--card-radius, 12px);
}

@media (max-width: 991px) {
  .hero {
    padding: 16px;
  }

  .trend-header {
    flex-direction: column;
    align-items: stretch;
    gap: 10px;
  }

  .trend-header-actions {
    flex-direction: column;
    width: 100%;
  }

  .trend-header-actions :deep(.el-select) {
    width: 100% !important;
  }
}

.trend-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.trend-header-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.exec-trend-chart {
  width: 100%;
  height: 340px;
}

.metric-card {
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: var(--card-radius, 12px);
  transition:
    transform var(--transition-base, 0.25s ease),
    box-shadow var(--transition-base, 0.25s ease);
}

.metric-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(67, 97, 238, 0.12);
}

.metric-title {
  color: var(--text-secondary, #64748b);
  font-size: 13px;
}

.metric-value {
  margin-top: 4px;
  color: var(--brand-primary, #4361ee);
  font-size: 26px;
  font-weight: 700;
}

.metric-desc {
  color: var(--text-muted, #94a3b8);
  font-size: 12px;
}

.action-panel {
  padding: 12px;
  border-radius: var(--card-radius, 12px);
  background: var(--bg-elevated, #f8fafc);
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

:deep(.action-panel .el-button.is-plain) {
  border-color: rgba(67, 97, 238, 0.28);
  color: var(--brand-primary, #4361ee);
  transition: all var(--transition-fast, 0.2s ease);
}

:deep(.action-panel .el-button.is-plain:hover) {
  transform: translateY(-1px);
}

.subject-progress-row {
  margin-bottom: 10px;
}

.subject-progress-head {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 2px;
}

.subject-progress-head .subject-name {
  color: var(--el-text-color-primary);
}

.subject-progress-head .subject-amounts {
  color: var(--el-text-color-secondary);
}

.subject-progress-row .subject-rate {
  font-size: 12px;
}

:deep(.el-table th.el-table__cell) {
  background: var(--bg-elevated, #f8fafc);
  color: var(--text-primary, #1e293b);
  font-weight: 600;
}

:deep(.el-table__body tr:hover > td.el-table__cell) {
  background: var(--bg-elevated, #f8fafc) !important;
}
</style>
