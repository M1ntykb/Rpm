<template>
  <div class="dashboard">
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
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">{{ t(item.labelKey) }}</div>
          <div class="stat-value">{{ item.value }}</div>
          <div class="stat-tip">{{ t(item.tipKey) }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="12">
        <el-card shadow="hover" class="panel-card">
          <template #header>{{ t('dashboard.quickAccessHeader') }}</template>
          <div class="quick-grid">
            <div v-for="entry in visibleQuickEntries" :key="entry.key" class="quick-item" @click="goPage(entry.path)">
              <div class="quick-title">{{ t(entry.titleKey) }}</div>
              <div class="quick-desc">{{ t(entry.descKey) }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="12">
        <el-card shadow="hover" class="panel-card">
          <template #header>{{ t('dashboard.recentItemsHeader') }}</template>
          <el-timeline>
            <el-timeline-item v-for="todo in recentTodos" :key="todo.title" :type="todo.type" :timestamp="todo.time">
              {{ todo.title }}
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="24">
        <el-card shadow="hover" class="panel-card mt16">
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
  </div>
</template>

<script setup name="Index" lang="ts">
import { getDashboardSummary, getDashboardTodos, getDashboardTrends, type DashboardTodoVO } from '@/api/rpm/project';
import { useUserStore } from '@/store/modules/user';
import * as echarts from 'echarts';
import { useI18n } from 'vue-i18n';

const router = useRouter();
const userStore = useUserStore();
const { t, locale } = useI18n();

const stats = ref([
  { key: 'totalProjects', labelKey: 'dashboard.stats.totalProjects.label', tipKey: 'dashboard.stats.totalProjects.tip', value: '--' },
  { key: 'pendingApproval', labelKey: 'dashboard.stats.pendingApproval.label', tipKey: 'dashboard.stats.pendingApproval.tip', value: '--' },
  { key: 'inProgress', labelKey: 'dashboard.stats.inProgress.label', tipKey: 'dashboard.stats.inProgress.tip', value: '--' },
  { key: 'newThisMonth', labelKey: 'dashboard.stats.newThisMonth.label', tipKey: 'dashboard.stats.newThisMonth.tip', value: '--' },
  { key: 'budgetExecutionTotal', labelKey: 'dashboard.stats.budgetExecutionTotal.label', tipKey: 'dashboard.stats.budgetExecutionTotal.tip', value: '--' },
  { key: 'achievementsTotal', labelKey: 'dashboard.stats.achievementsTotal.label', tipKey: 'dashboard.stats.achievementsTotal.tip', value: '--' },
  { key: 'milestonesTotal', labelKey: 'dashboard.stats.milestonesTotal.label', tipKey: 'dashboard.stats.milestonesTotal.tip', value: '--' },
  { key: 'overdueMilestones', labelKey: 'dashboard.stats.overdueMilestones.label', tipKey: 'dashboard.stats.overdueMilestones.tip', value: '--' }
]);

const quickEntries = [
  { key: 'applyProject', titleKey: 'dashboard.quickEntries.applyProject.title', descKey: 'dashboard.quickEntries.applyProject.desc', path: '/rpm/project', perm: 'rpm:project:list' },
  {
    key: 'projectPortfolio',
    titleKey: 'dashboard.quickEntries.projectPortfolio.title',
    descKey: 'dashboard.quickEntries.projectPortfolio.desc',
    path: '/rpm/projectManage',
    perm: 'rpm:project:list'
  },
  {
    key: 'applyBudget',
    titleKey: 'dashboard.quickEntries.applyBudget.title',
    descKey: 'dashboard.quickEntries.applyBudget.desc',
    path: '/rpm/project',
    perm: 'rpm:project:list'
  },
  {
    key: 'projectBudget',
    titleKey: 'dashboard.quickEntries.projectBudget.title',
    descKey: 'dashboard.quickEntries.projectBudget.desc',
    path: '/rpm/funding/budget',
    perm: 'rpm:budget:list'
  },
  {
    key: 'budgetExecution',
    titleKey: 'dashboard.quickEntries.budgetExecution.title',
    descKey: 'dashboard.quickEntries.budgetExecution.desc',
    path: '/rpm/funding/budgetExecution',
    perm: 'rpm:budgetExec:list'
  },
  {
    key: 'budgetManage',
    titleKey: 'dashboard.quickEntries.budgetManage.title',
    descKey: 'dashboard.quickEntries.budgetManage.desc',
    path: '/rpm/funding/budgetManage',
    perm: 'rpm:budgetManage:query'
  },
  {
    key: 'applyPlan',
    titleKey: 'dashboard.quickEntries.applyPlan.title',
    descKey: 'dashboard.quickEntries.applyPlan.desc',
    path: '/rpm/applyPlan',
    perm: 'rpm:plan:list'
  },
  {
    key: 'applyRule',
    titleKey: 'dashboard.quickEntries.applyRule.title',
    descKey: 'dashboard.quickEntries.applyRule.desc',
    path: '/rpm/applyRule',
    perm: 'rpm:rule:list'
  },
  { key: 'orgUsers', titleKey: 'dashboard.quickEntries.orgUsers.title', descKey: 'dashboard.quickEntries.orgUsers.desc', path: '/system/user', perm: 'system:user:list' }
];

const allPerm = '*:*:*';
const visibleQuickEntries = computed(() => {
  const perms = userStore.permissions || [];
  return quickEntries.filter((e) => perms.includes(allPerm) || perms.includes(e.perm));
});

const recentTodos = ref<DashboardTodoVO[]>([
  { title: t('dashboard.loading'), time: t('dashboard.current'), type: 'info' }
]);
const trendMonths = ref(12);
const trendRows = ref<{ month: string; projectCount: number; budgetExecutionAmount: number }[]>([]);
const trendChartRef = ref<HTMLElement>();
let trendChart: echarts.ECharts | null = null;

const formatMoney = (value?: number) => {
  const amount = Number(value ?? 0);
  return new Intl.NumberFormat('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 }).format(amount);
};

const goPage = (path: string) => {
  // 兼容部分入口使用完整 URL（如 http://localhost/...）
  // 需求：在页内切换（不触发整页刷新），因此同源 URL 会自动转成 router path。
  if (/^https?:\/\//i.test(path)) {
    try {
      const url = new URL(path);
      // 前端路由实际使用大小写路径：/rpm/applyPlan、/rpm/applyRule
      // 因此同源 URL 直接按 pathname 走 router.push，避免整页刷新。
      const mappedPath = url.pathname;

      // 同源才走前端路由；否则退回整页跳转。
      if (url.origin === window.location.origin) {
        const finalPath = mappedPath + url.search + url.hash;
        router.push(finalPath);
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
  try {
    const res = await getDashboardSummary();
    stats.value[0].value = String(res.data?.totalProjectCount ?? 0);
    stats.value[1].value = String(res.data?.pendingApprovalCount ?? 0);
    stats.value[2].value = String(res.data?.inProgressCount ?? 0);
    stats.value[3].value = String(res.data?.monthNewCount ?? 0);
    stats.value[4].value = formatMoney(res.data?.budgetExecutionTotalAmount);
    stats.value[5].value = String(res.data?.achievementCount ?? 0);
    stats.value[6].value = String(res.data?.milestoneCount ?? 0);
    stats.value[7].value = String(res.data?.overdueMilestoneCount ?? 0);
  } catch {
    stats.value.forEach((item, idx) => {
      item.value = idx === 4 ? '0.00' : '0';
    });
  }
};

const loadDashboardTodos = async () => {
  try {
    const res = await getDashboardTodos();
    recentTodos.value = (res.data || []).map((item) => ({
      title: item.title,
      time: item.time,
      type: item.type || 'info'
    }));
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

  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: [initiatedLabel, budgetExecutionLabel] },
    grid: { left: 36, right: 36, top: 40, bottom: 30, containLabel: true },
    xAxis: {
      type: 'category',
      data: months
    },
    yAxis: [
      {
        type: 'value',
        name: initiatedLabel
      },
      {
        type: 'value',
        name: budgetExecutionLabel,
        axisLabel: {
          formatter: (val: number) => formatMoney(val)
        }
      }
    ],
    series: [
      {
        name: initiatedLabel,
        type: 'line',
        smooth: true,
        data: projectCounts
      },
      {
        name: budgetExecutionLabel,
        type: 'line',
        smooth: true,
        yAxisIndex: 1,
        data: executionAmounts
      }
    ]
  });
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

// 切换站内语言后，重新拉取一次首页数据，确保后端返回的文案/时间戳也能切换到对应语言。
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
  padding: 14px;
  background: #f5f7fa;
  min-height: calc(100vh - 84px);
}

.header-row {
  margin-bottom: 16px;
}

.mb16 {
  margin-bottom: 16px;
}

.banner-card {
  border-radius: 10px;
}

.banner-title {
  font-size: 22px;
  font-weight: 600;
  color: #1f2d3d;
  margin-bottom: 8px;
}

.banner-desc {
  color: #5b6b7a;
  margin-bottom: 14px;
}

.banner-actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.stat-card {
  border-radius: 10px;
}

.stat-label {
  color: #8592a3;
  font-size: 13px;
}

.stat-value {
  font-size: 26px;
  line-height: 1.2;
  margin: 6px 0;
  font-weight: 600;
  color: #1f2d3d;
}

.stat-tip {
  color: #98a1ab;
  font-size: 12px;
}

.panel-card {
  min-height: 260px;
  border-radius: 10px;
}

.mt16 {
  margin-top: 16px;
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
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.quick-item {
  padding: 12px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.quick-item:hover {
  border-color: #409eff;
  transform: translateY(-1px);
}

.quick-title {
  font-weight: 600;
  margin-bottom: 4px;
  color: #1f2d3d;
}

.quick-desc {
  color: #8898aa;
  font-size: 12px;
}
</style>
