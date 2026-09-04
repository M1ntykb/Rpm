<template>
  <div class="dashboard page-container">
    <section class="workspace-header" aria-labelledby="workspace-title">
      <div class="workspace-header__content">
        <div class="workspace-header__eyebrow">
          <span class="workspace-header__eyebrow-mark" aria-hidden="true"></span>
          {{ t('dashboard.workspaceEyebrow') }}
        </div>
        <h1 id="workspace-title" class="workspace-header__title">{{ t('dashboard.workspaceTitle') }}</h1>
        <p class="workspace-header__welcome">{{ greetingText }}</p>
        <p class="workspace-header__summary">{{ workspaceSummary }}</p>
        <div class="workspace-header__meta">
          <span v-if="userStore.deptName" class="workspace-header__meta-item">
            <OfficeBuilding aria-hidden="true" />
            {{ userStore.deptName }}
          </span>
          <span class="workspace-header__meta-item">
            <Calendar aria-hidden="true" />
            {{ formattedDate }}
          </span>
          <span class="workspace-header__meta-item">
            <Clock aria-hidden="true" />
            {{ lastUpdatedLabel }}
          </span>
        </div>
      </div>

      <div class="workspace-header__actions">
        <el-button :loading="refreshing" @click="refreshAll">
          <el-icon><Refresh /></el-icon>
          {{ t('dashboard.refresh') }}
        </el-button>
        <el-button v-if="canCreateProject" type="primary" @click="goPage('/rpm/apply/project')">
          <el-icon><Plus /></el-icon>
          {{ t('dashboard.createProject') }}
        </el-button>
      </div>
    </section>

    <section class="dashboard-section" aria-labelledby="dashboard-kpi-title">
      <div class="section-heading section-heading--compact">
        <div>
          <h2 id="dashboard-kpi-title" class="section-heading__title">{{ t('dashboard.kpiTitle') }}</h2>
          <p class="section-heading__desc">{{ t('dashboard.kpiDescription') }}</p>
        </div>
      </div>

      <el-skeleton :loading="summaryLoading" animated>
        <template #template>
          <div class="kpi-grid" :aria-label="t('dashboard.loadingMetricsAria')">
            <div v-for="index in 4" :key="index" class="kpi-skeleton">
              <el-skeleton-item variant="circle" class="kpi-skeleton__icon" />
              <div class="kpi-skeleton__content">
                <el-skeleton-item variant="text" class="kpi-skeleton__label" />
                <el-skeleton-item variant="h1" class="kpi-skeleton__value" />
                <el-skeleton-item variant="text" class="kpi-skeleton__tip" />
              </div>
            </div>
          </div>
        </template>
        <template #default>
          <div class="kpi-grid">
            <stat-card
              v-for="item in mainStats"
              :key="item.key"
              size="hero"
              :label="t(item.labelKey)"
              :value="item.numericValue"
              :tip="t(item.tipKey)"
              :icon="item.icon"
              :tone="item.tone"
              :animate="item.animate"
              :decimals="item.decimals"
            />
          </div>
        </template>
      </el-skeleton>
    </section>

    <section class="workspace-main" :aria-label="t('dashboard.workspaceMainAria')">
      <article class="surface-panel trend-panel" aria-labelledby="trend-panel-title">
        <header class="panel-header panel-header--responsive">
          <div>
            <h2 id="trend-panel-title" class="panel-header__title">{{ t('dashboard.trendTitle') }}</h2>
            <p class="panel-header__desc">{{ t('dashboard.trendDescription') }}</p>
          </div>
          <div class="trend-controls">
            <el-radio-group v-model="trendMetric" size="small" :aria-label="t('dashboard.trendMetricAria')">
              <el-radio-button value="projects">{{ t('dashboard.trendProjects') }}</el-radio-button>
              <el-radio-button value="budget">{{ t('dashboard.trendBudget') }}</el-radio-button>
            </el-radio-group>
            <el-select v-model="trendMonths" size="small" class="trend-period" :aria-label="t('dashboard.periodLabel')">
              <el-option :label="t('dashboard.last6Months')" :value="6" />
              <el-option :label="t('dashboard.last12Months')" :value="12" />
              <el-option :label="t('dashboard.last24Months')" :value="24" />
            </el-select>
          </div>
        </header>

        <div v-loading="trendsLoading" class="panel-body trend-panel__body">
          <el-empty
            v-if="trendsError || trendRows.length === 0"
            :image-size="72"
            :description="trendsError ? t('dashboard.trendLoadFailed') : t('dashboard.trendEmpty')"
          />
          <div
            v-show="!trendsError && trendRows.length > 0"
            ref="trendChartRef"
            class="trend-chart"
            role="img"
            :aria-label="trendChartAriaLabel"
          ></div>
        </div>
      </article>

      <article class="surface-panel todo-panel" aria-labelledby="todo-panel-title">
        <header class="panel-header">
          <div>
            <div class="panel-header__title-row">
              <h2 id="todo-panel-title" class="panel-header__title">{{ t('dashboard.recentItemsHeader') }}</h2>
              <span v-if="recentTodos.length" class="todo-count">{{ recentTodos.length }}</span>
            </div>
            <p class="panel-header__desc">{{ t('dashboard.todoDescription') }}</p>
          </div>
        </header>

        <div v-loading="todosLoading" class="panel-body todo-panel__body" aria-live="polite">
          <el-empty
            v-if="todosError || recentTodos.length === 0"
            :image-size="64"
            :description="todosError ? t('dashboard.recentLoadFailed') : t('dashboard.todoEmpty')"
          />
          <ul v-else class="todo-list">
            <li v-for="(todo, index) in recentTodos" :key="todo.title + '-' + index" class="todo-item">
              <span class="todo-item__status" :class="'is-' + todo.type" aria-hidden="true"></span>
              <div class="todo-item__content">
                <p class="todo-item__title">{{ todo.title }}</p>
                <time class="todo-item__time">{{ todo.time }}</time>
              </div>
            </li>
          </ul>
        </div>
      </article>
    </section>

    <section class="surface-panel overview-panel" aria-labelledby="overview-panel-title">
      <header class="panel-header panel-header--inline">
        <div>
          <h2 id="overview-panel-title" class="panel-header__title">{{ t('dashboard.overviewTitle') }}</h2>
          <p class="panel-header__desc">{{ t('dashboard.overviewDescription') }}</p>
        </div>
      </header>

      <div class="overview-grid">
        <div v-for="item in secondaryStats" :key="item.key" class="overview-item">
          <div class="overview-item__icon" :class="'tone-' + item.tone" aria-hidden="true">
            <el-icon><component :is="item.icon" /></el-icon>
          </div>
          <div class="overview-item__content">
            <p class="overview-item__label">{{ t(item.labelKey) }}</p>
            <p class="overview-item__value">{{ formatSecondaryValue(item) }}</p>
            <p class="overview-item__tip">{{ t(item.tipKey) }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="surface-panel quick-panel" aria-labelledby="quick-panel-title">
      <header class="panel-header panel-header--inline">
        <div>
          <h2 id="quick-panel-title" class="panel-header__title">{{ t('dashboard.quickAccessHeader') }}</h2>
          <p class="panel-header__desc">{{ t('dashboard.quickDescription') }}</p>
        </div>
      </header>

      <el-empty v-if="visibleQuickEntries.length === 0" :image-size="64" :description="t('dashboard.quickEmpty')" />
      <div v-else class="quick-actions">
        <button v-for="entry in visibleQuickEntries" :key="entry.key" type="button" class="quick-action" @click="goPage(entry.path)">
          <span class="quick-action__icon" :class="'tone-' + entry.tone" aria-hidden="true">
            <el-icon><component :is="entry.icon" /></el-icon>
          </span>
          <span class="quick-action__copy">
            <span class="quick-action__title">{{ t(entry.titleKey) }}</span>
            <span class="quick-action__desc">{{ t(entry.descKey) }}</span>
          </span>
          <el-icon class="quick-action__arrow" aria-hidden="true"><ArrowRight /></el-icon>
        </button>
      </div>
    </section>
  </div>
</template>

<script setup name="Index" lang="ts">
import StatCard from '@/components/Page/StatCard.vue';
import { getDashboardSummary, getDashboardTodos, getDashboardTrends, type DashboardTodoVO } from '@/api/rpm/project';
import { useUserStore } from '@/store/modules/user';
import { localizeDashboardTodo } from '@/utils/runtimeMessageI18n';
import { getCssVar, hexToRgba } from '@/utils/theme';
import {
  ArrowRight,
  Calendar,
  Clock,
  Collection,
  Coin,
  DocumentChecked,
  Flag,
  FolderOpened,
  Histogram,
  Money,
  OfficeBuilding,
  Opportunity,
  Plus,
  Refresh,
  Timer,
  TrendCharts,
  Warning
} from '@element-plus/icons-vue';
import * as echarts from 'echarts';
import type { Component } from 'vue';
import { useI18n } from 'vue-i18n';

type StatTone = 'primary' | 'success' | 'warning' | 'danger' | 'info';
type TrendMetric = 'projects' | 'budget';

interface DashboardStat {
  key: string;
  labelKey: string;
  tipKey: string;
  numericValue: number;
  animate: boolean;
  decimals: number;
  icon: Component;
  tone: StatTone;
}

interface QuickEntry {
  key: string;
  titleKey: string;
  descKey: string;
  path: string;
  perm: string;
  icon: Component;
  tone: StatTone;
}

const router = useRouter();
const userStore = useUserStore();
const { t, locale } = useI18n();

const summaryLoading = ref(true);
const todosLoading = ref(true);
const trendsLoading = ref(true);
const todosError = ref(false);
const trendsError = ref(false);
const refreshing = ref(false);
const lastUpdated = ref<Date | null>(null);

const stats = ref<DashboardStat[]>([
  {
    key: 'totalProjects',
    labelKey: 'dashboard.stats.totalProjects.label',
    tipKey: 'dashboard.stats.totalProjects.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: FolderOpened,
    tone: 'primary'
  },
  {
    key: 'pendingApproval',
    labelKey: 'dashboard.stats.pendingApproval.label',
    tipKey: 'dashboard.stats.pendingApproval.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: DocumentChecked,
    tone: 'warning'
  },
  {
    key: 'inProgress',
    labelKey: 'dashboard.stats.inProgress.label',
    tipKey: 'dashboard.stats.inProgress.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: Opportunity,
    tone: 'success'
  },
  {
    key: 'newThisMonth',
    labelKey: 'dashboard.stats.newThisMonth.label',
    tipKey: 'dashboard.stats.newThisMonth.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: TrendCharts,
    tone: 'primary'
  },
  {
    key: 'budgetExecutionTotal',
    labelKey: 'dashboard.stats.budgetExecutionTotal.label',
    tipKey: 'dashboard.stats.budgetExecutionTotal.tip',
    numericValue: 0,
    animate: true,
    decimals: 2,
    icon: Money,
    tone: 'success'
  },
  {
    key: 'achievementsTotal',
    labelKey: 'dashboard.stats.achievementsTotal.label',
    tipKey: 'dashboard.stats.achievementsTotal.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: Collection,
    tone: 'info'
  },
  {
    key: 'milestonesTotal',
    labelKey: 'dashboard.stats.milestonesTotal.label',
    tipKey: 'dashboard.stats.milestonesTotal.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: Flag,
    tone: 'primary'
  },
  {
    key: 'overdueMilestones',
    labelKey: 'dashboard.stats.overdueMilestones.label',
    tipKey: 'dashboard.stats.overdueMilestones.tip',
    numericValue: 0,
    animate: true,
    decimals: 0,
    icon: Warning,
    tone: 'danger'
  }
]);

const quickEntries: QuickEntry[] = [
  {
    key: 'applyProject',
    titleKey: 'dashboard.quickEntries.applyProject.title',
    descKey: 'dashboard.quickEntries.applyProject.desc',
    path: '/rpm/apply/project',
    perm: 'rpm:project:list',
    icon: DocumentChecked,
    tone: 'primary'
  },
  {
    key: 'applyUpgrade',
    titleKey: 'dashboard.quickEntries.applyUpgrade.title',
    descKey: 'dashboard.quickEntries.applyUpgrade.desc',
    path: '/rpm/apply/upgrade',
    perm: 'rpm:upgrade:list',
    icon: TrendCharts,
    tone: 'info'
  },
  {
    key: 'projectManage',
    titleKey: 'dashboard.quickEntries.projectManage.title',
    descKey: 'dashboard.quickEntries.projectManage.desc',
    path: '/rpm/execution/projectManage',
    perm: 'rpm:project:list',
    icon: FolderOpened,
    tone: 'success'
  },
  {
    key: 'budgetManage',
    titleKey: 'dashboard.quickEntries.budgetManage.title',
    descKey: 'dashboard.quickEntries.budgetManage.desc',
    path: '/rpm/funding/budgetManage',
    perm: 'rpm:budgetManage:query',
    icon: Coin,
    tone: 'warning'
  },
  {
    key: 'budgetExecution',
    titleKey: 'dashboard.quickEntries.budgetExecution.title',
    descKey: 'dashboard.quickEntries.budgetExecution.desc',
    path: '/rpm/funding/budgetExecution',
    perm: 'rpm:budgetExec:list',
    icon: Histogram,
    tone: 'primary'
  },
  {
    key: 'processTrace',
    titleKey: 'dashboard.quickEntries.processTrace.title',
    descKey: 'dashboard.quickEntries.processTrace.desc',
    path: '/rpm/execution/processTrace',
    perm: 'rpm:processRecord:list',
    icon: Timer,
    tone: 'info'
  },
  {
    key: 'achievementPublish',
    titleKey: 'dashboard.quickEntries.achievementPublish.title',
    descKey: 'dashboard.quickEntries.achievementPublish.desc',
    path: '/rpm/achv/achievementPublish',
    perm: 'rpm:achievementPublish:list',
    icon: Collection,
    tone: 'success'
  }
];

const allPerm = '*:*:*';
const visibleQuickEntries = computed(() => {
  const permissions = userStore.permissions || [];
  return quickEntries.filter((entry) => permissions.includes(allPerm) || permissions.includes(entry.perm));
});
const canCreateProject = computed(() => visibleQuickEntries.value.some((entry) => entry.key === 'applyProject'));

const statByKey = (key: string) => stats.value.find((item) => item.key === key);
const mainStats = computed(() =>
  ['totalProjects', 'inProgress', 'pendingApproval', 'overdueMilestones']
    .map((key) => statByKey(key))
    .filter((item): item is DashboardStat => Boolean(item))
);
const secondaryStats = computed(() =>
  ['newThisMonth', 'budgetExecutionTotal', 'achievementsTotal', 'milestonesTotal']
    .map((key) => statByKey(key))
    .filter((item): item is DashboardStat => Boolean(item))
);

const recentTodos = ref<DashboardTodoVO[]>([]);
const trendMonths = ref<6 | 12 | 24>(12);
const trendMetric = ref<TrendMetric>('projects');
const trendRows = ref<{ month: string; projectCount: number; budgetExecutionAmount: number }[]>([]);
const trendChartRef = ref<HTMLDivElement>();
let trendChart: echarts.ECharts | null = null;
let trendResizeObserver: ResizeObserver | null = null;

const localeCode = computed(() => (locale.value.toLowerCase().startsWith('zh') ? 'zh-CN' : 'en-US'));
const userDisplayName = computed(() => userStore.nickname || userStore.name || t('dashboard.defaultUser'));
const formattedDate = computed(() =>
  new Intl.DateTimeFormat(localeCode.value, {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    weekday: 'long'
  }).format(new Date())
);
const greetingText = computed(() => {
  const hour = new Date().getHours();
  const key = hour < 12 ? 'dashboard.greetingMorning' : hour < 18 ? 'dashboard.greetingAfternoon' : 'dashboard.greetingEvening';
  return t(key, { name: userDisplayName.value });
});
const workspaceSummary = computed(() =>
  t('dashboard.workspaceSummary', {
    pending: statByKey('pendingApproval')?.numericValue ?? 0,
    overdue: statByKey('overdueMilestones')?.numericValue ?? 0
  })
);
const lastUpdatedLabel = computed(() => {
  if (!lastUpdated.value) {
    return t('dashboard.notUpdated');
  }
  const time = new Intl.DateTimeFormat(localeCode.value, { hour: '2-digit', minute: '2-digit' }).format(lastUpdated.value);
  return t('dashboard.lastUpdated', { time });
});
const trendChartAriaLabel = computed(() => (trendMetric.value === 'projects' ? t('dashboard.chartAriaProjects') : t('dashboard.chartAriaBudget')));

const formatMoney = (value?: number) => {
  const amount = Number(value ?? 0);
  return new Intl.NumberFormat(localeCode.value, { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(amount);
};

const formatSecondaryValue = (item: DashboardStat) => {
  if (item.key === 'budgetExecutionTotal') {
    return new Intl.NumberFormat(localeCode.value, {
      notation: 'compact',
      maximumFractionDigits: 2
    }).format(item.numericValue);
  }
  return new Intl.NumberFormat(localeCode.value).format(item.numericValue);
};

const goPage = (path: string) => {
  if (/^https?:\/\//i.test(path)) {
    try {
      const url = new URL(path);
      if (url.origin === window.location.origin) {
        router.push(url.pathname + url.search + url.hash);
        return;
      }
    } catch {
      // Invalid external URL falls back to a normal location change.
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
    const data = res.data;
    const values: Record<string, number> = {
      totalProjects: data?.totalProjectCount ?? 0,
      pendingApproval: data?.pendingApprovalCount ?? 0,
      inProgress: data?.inProgressCount ?? 0,
      newThisMonth: data?.monthNewCount ?? 0,
      budgetExecutionTotal: Number(data?.budgetExecutionTotalAmount ?? 0),
      achievementsTotal: data?.achievementCount ?? 0,
      milestonesTotal: data?.milestoneCount ?? 0,
      overdueMilestones: data?.overdueMilestoneCount ?? 0
    };
    stats.value.forEach((item) => {
      item.numericValue = values[item.key] ?? 0;
    });
  } catch {
    stats.value.forEach((item) => {
      item.numericValue = 0;
    });
  } finally {
    summaryLoading.value = false;
  }
};

const loadDashboardTodos = async () => {
  todosLoading.value = true;
  todosError.value = false;
  try {
    const res = await getDashboardTodos();
    recentTodos.value = (res.data || []).map((item) => localizeDashboardTodo(item));
  } catch {
    recentTodos.value = [];
    todosError.value = true;
  } finally {
    todosLoading.value = false;
  }
};

const loadDashboardTrends = async () => {
  trendsLoading.value = true;
  trendsError.value = false;
  try {
    const res = await getDashboardTrends(trendMonths.value);
    trendRows.value = (res.data || []).map((item) => ({
      month: item.month,
      projectCount: item.projectCount ?? 0,
      budgetExecutionAmount: Number(item.budgetExecutionAmount ?? 0)
    }));
  } catch {
    trendRows.value = [];
    trendsError.value = true;
  } finally {
    trendsLoading.value = false;
    await nextTick();
    renderTrendChart();
  }
};

const renderTrendChart = () => {
  if (!trendChartRef.value || trendRows.value.length === 0 || trendsError.value) {
    trendChart?.clear();
    return;
  }
  if (!trendChart) {
    trendChart = echarts.init(trendChartRef.value);
  }

  const isBudget = trendMetric.value === 'budget';
  const primaryColor = getCssVar('--el-color-primary', '#2563eb');
  const successColor = getCssVar('--semantic-success', '#16a34a');
  const textColor = getCssVar('--text-secondary', '#64748b');
  const splitColor = getCssVar('--border-light', '#e5e7eb');
  const seriesColor = isBudget ? successColor : primaryColor;
  const data = trendRows.value.map((item) => (isBudget ? item.budgetExecutionAmount : item.projectCount));
  const seriesName = isBudget ? t('dashboard.chart.legendBudgetExecution') : t('dashboard.chart.legendInitiated');

  trendChart.setOption(
    {
      animationDuration: 500,
      aria: { enabled: true },
      tooltip: {
        trigger: 'axis',
        backgroundColor: getCssVar('--bg-tooltip', '#0f172a'),
        borderWidth: 0,
        textStyle: { color: '#ffffff' },
        valueFormatter: (value: unknown) => (isBudget ? formatMoney(Number(value)) : new Intl.NumberFormat(localeCode.value).format(Number(value)))
      },
      grid: { left: 12, right: 16, top: 18, bottom: 4, containLabel: true },
      xAxis: {
        type: 'category',
        data: trendRows.value.map((item) => item.month),
        boundaryGap: !isBudget,
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: { color: textColor, margin: 14 }
      },
      yAxis: {
        type: 'value',
        minInterval: isBudget ? undefined : 1,
        axisLine: { show: false },
        axisTick: { show: false },
        axisLabel: {
          color: textColor,
          formatter: (value: number) =>
            isBudget
              ? new Intl.NumberFormat(localeCode.value, { notation: 'compact', maximumFractionDigits: 1 }).format(value)
              : new Intl.NumberFormat(localeCode.value).format(value)
        },
        splitLine: { lineStyle: { color: splitColor, type: 'dashed' } }
      },
      series: isBudget
        ? [
            {
              name: seriesName,
              type: 'line',
              smooth: true,
              symbol: 'circle',
              symbolSize: 6,
              showSymbol: false,
              lineStyle: { color: seriesColor, width: 3 },
              itemStyle: { color: seriesColor },
              areaStyle: {
                color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
                  { offset: 0, color: hexToRgba(seriesColor, 0.18) },
                  { offset: 1, color: hexToRgba(seriesColor, 0.01) }
                ])
              },
              data
            }
          ]
        : [
            {
              name: seriesName,
              type: 'bar',
              barMaxWidth: 28,
              itemStyle: { color: seriesColor, borderRadius: [6, 6, 0, 0] },
              emphasis: { itemStyle: { color: getCssVar('--el-color-primary-light-3', '#60a5fa') } },
              data
            }
          ]
    },
    true
  );
};

const refreshAll = async () => {
  refreshing.value = true;
  await Promise.all([loadDashboardSummary(), loadDashboardTodos(), loadDashboardTrends()]);
  lastUpdated.value = new Date();
  refreshing.value = false;
};

onMounted(async () => {
  await refreshAll();
  if (trendChartRef.value && typeof ResizeObserver !== 'undefined') {
    trendResizeObserver = new ResizeObserver(() => trendChart?.resize());
    trendResizeObserver.observe(trendChartRef.value);
  }
});

watch(trendMonths, () => {
  loadDashboardTrends();
});

watch(trendMetric, async () => {
  await nextTick();
  renderTrendChart();
});

watch(
  () => locale.value,
  async () => {
    await refreshAll();
    renderTrendChart();
  }
);

onBeforeUnmount(() => {
  trendResizeObserver?.disconnect();
  trendChart?.dispose();
  trendChart = null;
});
</script>

<style lang="scss" scoped>
.dashboard {
  --dashboard-panel-border: color-mix(in srgb, var(--border-light, #e5e7eb) 88%, transparent);
  --dashboard-panel-bg: var(--bg-card, #ffffff);
  min-height: calc(100vh - var(--navbar-height, 56px) - var(--tags-view-height, 34px));
  max-width: 1680px;
  margin: 0 auto;
  display: grid;
  gap: 18px;
  font-family: 'HarmonyOS Sans SC', 'MiSans', 'PingFang SC', 'Microsoft YaHei', sans-serif;
}

.workspace-header {
  position: relative;
  isolation: isolate;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 32px;
  min-height: 184px;
  padding: 30px 32px;
  overflow: hidden;
  border: 1px solid var(--dashboard-panel-border);
  border-radius: 14px;
  background:
    radial-gradient(circle at 92% 18%, color-mix(in srgb, var(--el-color-primary) 13%, transparent) 0, transparent 28%),
    linear-gradient(135deg, color-mix(in srgb, var(--el-color-primary) 5%, var(--dashboard-panel-bg)) 0%, var(--dashboard-panel-bg) 58%);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.04);
  animation: dashboard-enter 0.45s ease-out both;

  &::after {
    content: '';
    position: absolute;
    z-index: -1;
    right: 44px;
    bottom: -72px;
    width: 220px;
    height: 220px;
    border: 36px solid color-mix(in srgb, var(--el-color-primary) 6%, transparent);
    border-radius: 50%;
  }

  &__content {
    max-width: 780px;
  }

  &__eyebrow {
    display: flex;
    align-items: center;
    gap: 9px;
    margin-bottom: 10px;
    color: var(--el-color-primary);
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.12em;
    text-transform: uppercase;
  }

  &__eyebrow-mark {
    width: 18px;
    height: 2px;
    background: currentColor;
  }

  &__title {
    margin: 0;
    color: var(--text-primary, #0f172a);
    font-size: clamp(26px, 3vw, 38px);
    font-weight: 720;
    letter-spacing: -0.035em;
    line-height: 1.18;
  }

  &__welcome {
    margin: 15px 0 4px;
    color: var(--text-primary, #0f172a);
    font-size: 16px;
    font-weight: 600;
  }

  &__summary {
    margin: 0;
    color: var(--text-secondary, #64748b);
    font-size: 14px;
    line-height: 1.7;
  }

  &__meta {
    display: flex;
    flex-wrap: wrap;
    gap: 10px 22px;
    margin-top: 18px;
    color: var(--text-secondary, #64748b);
    font-size: 12px;
  }

  &__meta-item {
    display: inline-flex;
    align-items: center;
    gap: 7px;

    svg {
      width: 15px;
      height: 15px;
      color: var(--text-muted, #94a3b8);
    }
  }

  &__actions {
    display: flex;
    flex-shrink: 0;
    gap: 10px;
  }
}

.dashboard-section {
  display: grid;
  gap: 12px;
}

.section-heading,
.panel-header {
  &__title {
    margin: 0;
    color: var(--text-primary, #0f172a);
    font-size: 16px;
    font-weight: 680;
    letter-spacing: -0.012em;
    line-height: 1.4;
  }

  &__desc {
    margin: 4px 0 0;
    color: var(--text-secondary, #64748b);
    font-size: 12px;
    line-height: 1.6;
  }
}

.section-heading--compact {
  padding: 0 2px;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.kpi-skeleton {
  display: flex;
  align-items: center;
  gap: 18px;
  min-height: 138px;
  padding: 22px;
  border: 1px solid var(--dashboard-panel-border);
  border-radius: 12px;
  background: var(--dashboard-panel-bg);

  &__icon {
    flex: 0 0 52px;
    width: 52px;
    height: 52px;
  }

  &__content {
    flex: 1;
  }

  &__label,
  &__tip {
    width: 70%;
  }

  &__value {
    width: 45%;
    margin: 8px 0;
  }
}

.surface-panel {
  min-width: 0;
  border: 1px solid var(--dashboard-panel-border);
  border-radius: 12px;
  background: var(--dashboard-panel-bg);
  box-shadow: 0 1px 2px rgba(15, 23, 42, 0.035);
  animation: dashboard-rise 0.5s 0.08s ease-out both;
}

.workspace-main {
  display: grid;
  grid-template-columns: minmax(0, 1.8fr) minmax(320px, 0.9fr);
  gap: 18px;
  align-items: stretch;
}

.panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  padding: 19px 22px 16px;
  border-bottom: 1px solid var(--dashboard-panel-border);

  &--responsive {
    align-items: center;
  }

  &--inline {
    border-bottom: none;
    padding-bottom: 8px;
  }

  &__title-row {
    display: flex;
    align-items: center;
    gap: 9px;
  }
}

.panel-body {
  min-height: 0;
}

.trend-controls {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.trend-period {
  width: 116px;
}

.trend-panel__body {
  min-height: 344px;
  padding: 10px 14px 16px;
}

.trend-chart {
  width: 100%;
  height: 318px;
}

.todo-panel__body {
  min-height: 344px;
  max-height: 394px;
  overflow: auto;
}

.todo-count {
  min-width: 23px;
  padding: 2px 7px;
  border-radius: 6px;
  background: color-mix(in srgb, var(--el-color-primary) 10%, transparent);
  color: var(--el-color-primary);
  font-size: 12px;
  font-weight: 700;
  line-height: 19px;
  text-align: center;
}

.todo-list {
  margin: 0;
  padding: 4px 20px 12px;
  list-style: none;
}

.todo-item {
  position: relative;
  display: grid;
  grid-template-columns: 10px minmax(0, 1fr);
  gap: 13px;
  padding: 16px 2px;
  border-bottom: 1px solid color-mix(in srgb, var(--border-light, #e5e7eb) 70%, transparent);

  &:last-child {
    border-bottom: 0;
  }

  &__status {
    width: 8px;
    height: 8px;
    margin-top: 6px;
    border-radius: 50%;
    background: var(--semantic-info, #64748b);
    box-shadow: 0 0 0 4px color-mix(in srgb, var(--semantic-info, #64748b) 10%, transparent);

    &.is-primary {
      background: var(--el-color-primary);
      box-shadow: 0 0 0 4px color-mix(in srgb, var(--el-color-primary) 10%, transparent);
    }

    &.is-success {
      background: var(--semantic-success, #16a34a);
      box-shadow: 0 0 0 4px color-mix(in srgb, var(--semantic-success, #16a34a) 10%, transparent);
    }

    &.is-warning {
      background: var(--semantic-warning, #d97706);
      box-shadow: 0 0 0 4px color-mix(in srgb, var(--semantic-warning, #d97706) 10%, transparent);
    }

    &.is-danger {
      background: var(--semantic-danger, #dc2626);
      box-shadow: 0 0 0 4px color-mix(in srgb, var(--semantic-danger, #dc2626) 10%, transparent);
    }
  }

  &__title {
    margin: 0;
    color: var(--text-primary, #0f172a);
    font-size: 13px;
    font-weight: 560;
    line-height: 1.55;
  }

  &__time {
    display: block;
    margin-top: 5px;
    color: var(--text-muted, #94a3b8);
    font-size: 12px;
  }
}

.overview-panel,
.quick-panel {
  padding-bottom: 18px;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  padding: 8px 22px 4px;
}

.overview-item {
  display: flex;
  align-items: flex-start;
  gap: 13px;
  min-width: 0;
  padding: 10px 20px;
  border-right: 1px solid var(--dashboard-panel-border);

  &:first-child {
    padding-left: 0;
  }

  &:last-child {
    padding-right: 0;
    border-right: 0;
  }

  &__icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    flex: 0 0 36px;
    width: 36px;
    height: 36px;
    border-radius: 9px;
    background: color-mix(in srgb, var(--el-color-primary) 9%, transparent);
    color: var(--el-color-primary);
  }

  &__content {
    min-width: 0;
  }

  &__label,
  &__value,
  &__tip {
    margin: 0;
  }

  &__label {
    color: var(--text-secondary, #64748b);
    font-size: 12px;
  }

  &__value {
    margin-top: 3px;
    color: var(--text-primary, #0f172a);
    font-size: 22px;
    font-weight: 680;
    letter-spacing: -0.025em;
    line-height: 1.3;
  }

  &__tip {
    margin-top: 3px;
    overflow: hidden;
    color: var(--text-muted, #94a3b8);
    font-size: 11px;
    text-overflow: ellipsis;
    white-space: nowrap;
  }
}

.tone-success {
  --item-tone: var(--semantic-success, #16a34a);
}

.tone-warning {
  --item-tone: var(--semantic-warning, #d97706);
}

.tone-danger {
  --item-tone: var(--semantic-danger, #dc2626);
}

.tone-info {
  --item-tone: var(--semantic-info, #6366f1);
}

.overview-item__icon.tone-success,
.overview-item__icon.tone-warning,
.overview-item__icon.tone-danger,
.overview-item__icon.tone-info {
  background: color-mix(in srgb, var(--item-tone) 9%, transparent);
  color: var(--item-tone);
}

.quick-actions {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  padding: 8px 22px 4px;
}

.quick-action {
  display: grid;
  grid-template-columns: 42px minmax(0, 1fr) 18px;
  align-items: center;
  gap: 12px;
  min-height: 82px;
  padding: 13px 14px;
  border: 1px solid var(--dashboard-panel-border);
  border-radius: 10px;
  background: color-mix(in srgb, var(--bg-elevated, #f8fafc) 60%, var(--dashboard-panel-bg));
  color: inherit;
  font: inherit;
  text-align: left;
  cursor: pointer;
  transition:
    border-color var(--transition-fast, 0.2s ease),
    background-color var(--transition-fast, 0.2s ease),
    box-shadow var(--transition-fast, 0.2s ease);

  &:hover {
    border-color: color-mix(in srgb, var(--el-color-primary) 38%, var(--border-light, #e5e7eb));
    background: color-mix(in srgb, var(--el-color-primary) 3.5%, var(--dashboard-panel-bg));
    box-shadow: 0 7px 18px rgba(15, 23, 42, 0.06);

    .quick-action__arrow {
      color: var(--el-color-primary);
      transform: translateX(3px);
    }
  }

  &:focus-visible {
    outline: 2px solid var(--el-color-primary);
    outline-offset: 2px;
  }

  &__icon {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    width: 42px;
    height: 42px;
    border-radius: 10px;
    background: color-mix(in srgb, var(--el-color-primary) 9%, transparent);
    color: var(--el-color-primary);
    font-size: 19px;

    &.tone-success,
    &.tone-warning,
    &.tone-danger,
    &.tone-info {
      background: color-mix(in srgb, var(--item-tone) 9%, transparent);
      color: var(--item-tone);
    }
  }

  &__copy {
    min-width: 0;
  }

  &__title,
  &__desc {
    display: block;
  }

  &__title {
    color: var(--text-primary, #0f172a);
    font-size: 13px;
    font-weight: 650;
  }

  &__desc {
    display: -webkit-box;
    margin-top: 4px;
    overflow: hidden;
    color: var(--text-secondary, #64748b);
    font-size: 11px;
    line-height: 1.45;
    -webkit-box-orient: vertical;
    -webkit-line-clamp: 2;
  }

  &__arrow {
    color: var(--text-muted, #94a3b8);
    transition:
      color var(--transition-fast, 0.2s ease),
      transform var(--transition-fast, 0.2s ease);
  }
}

:deep(.el-loading-mask) {
  background-color: color-mix(in srgb, var(--dashboard-panel-bg) 82%, transparent);
}

:deep(.el-empty) {
  min-height: 260px;
  padding: 24px 0;
}

:deep(.el-empty__description p) {
  color: var(--text-secondary, #64748b);
  font-size: 12px;
}

@keyframes dashboard-enter {
  from {
    opacity: 0;
    transform: translateY(7px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes dashboard-rise {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 1280px) {
  .kpi-grid,
  .overview-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .overview-item {
    border-bottom: 1px solid var(--dashboard-panel-border);

    &:nth-child(2) {
      border-right: 0;
      padding-right: 0;
    }

    &:nth-child(3) {
      padding-left: 0;
      border-bottom: 0;
    }

    &:nth-child(4) {
      padding-right: 0;
      border-right: 0;
      border-bottom: 0;
    }
  }

  .quick-actions {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 991px) {
  .workspace-header {
    flex-direction: column;
    min-height: auto;
    padding: 24px;

    &__actions {
      width: 100%;
    }
  }

  .workspace-main {
    grid-template-columns: minmax(0, 1fr);
  }

  .quick-actions {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 767px) {
  .dashboard {
    gap: 14px;
  }

  .workspace-header {
    gap: 22px;
    padding: 21px 18px;
    border-radius: 12px;

    &__title {
      font-size: 26px;
    }

    &__welcome {
      font-size: 15px;
    }

    &__meta {
      flex-direction: column;
      gap: 8px;
    }

    &__actions {
      display: grid;
      grid-template-columns: 1fr 1fr;

      :deep(.el-button) {
        width: 100%;
        margin-left: 0;
      }
    }
  }

  .kpi-grid,
  .overview-grid,
  .quick-actions {
    grid-template-columns: minmax(0, 1fr);
  }

  .panel-header {
    padding: 17px 16px 14px;

    &--responsive {
      align-items: flex-start;
      flex-direction: column;
    }
  }

  .trend-controls {
    width: 100%;
    align-items: stretch;
    flex-direction: column;

    :deep(.el-radio-group) {
      display: grid;
      grid-template-columns: 1fr 1fr;
    }

    :deep(.el-radio-button__inner) {
      width: 100%;
    }
  }

  .trend-period {
    width: 100%;
  }

  .trend-panel__body {
    min-height: 300px;
    padding-inline: 6px;
  }

  .trend-chart {
    height: 286px;
  }

  .todo-panel__body {
    min-height: 280px;
  }

  .todo-list {
    padding-inline: 16px;
  }

  .overview-grid,
  .quick-actions {
    padding-inline: 16px;
  }

  .overview-item,
  .overview-item:first-child,
  .overview-item:nth-child(2),
  .overview-item:nth-child(3),
  .overview-item:nth-child(4) {
    padding: 13px 0;
    border-right: 0;
    border-bottom: 1px solid var(--dashboard-panel-border);
  }

  .overview-item:last-child {
    border-bottom: 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .workspace-header,
  .surface-panel {
    animation: none;
  }

  .quick-action,
  .quick-action__arrow {
    transition: none;
  }
}
</style>
