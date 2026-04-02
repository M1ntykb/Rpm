<template>
  <div class="p-4 rpm-budget-manage">
    <div class="hero mb-4">
      <div>
        <div class="hero-title">经费管理 Budget Control</div>
        <div class="hero-subtitle">预算版本、执行归集与经费留痕统一管理</div>
      </div>
    </div>

    <el-card shadow="never" class="manage-card">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>经费管理</span>
          <el-select
            v-model="projectId"
            filterable
            clearable
            placeholder="选择项目（正式申报通过：在研 / 完结 / 归档均可查看）"
            style="width: 420px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <el-select v-model="recentExecMonths" style="width: 140px" @change="loadDashboard">
            <el-option :value="6" label="近6个月" />
            <el-option :value="12" label="近12个月" />
            <el-option :value="24" label="近24个月" />
          </el-select>
        </div>
      </template>

      <template v-if="projectId && dashboard">
        <el-row :gutter="12" class="mb-3">
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">预算版本数</div>
              <div class="metric-value">{{ dashboard.budgetVersionCount ?? 0 }}</div>
              <div class="metric-desc">近期开启与维护的预算版本</div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">执行记录条数</div>
              <div class="metric-value">{{ dashboard.executionRecordCount ?? 0 }}</div>
              <div class="metric-desc">已登记执行明细数量</div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">当前版本明细行</div>
              <div class="metric-value">{{ dashboard.currentVersionItemCount ?? 0 }}</div>
              <div class="metric-desc">当前预算版本可追踪明细数</div>
            </el-card>
          </el-col>
        </el-row>

        <el-descriptions title="经费总览（与预算总览口径一致）" :column="3" border size="small" class="mb-3">
          <el-descriptions-item label="选用版本">
            {{ dashboard.overview?.versionNo != null ? 'v' + dashboard.overview.versionNo : '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="预算状态">
            <dict-tag v-if="dashboard.overview?.budgetStatus != null" :options="rpm_budget_status" :value="dashboard.overview.budgetStatus" />
            <span v-else>—</span>
          </el-descriptions-item>
          <el-descriptions-item label="预算总额(元)">{{ formatAmount(dashboard.overview?.budgetTotalAmount) }}</el-descriptions-item>
          <el-descriptions-item label="明细合计(元)">{{ formatAmount(dashboard.overview?.itemAmountSum) }}</el-descriptions-item>
          <el-descriptions-item label="已执行(元)">{{ formatAmount(dashboard.overview?.executedAmount) }}</el-descriptions-item>
          <el-descriptions-item label="执行率">
            {{ dashboard.overview?.executionRatePercent != null ? dashboard.overview.executionRatePercent + '%' : '—' }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="mb-3 action-panel">
          <el-button v-hasPermi="['rpm:budget:list']" type="primary" plain @click="goBudget">维护预算版本</el-button>
          <el-button v-hasPermi="['rpm:budgetItem:list']" type="primary" plain @click="goBudgetItem">维护预算明细</el-button>
          <el-button v-hasPermi="['rpm:budgetExec:list']" type="primary" plain @click="goBudgetExecution">登记预算执行</el-button>
          <el-button v-hasPermi="['rpm:budget:export']" type="warning" plain icon="Download" @click="exportBudgetCollection">导出经费归集</el-button>
          <el-button v-hasPermi="['rpm:budget:export']" type="warning" plain icon="Download" @click="exportMonthlyExecutionCollection">
            导出按月归集
          </el-button>
        </div>

        <div class="text-sm text-gray-600 mb-2">近期预算版本（最多 10 条，倒序）</div>
        <el-table border stripe :data="dashboard.recentBudgets || []" size="small">
          <el-table-column label="版本号" prop="versionNo" width="88" />
          <el-table-column label="预算名称" prop="budgetName" min-width="140" show-overflow-tooltip />
          <el-table-column label="总额(元)" prop="totalAmount" width="140">
            <template #default="scope">
              {{ formatAmount(scope.row.totalAmount) }}
            </template>
          </el-table-column>
          <el-table-column label="状态" prop="budgetStatus" width="100">
            <template #default="scope">
              <dict-tag :options="rpm_budget_status" :value="scope.row.budgetStatus" />
            </template>
          </el-table-column>
        </el-table>

        <div class="text-sm text-gray-600 mb-2 mt-4">近 {{ recentExecMonths }} 个月预算执行汇总（按发生日期）</div>
        <el-table border stripe :data="dashboard.monthlyExecutionSummaries || []" size="small">
          <el-table-column label="归属年月" prop="bizYearMonth" width="110" />
          <el-table-column label="执行额(元)" width="160">
            <template #default="scope">
              {{ formatAmount(scope.row.executedAmount) }}
            </template>
          </el-table-column>
          <el-table-column label="累计执行额(元)" width="180">
            <template #default="scope">
              {{ formatAmount(scope.row.cumulativeExecutedAmount) }}
            </template>
          </el-table-column>
          <el-table-column label="当年累计执行额(元)" width="190">
            <template #default="scope">
              {{ formatAmount(scope.row.yearCumulativeExecutedAmount) }}
            </template>
          </el-table-column>
        </el-table>
      </template>
      <el-empty v-else description="请先选择项目" />
    </el-card>
  </div>
</template>

<script setup name="RpmBudgetManage" lang="ts">
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { BudgetManageDashboardVO, getBudgetManageDashboard } from '@/api/rpm/project/budgetManage';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_budget_status } = toRefs<any>(proxy?.useDict('rpm_budget_status'));
const router = useRouter();

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const projectId = ref<string | number | undefined>();
const dashboard = ref<BudgetManageDashboardVO | null>(null);
const recentExecMonths = ref<number>(12);

const formatAmount = (value?: number | string | null) => {
  if (value === null || value === undefined || value === '') return '0';
  const num = Number(value);
  if (Number.isNaN(num)) return String(value);
  return new Intl.NumberFormat('zh-CN', { maximumFractionDigits: 2 }).format(num);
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

const loadDashboard = async () => {
  if (!projectId.value) {
    dashboard.value = null;
    return;
  }
  try {
    const res = await getBudgetManageDashboard(projectId.value, recentExecMonths.value);
    dashboard.value = res.data || null;
  } catch {
    dashboard.value = null;
  }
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

onMounted(async () => {
  await loadProjectOptions();
});
</script>

<style scoped>
.rpm-budget-manage {
  background: #f8f9fa;
}

.hero {
  padding: 20px 24px;
  border-radius: 14px;
  background: linear-gradient(120deg, #000666 0%, #1a237e 100%);
  color: #fff;
}

.hero-title {
  font-size: 22px;
  font-weight: 700;
  line-height: 1.2;
}

.hero-subtitle {
  margin-top: 8px;
  color: rgba(255, 255, 255, 0.82);
  font-size: 13px;
}

.manage-card {
  border-radius: 12px;
}

.metric-card {
  border: 1px solid #ebeef5;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease;
}

.metric-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 10px 24px rgba(26, 35, 126, 0.08);
}

.metric-title {
  color: #606266;
  font-size: 13px;
}

.metric-value {
  margin-top: 4px;
  color: #1a237e;
  font-size: 26px;
  font-weight: 700;
}

.metric-desc {
  color: #909399;
  font-size: 12px;
}

.action-panel {
  padding: 12px;
  border-radius: 10px;
  background: #f3f4f5;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

:deep(.action-panel .el-button.is-plain) {
  border-color: rgba(26, 35, 126, 0.28);
  color: #1a237e;
  transition: all 0.2s ease;
}

:deep(.action-panel .el-button.is-plain:hover) {
  transform: translateY(-1px);
}

:deep(.el-table th.el-table__cell) {
  background: #f3f4f5;
  color: #303133;
  font-weight: 600;
}

:deep(.el-table__body tr:hover > td.el-table__cell) {
  background: #eef1ff !important;
}
</style>
