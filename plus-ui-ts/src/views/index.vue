<template>
  <div class="dashboard page-container">
    <el-skeleton :loading="summaryLoading" animated>
      <template #template>
        <el-skeleton-item variant="rect" style="width: 100%; height: 120px; margin-bottom: 16px" />
        <div style="display: flex; gap: 16px; margin-bottom: 16px; flex-wrap: wrap">
          <el-skeleton-item v-for="i in 4" :key="i" variant="rect" style="width: calc(25% - 12px); height: 110px; min-width: 160px" />
        </div>
        <el-skeleton-item variant="rect" style="width: 100%; height: 340px" />
      </template>
      <template #default>
        <el-row :gutter="16" class="header-row">
          <el-col :span="24">
            <el-card shadow="never" class="banner-card">
              <div class="banner-title">{{ t('dashboard.bannerTitle') }}</div>
              <div class="banner-desc">{{ t('dashboard.bannerDesc') }}</div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="16" class="mb16">
          <el-col v-for="item in stats" :key="item.key" :xs="24" :sm="12" :lg="6">
            <stat-card
              :label="t(item.labelKey)"
              :value="item.numericValue"
              :tip="t(item.tipKey)"
              :icon="item.icon"
              :gradient="item.gradient"
              :animate="item.animate"
              :decimals="item.decimals"
            />
          </el-col>
        </el-row>

        <el-row :gutter="16" class="chart-row">
          <el-col :span="24">
            <el-card shadow="hover" class="panel-card">
              <template #header>
                <div class="trend-header">
                  <span>{{ t('dashboard.trendTitle') }}</span>
                  <el-radio-group v-model="trendMonths" size="small" @change="loadDashboardTrends">
                    <el-radio-button :label="6">{{ t('dashboard.last6Months') }}</el-radio-button>
                    <el-radio-button :label="12">{{ t('dashboard.last12Months') }}</el-radio-button>
                    <el-radio-button :label="24">{{ t('dashboard.last24Months') }}</el-radio-button>
                  </el-radio-group>
                </div>
              </template>
              <div ref="trendChartRef" class="trend-chart"></div>
            </el-card>
          </el-col>
        </el-row>

        <el-row :gutter="16" class="panel-row">
          <el-col :xs="24" :lg="12">
            <el-card shadow="hover" class="panel-card panel-card--equal">
              <template #header>{{ t('dashboard.recentItemsHeader') }}</template>
              <el-timeline class="recent-timeline">
                <el-timeline-item v-for="todo in recentTodos" :key="todo.title" :type="todo.type" :timestamp="todo.time">
                  {{ todo.title }}
                </el-timeline-item>
              </el-timeline>
            </el-card>
          </el-col>
          <el-col :xs="24" :lg="12">
            <el-card shadow="hover" class="panel-card panel-card--equal">
              <template #header>{{ t('dashboard.quickAccessHeader') }}</template>
              <div class="quick-grid">
                <div v-for="entry in visibleQuickEntries" :key="entry.key" class="quick-item" @click="goPage(entry.path)">
                  <div class="quick-item__icon" :style="{ background: entry.bg }">
                    <el-icon :size="20"><component :is="entry.icon" /></el-icon>
                  </div>
                  <div class="quick-item__title">{{ t(entry.titleKey) }}</div>
                  <div class="quick-item__desc">{{ t(entry.descKey) }}</div>
                </div>
              </div>
            </el-card>
          </el-col>
        </el-row>
      </template>
    </el-skeleton>
  </div>
</template>

<script setup name="Index" lang="ts">
import { getDashboardSummary, getDashboardTodos, getDashboardTrends, type DashboardTodoVO } from '@/api/rpm/project';
import { useUserStore } from '@/store/modules/user';
import StatCard from '@/components/Page/StatCard.vue';
import { localizeDashboardTodo } from '@/utils/runtimeMessageI18n';
import {
  Collection,
  Coin,
  DocumentChecked,
  Flag,
  FolderOpened,
  Histogram,
  Money,
  Opportunity,
  Timer,
  TrendCharts,
  Warning
} from '@element-plus/icons-vue';
import * as echarts from 'echarts';
import { useI18n } from 'vue-i18n';

const router = useRouter();
const userStore = useUserStore();
const { t, locale } = useI18n();

