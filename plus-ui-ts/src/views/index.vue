<template>
  <div class="dashboard page-container">
    <el-skeleton :loading="summaryLoading" animated>
      <template #template>
        <div class="bento-grid">
          <el-skeleton-item variant="rect" class="bento-hero" style="height: 100%; min-height: 200px" />
          <el-skeleton-item v-for="i in 2" :key="`kpi-${i}`" variant="rect" class="bento-kpi" style="height: 100%; min-height: 96px" />
          <el-skeleton-item v-for="i in 6" :key="`stat-${i}`" variant="rect" class="bento-stat" style="height: 100%; min-height: 110px" />
          <el-skeleton-item variant="rect" class="bento-chart" style="height: 100%; min-height: 340px" />
          <el-skeleton-item variant="rect" class="bento-todo" style="height: 100%; min-height: 340px" />
        </div>
      </template>
      <template #default>
        <div class="bento-grid">
          <!-- hero 欢迎卡：品牌渐变 + 玻璃高光 -->
          <el-card shadow="never" class="banner-card bento-hero">
            <div class="banner-title">{{ t('dashboard.bannerTitle') }}</div>
            <div class="banner-desc">{{ t('dashboard.bannerDesc') }}</div>
          </el-card>

          <!-- 核心 KPI 大卡 -->
          <stat-card
            v-for="item in heroStats"
            :key="item.key"
            class="bento-kpi"
            size="hero"
            :label="t(item.labelKey)"
            :value="item.numericValue"
            :tip="t(item.tipKey)"
            :icon="item.icon"
            :gradient="item.gradient"
            :animate="item.animate"
            :decimals="item.decimals"
          />

          <!-- 次要指标小卡 -->
          <stat-card
            v-for="item in subStats"
            :key="item.key"
            class="bento-stat"
            :label="t(item.labelKey)"
            :value="item.numericValue"
            :tip="t(item.tipKey)"
            :icon="item.icon"
            :gradient="item.gradient"
            :animate="item.animate"
            :decimals="item.decimals"
          />

          <!-- 趋势图大卡 -->
          <el-card shadow="hover" class="panel-card bento-chart">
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

          <!-- 最近待办 -->
          <el-card shadow="hover" class="panel-card bento-todo">
            <template #header>{{ t('dashboard.recentItemsHeader') }}</template>
            <el-timeline class="recent-timeline">
              <el-timeline-item v-for="todo in recentTodos" :key="todo.title" :type="todo.type" :timestamp="todo.time">
                {{ todo.title }}
              </el-timeline-item>
            </el-timeline>
          </el-card>

          <!-- 快捷入口 -->
          <el-card shadow="hover" class="panel-card bento-quick">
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
        </div>
      </template>
    </el-skeleton>
  </div>
</template>

<script setup name="Index" lang="ts">
import { getDashboardSummary, getDashboardTodos, getDashboardTrends, type DashboardTodoVO } from '@/api/rpm/project';
import { useUserStore } from '@/store/modules/user';
import StatCard from '@/components/Page/StatCard.vue';
import { localizeDashboardTodo } from '@/utils/runtimeMessageI18n';
import { getCssVar, hexToRgba } from '@/utils/theme';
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
    path: '/rpm/apply/project',
    perm: 'rpm:project:list',
    icon: DocumentChecked,
    bg: 'var(--card-gradient-total)'
  },
  {
    key: 'applyUpgrade',
    titleKey: 'dashboard.quickEntries.applyUpgrade.title',
    descKey: 'dashboard.quickEntries.applyUpgrade.desc',
    path: '/rpm/apply/upgrade',
    perm: 'rpm:upgrade:list',
    icon: TrendCharts,
    bg: 'var(--card-gradient-pending)'
  },
  {
    key: 'projectManage',
    titleKey: 'dashboard.quickEntries.projectManage.title',
    descKey: 'dashboard.quickEntries.projectManage.desc',
    path: '/rpm/execution/projectManage',
    perm: 'rpm:project:list',
    icon: FolderOpened,
    bg: 'var(--card-gradient-in-progress)'
  },
  {
    key: 'budgetManage',
    titleKey: 'dashboard.quickEntries.budgetManage.title',
    descKey: 'dashboard.quickEntries.budgetManage.desc',
    path: '/rpm/funding/budgetManage',
    perm: 'rpm:budgetManage:query',
    icon: Coin,
    bg: 'var(--card-gradient-budget)'
  },
  {
    key: 'budgetExecution',
    titleKey: 'dashboard.quickEntries.budgetExecution.title',
    descKey: 'dashboard.quickEntries.budgetExecution.desc',
    path: '/rpm/funding/budgetExecution',
    perm: 'rpm:budgetExec:list',
    icon: Histogram,
    bg: 'var(--card-gradient-pending)'
  },
  {
    key: 'processTrace',
    titleKey: 'dashboard.quickEntries.processTrace.title',
    descKey: 'dashboard.quickEntries.processTrace.desc',
    path: '/rpm/execution/processTrace',
    perm: 'rpm:processRecord:list',
    icon: Timer,
    bg: 'var(--card-gradient-milestone)'
  },
  {
    key: 'achievementPublish',
    titleKey: 'dashboard.quickEntries.achievementPublish.title',
    descKey: 'dashboard.quickEntries.achievementPublish.desc',
    path: '/rpm/achv/achievementPublish',
    perm: 'rpm:achievementPublish:list',
    icon: Collection,
    bg: 'var(--card-gradient-achieved)'
  }
];