const summaryLoading = ref(true);

const stats = ref([
  {
    key: 'totalProjects',
    labelKey: 'dashboard.stats.totalProjects.label',
    tipKey: 'dashboard.stats.totalProjects.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: FolderOpened,
    gradient: 'var(--card-gradient-total)'
  },
  {
    key: 'pendingApproval',
    labelKey: 'dashboard.stats.pendingApproval.label',
    tipKey: 'dashboard.stats.pendingApproval.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: DocumentChecked,
    gradient: 'var(--card-gradient-pending)'
  },
  {
    key: 'inProgress',
    labelKey: 'dashboard.stats.inProgress.label',
    tipKey: 'dashboard.stats.inProgress.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: Opportunity,
    gradient: 'var(--card-gradient-in-progress)'
  },
  {
    key: 'newThisMonth',
    labelKey: 'dashboard.stats.newThisMonth.label',
    tipKey: 'dashboard.stats.newThisMonth.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: TrendCharts,
    gradient: 'var(--card-gradient-new)'
  },
  {
    key: 'budgetExecutionTotal',
    labelKey: 'dashboard.stats.budgetExecutionTotal.label',
    tipKey: 'dashboard.stats.budgetExecutionTotal.tip',
    numericValue: 0,
    animate: true,
    decimals: 2,
    icon: Money,
    gradient: 'var(--card-gradient-budget)'
  },
  {
    key: 'achievementsTotal',
    labelKey: 'dashboard.stats.achievementsTotal.label',
    tipKey: 'dashboard.stats.achievementsTotal.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: Collection,
    gradient: 'var(--card-gradient-achieved)'
  },
  {
    key: 'milestonesTotal',
    labelKey: 'dashboard.stats.milestonesTotal.label',
    tipKey: 'dashboard.stats.milestonesTotal.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: Flag,
    gradient: 'var(--card-gradient-milestone)'
  },
  {
    key: 'overdueMilestones',
    labelKey: 'dashboard.stats.overdueMilestones.label',
    tipKey: 'dashboard.stats.overdueMilestones.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: Warning,
    gradient: 'var(--card-gradient-overdue)'
  }
]);

const quickEntries = [
  {
    key: 'applyProject',
    titleKey: 'dashboard.quickEntries.applyProject.title',
    descKey: 'dashboard.quickEntries.applyProject.desc',
    path: '/rpm/project',
    perm: 'rpm:project:list',
    icon: DocumentChecked,
    bg: 'linear-gradient(135deg, #4361ee, #7c3aed)'
  },
  {
    key: 'projectManage',
    titleKey: 'dashboard.quickEntries.projectManage.title',
    descKey: 'dashboard.quickEntries.projectManage.desc',
    path: '/rpm/projectManage',
    perm: 'rpm:project:list',
    icon: FolderOpened,
    bg: 'linear-gradient(135deg, #10b981, #06b6d4)'
  },
  {
    key: 'budgetManage',
    titleKey: 'dashboard.quickEntries.budgetManage.title',
    descKey: 'dashboard.quickEntries.budgetManage.desc',
    path: '/rpm/funding/budgetManage',
    perm: 'rpm:budgetManage:query',
    icon: Coin,
    bg: 'linear-gradient(135deg, #0ea5e9, #6366f1)'
  },
  {
    key: 'budgetExecution',
    titleKey: 'dashboard.quickEntries.budgetExecution.title',
    descKey: 'dashboard.quickEntries.budgetExecution.desc',
    path: '/rpm/funding/budgetExecution',
    perm: 'rpm:budgetExec:list',
    icon: Histogram,
    bg: 'linear-gradient(135deg, #f59e0b, #f97316)'
  },
  {
    key: 'processTrace',
    titleKey: 'dashboard.quickEntries.processTrace.title',
    descKey: 'dashboard.quickEntries.processTrace.desc',
    path: '/rpm/processTrace',
    perm: 'rpm:processRecord:list',
    icon: Timer,
    bg: 'linear-gradient(135deg, #8b5cf6, #d946ef)'
  },
  {
    key: 'achievementPublish',
    titleKey: 'dashboard.quickEntries.achievementPublish.title',
    descKey: 'dashboard.quickEntries.achievementPublish.desc',
    path: '/rpm/achievementPublish',
    perm: 'rpm:achievementPublish:list',
    icon: Collection,
    bg: 'linear-gradient(135deg, #ec4899, #f43f5e)'
  }
];

const allPerm = '*:*:*';
const visibleQuickEntries = computed(() => {
  const perms = userStore.permissions || [];
  return quickEntries.filter((e) => perms.includes(allPerm) || perms.includes(e.perm));
});

const recentTodos = ref<DashboardTodoVO[]>([{ title: t('dashboard.loading'), time: t('dashboard.current'), type: 'info' }]);
const trendMonths = ref(12);
const trendRows = ref<{ month: string; projectCount: number; budgetExecutionAmount: number }[]>([]);
const trendChartRef = ref<HTMLElement>();
let trendChart: echarts.ECharts | null = null;

const formatMoney = (value?: number) => {
  const amount = Number(value ?? 0);
  return new Intl.NumberFormat('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(amount);
};

const goPage = (path: string) => {
  if (/^https?:\/\//i.test(path)) {
    try {
      const url = new URL(path);
      const mappedPath = url.pathname;
      if (url.origin === window.location.origin) {
        router.push(mappedPath + url.search + url.hash);
        return;
      }
    } catch {
      // ignore
    }
    window.location.href = path;
    return;
  }
  router.push(path);
};

const loadDashboardSummary = async () => {
  summaryLoading.value = true;
  try {
    const res = await getDashboardSummary();
    stats.value[0].numericValue = res.data?.totalProjectCount ?? 0;
    stats.value[1].numericValue = res.data?.pendingApprovalCount ?? 0;
    stats.value[2].numericValue = res.data?.inProgressCount ?? 0;
    stats.value[3].numericValue = res.data?.monthNewCount ?? 0;
    stats.value[4].numericValue = Number(res.data?.budgetExecutionTotalAmount ?? 0);
    stats.value[5].numericValue = res.data?.achievementCount ?? 0;
    stats.value[6].numericValue = res.data?.milestoneCount ?? 0;
    stats.value[7].numericValue = res.data?.overdueMilestoneCount ?? 0;
  } catch {
    stats.value.forEach((item) => {
      item.numericValue = 0;
    });
  } finally {
    summaryLoading.value = false;
  }
};

const loadDashboardTodos = async () => {
  try {
    const res = await getDashboardTodos();
    recentTodos.value = (res.data || []).map((item) => localizeDashboardTodo(item));
  } catch {
    recentTodos.value = [{ title: t('dashboard.recentLoadFailed'), time: t('dashboard.current'), type: 'warning' }];
  }
};

const loadDashboardTrends = async () => {
  try {
    const res = await getDashboardTrends(trendMonths.value);
    trendRows.value = (res.data || []).map((item) => ({
      month: item.month,
      projectCount: item.projectCount ?? 0,
      budgetExecutionAmount: Number(item.budgetExecutionAmount ?? 0)
    }));
    renderTrendChart();
  } catch {
    trendRows.value = [];
    renderTrendChart();
  }
};

const renderTrendChart = () => {
  if (!trendChartRef.value) {
    return;
  }
  if (!trendChart) {
    trendChart = echarts.init(trendChartRef.value);
  }
  const months = trendRows.value.map((item) => item.month);
  const projectCounts = trendRows.value.map((item) => item.projectCount);
  const executionAmounts = trendRows.value.map((item) => item.budgetExecutionAmount);
  const initiatedLabel = t('dashboard.chart.legendInitiated');
  const budgetExecutionLabel = t('dashboard.chart.legendBudgetExecution');
  const isDark = document.documentElement.classList.contains('dark');
  const axisColor = isDark ? '#94a3b8' : '#64748b';

  trendChart.setOption(
    {
      tooltip: { trigger: 'axis' },
      legend: { data: [initiatedLabel, budgetExecutionLabel], textStyle: { color: axisColor } },
      grid: { left: 36, right: 36, top: 40, bottom: 30, containLabel: true },
      xAxis: {
        type: 'category',
        data: months,
        axisLine: { lineStyle: { color: axisColor } },
        axisLabel: { color: axisColor }
      },
      yAxis: [
        {
          type: 'value',
          name: initiatedLabel,
          nameTextStyle: { color: axisColor },
          axisLabel: { color: axisColor },
          splitLine: { lineStyle: { type: 'dashed', color: isDark ? '#334155' : '#e2e8f0' } }
        },
        {
          type: 'value',
          name: budgetExecutionLabel,
          nameTextStyle: { color: axisColor },
          axisLabel: {
            color: axisColor,
            formatter: (val: number) => formatMoney(val)
          },
          splitLine: { show: false }
        }
      ],
      series: [
        {
          name: initiatedLabel,
          type: 'line',
          smooth: true,
          symbol: 'circle',
          symbolSize: 6,
          lineStyle: { width: 3, color: '#4361ee' },
          itemStyle: { color: '#4361ee' },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(67, 97, 238, 0.35)' },
              { offset: 1, color: 'rgba(67, 97, 238, 0.02)' }
            ])
          },
          data: projectCounts
        },
        {
          name: budgetExecutionLabel,
          type: 'line',
          smooth: true,
          yAxisIndex: 1,
          symbol: 'circle',
          symbolSize: 6,
          lineStyle: { width: 3, color: '#10b981' },
          itemStyle: { color: '#10b981' },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(16, 185, 129, 0.3)' },
              { offset: 1, color: 'rgba(16, 185, 129, 0.02)' }
            ])
          },
          data: executionAmounts
        }
      ]
    },
    true
  );
};