const allPerm = '*:*:*';
const visibleQuickEntries = computed(() => {
  const perms = userStore.permissions || [];
  return quickEntries.filter((e) => perms.includes(allPerm) || perms.includes(e.perm));
});

// Bento 布局：前两项（总项目/待审批）为核心 KPI 大卡，其余为次要小卡
const heroStats = computed(() => stats.value.slice(0, 2));
const subStats = computed(() => stats.value.slice(2));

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
    recentTodos.value = [{ title: t('dashboard.recentLoadFailed'), time: t('dashboard.current'), type: 'warning' as const }];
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
  // 颜色全部取自运行时 token：主题色切换 / 暗黑模式自动跟随
  const primaryColor = getCssVar('--el-color-primary', '#4361ee');
  const successColor = getCssVar('--semantic-success', '#10b981');
  const axisColor = getCssVar('--text-secondary', '#64748b');
  const splitColor = getCssVar('--border-light', '#e2e8f0');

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
          splitLine: { lineStyle: { type: 'dashed', color: splitColor } }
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
          lineStyle: { width: 3, color: primaryColor },
          itemStyle: { color: primaryColor },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: hexToRgba(primaryColor, 0.32) },
              { offset: 1, color: hexToRgba(primaryColor, 0.02) }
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
          lineStyle: { width: 3, color: successColor },
          itemStyle: { color: successColor },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: hexToRgba(successColor, 0.28) },
              { offset: 1, color: hexToRgba(successColor, 0.02) }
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

/* ============ Bento Grid：12 列混合跨度布局 ============ */
.bento-grid {
  display: grid;
  grid-template-columns: repeat(12, minmax(0, 1fr));
  gap: var(--spacing-lg, 16px);
  align-items: stretch;

  > * {
    min-width: 0;
  }
}

.bento-hero {
  grid-column: span 8;
  grid-row: span 2;
}

.bento-kpi {
  grid-column: span 4;
}

.bento-stat {
  grid-column: span 2;
}

.bento-chart {
  grid-column: span 8;
}

.bento-todo {
  grid-column: span 4;
}

.bento-quick {
  grid-column: span 12;
}

/* StatCard 在 bento 格内拉伸填满，去掉原底部间距（需高于组件内 .stat-card 的优先级） */
.bento-grid > .bento-kpi,
.bento-grid > .bento-stat {
  margin-bottom: 0;
  height: 100%;
}

/* hero 欢迎卡：品牌渐变 + 玻璃高光 */
.banner-card {
  position: relative;
  border: none;
  border-radius: var(--card-radius, 12px);
  background: var(--brand-gradient, linear-gradient(135deg, #4361ee 0%, #3f8cff 100%));
  color: #fff;
  overflow: hidden;

  // 斜向玻璃高光带，营造质感
  &::before {
    content: '';
    position: absolute;
    inset: 0;
    background: linear-gradient(115deg, rgba(255, 255, 255, 0.22) 0%, rgba(255, 255, 255, 0.06) 42%, transparent 62%);
    pointer-events: none;
  }

  .banner-card{
    border-image-repeat: round;

  }

  :deep(.el-card__body) {
    position: relative;
    display: flex;
    flex-direction: column;
    justify-content: center;
    height: 100%;
  }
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

.panel-card {
  border-radius: var(--card-radius, 12px);
  width: 100%;
}

.recent-timeline {
  padding-top: 4px;
}

/* 待办卡与图表卡同高，内容超出滚动 */
.bento-todo {
  :deep(.el-card__body) {
    max-height: 400px;
    overflow: auto;
  }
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
  transition:
    transform var(--transition-base, 0.25s ease),
    border-color var(--transition-base, 0.25s ease),
    box-shadow var(--transition-base, 0.25s ease);
  background: var(--bg-card, #fff);

  &:hover {
    border-color: var(--el-color-primary);
    transform: translateY(-2px);
    box-shadow: var(--shadow-md);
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

/* ============ 响应式：宽屏 → 平板 → 手机 ============ */
@media (max-width: 1400px) {
  .bento-stat {
    grid-column: span 4;
  }
}

@media (max-width: 991px) {
  // 单列堆叠，顺序即重要性（DOM 序已按重要性排列）
  .bento-hero,
  .bento-kpi,
  .bento-stat,
  .bento-chart,
  .bento-todo,
  .bento-quick {
    grid-column: span 12;
    grid-row: auto;
  }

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
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .trend-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .quick-item:hover {
    transform: none;
  }

  .banner-card {
    :deep(.el-card__body) {
      padding: 16px;
    }
  }
}
</style>