const onWindowResize = () => {
  trendChart?.resize();
};

onMounted(() => {
  loadDashboardSummary();
  loadDashboardTodos();
  loadDashboardTrends();
  window.addEventListener('resize', onWindowResize);
});

watch(
  () => locale.value,
  () => {
    loadDashboardSummary();
    loadDashboardTodos();
    loadDashboardTrends();
  }
);

onBeforeUnmount(() => {
  window.removeEventListener('resize', onWindowResize);
  trendChart?.dispose();
  trendChart = null;
});
</script>

<style lang="scss" scoped>
.dashboard {
  min-height: calc(100vh - var(--navbar-height, 56px) - var(--tags-view-height, 34px));
  background: transparent;
}

.header-row {
  margin-bottom: 16px;
}

.mb16 {
  margin-bottom: 0;
}

.banner-card {
  border: none;
  border-radius: var(--card-radius, 12px);
  background: var(--brand-gradient, linear-gradient(135deg, #4361ee 0%, #3f8cff 100%));
  color: #fff;
}

.banner-title {
  font-size: 22px;
  font-weight: 600;
  margin-bottom: 8px;
}

.banner-desc {
  opacity: 0.9;
  margin-bottom: 0;
}

.chart-row {
  margin-bottom: 16px;
}

.panel-row {
  margin-bottom: 8px;

  .el-col {
    display: flex;
  }
}

.panel-card {
  border-radius: var(--card-radius, 12px);
  width: 100%;
}

.panel-card--equal {
  flex: 1;
  min-height: 200px;
}

.recent-timeline {
  padding-top: 4px;
}

.trend-chart {
  width: 100%;
  height: 340px;
}

.trend-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

@media (max-width: 991px) {
  .trend-chart {
    height: 260px;
  }

  .banner-card {
    :deep(.el-card__body) {
      padding: 16px;
    }
  }

  .banner-title {
    font-size: 18px;
  }

  .quick-grid {
    grid-template-columns: 1fr;
  }

  .trend-header {
    flex-direction: column;
    align-items: flex-start;
  }
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;

  @media (min-width: 992px) {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

.quick-item {
  padding: 16px;
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: var(--card-radius, 12px);
  cursor: pointer;
  transition: all var(--transition-base, 0.25s ease);
  background: var(--bg-card, #fff);

  &:hover {
    border-color: var(--brand-primary, #4361ee);
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(67, 97, 238, 0.12);
  }

  &__icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 40px;
    height: 40px;
    border-radius: 10px;
    color: #fff;
    margin-bottom: 10px;
  }

  &__title {
    font-weight: 600;
    font-size: 14px;
    color: var(--text-primary, #1e293b);
    margin-bottom: 4px;
  }

  &__desc {
    font-size: 12px;
    color: var(--text-muted, #94a3b8);
  }
}
</style>
