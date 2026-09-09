<template>
  <div class="page-container rpm-project-manage">
    <div class="hero mb-4">
      <div>
        <div class="hero-title">{{ t('projectManage.hero.title') }}</div>
        <div class="hero-subtitle">{{ t('projectManage.hero.subtitle') }}</div>
      </div>
      <div class="hero-actions">
        <el-button type="primary" plain icon="Refresh" @click="loadAll">{{ t('projectManage.hero.refresh') }}</el-button>
      </div>
    </div>

    <feature-hint :title="t('projectManage.fundingGuide.title')" storage-key="rpm-projectManage-fundingGuide">
      <div class="text-sm leading-relaxed text-[var(--el-text-color-regular)]">
        {{ t('projectManage.fundingGuide.body') }}
        <div class="mt-2 flex flex-wrap gap-x-4 gap-y-1">
          <el-link v-hasPermi="['rpm:budget:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/budget' })">
            {{ t('projectManage.fundingGuide.linkBudget') }}
          </el-link>
          <el-link v-hasPermi="['rpm:budgetExec:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/budgetExecution' })">
            {{ t('projectManage.fundingGuide.linkBudgetExecution') }}
          </el-link>
          <el-link v-hasPermi="['rpm:invoice:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/invoice' })">
            {{ t('projectManage.fundingGuide.linkInvoice') }}
          </el-link>
          <el-link v-hasPermi="['rpm:contract:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/contract' })">
            {{ t('projectManage.fundingGuide.linkContract') }}
          </el-link>
          <el-link v-hasPermi="['rpm:budgetManage:query']" type="primary" :underline="false" @click="router.push({ path: '/rpm/funding/budgetManage' })">
            {{ t('projectManage.fundingGuide.linkDashboard') }}
          </el-link>
        </div>
      </div>
    </feature-hint>

    <el-row :gutter="12" class="mb-4">
      <el-col :xs="24" :sm="12" :md="8">
        <el-card class="metric-card" shadow="never">
          <div class="metric-title">{{ t('projectManage.metrics.inProgress.title') }}</div>
          <div class="metric-value">{{ inProgressTotal }}</div>
          <div class="metric-desc">{{ t('projectManage.metrics.inProgress.desc') }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="8">
        <el-card class="metric-card" shadow="never">
          <div class="metric-title">{{ t('projectManage.metrics.archived.title') }}</div>
          <div class="metric-value">{{ archivedTotal }}</div>
          <div class="metric-desc">{{ t('projectManage.metrics.archived.desc') }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="24" :md="8">
        <el-card class="metric-card" shadow="never">
          <div class="metric-title">{{ t('projectManage.metrics.total.title') }}</div>
          <div class="metric-value">{{ inProgressTotal + archivedTotal }}</div>
          <div class="metric-desc">{{ t('projectManage.metrics.total.desc') }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="manage-card">
      <template #header>
        <div class="flex items-center justify-between">
          <span>{{ t('projectManage.tableHeader') }}</span>
          <el-radio-group v-if="!isMobile" v-model="viewMode" size="small">
            <el-radio-button label="table">{{ t('projectManage.viewMode.table') }}</el-radio-button>
            <el-radio-button label="card">{{ t('projectManage.viewMode.card') }}</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div class="mb-3">
        <el-button v-if="isMobile" text type="primary" @click="filterCollapsed = !filterCollapsed">
          {{ filterCollapsed ? t('common.expandFilter') : t('common.collapseFilter') }}
        </el-button>
        <el-form v-show="!isMobile || !filterCollapsed" :inline="true" :model="filters" class="filter-panel">
          <el-form-item :label="t('projectManage.filters.projectNo.label')">
            <el-input v-model="filters.projectNo" :placeholder="t('projectManage.filters.projectNo.placeholder')" clearable />
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.projectName.label')">
            <el-input v-model="filters.projectName" :placeholder="t('projectManage.filters.projectName.placeholder')" clearable />
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.projectCategory.label')">
            <el-select
              v-model="filters.projectCategory"
              :placeholder="t('projectManage.filters.projectCategory.placeholder')"
              clearable
              style="width: 120px"
            >
              <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.subjectAttribute.label')">
            <el-select
              v-model="filters.subjectAttribute"
              :placeholder="t('projectManage.filters.subjectAttribute.placeholder')"
              clearable
              style="width: 140px"
            >
              <el-option v-for="d in rpm_subject_attribute" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.undertakingDept.label')">
            <el-tree-select
              v-model="filters.undertakingDeptId"
              :data="deptOptions"
              :props="{ value: 'id', label: 'label', children: 'children' } as any"
              value-key="id"
              :placeholder="t('projectManage.filters.undertakingDept.placeholder')"
              check-strictly
              clearable
              style="width: 180px"
              @change="onFilterDeptChange"
            />
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.leader.label')">
            <el-select
              v-model="filters.leaderUserId"
              :placeholder="t('projectManage.filters.leader.placeholder')"
              filterable
              clearable
              style="width: 160px"
            >
              <el-option v-for="u in leaderOptions" :key="u.userId" :label="u.nickName" :value="u.userId" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('projectManage.filters.projectStatus.label')">
            <el-select
              v-model="filters.projectStatusEq"
              :placeholder="t('projectManage.filters.projectStatus.placeholder')"
              clearable
              style="width: 140px"
            >
              <el-option v-for="d in rpm_project_status" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeTab === 'archived'" :label="t('projectManage.filters.approvePassTime.label')">
            <el-date-picker
              v-model="filters.approvePassRange"
              type="daterange"
              value-format="YYYY-MM-DD"
              :range-separator="t('projectManage.filters.approvePassTime.rangeSeparator')"
              :start-placeholder="t('projectManage.filters.approvePassTime.startPlaceholder')"
              :end-placeholder="t('projectManage.filters.approvePassTime.endPlaceholder')"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="loadAll">{{ t('projectManage.actions.search') }}</el-button>
            <el-button icon="Refresh" @click="resetFilters">{{ t('projectManage.actions.reset') }}</el-button>
          </el-form-item>
        </el-form>
      </div>

      <el-tabs v-model="activeTab">
        <el-tab-pane :label="t('projectManage.tabs.inProgress')" name="inProgress">
          <el-table v-if="effectiveViewMode === 'table'" v-loading="loadingInProgress" :data="inProgressList" border stripe>
            <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="150" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="180" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.category')" prop="projectCategory" width="90">
              <template #default="scope">
                <dict-tag :options="rpm_project_category" :value="scope.row.projectCategory" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.leader')" prop="leaderNickName" min-width="120" />
            <el-table-column
              :label="t('projectManage.tableColumns.undertakingDept')"
              prop="undertakingDeptName"
              min-width="140"
              show-overflow-tooltip
            />
            <el-table-column :label="t('projectManage.tableColumns.projectStatus')" prop="projectStatus" width="120">
              <template #default="scope">
                <project-status-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.actions')" width="460" fixed="right">
              <template #default="scope">
                <el-button link type="primary" @click="openDetail(scope.row)">{{ t('projectManage.tableActions.detail') }}</el-button>
                <el-button link type="primary" @click="openMilestoneDetail(scope.row)">{{
                  t('projectManage.tableActions.milestoneDetail')
                }}</el-button>
                <project-change-quick-menu :project-id="scope.row.projectId" />
                <el-button v-hasPermi="['rpm:processRecord:query']" link type="primary" @click="goProcessRecord(scope.row)">{{
                  t('projectManage.tableActions.processRecord')
                }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-else v-loading="loadingInProgress" class="portfolio-grid">
            <el-row :gutter="12">
              <el-col v-for="item in inProgressList" :key="String(item.projectId)" :xs="24" :sm="24" :md="12" :lg="8" class="mb-3">
                <project-portfolio-card
                  :project="item"
                  :overview="overviewMap[String(item.projectId)]"
                  :category-options="rpm_project_category"
                  :status-options="rpm_project_status"
                  :subject-attribute-options="rpm_subject_attribute"
                  show-change-actions
                  @detail="openDetail"
                  @milestone="openMilestoneDetail"
                  @process-record="goProcessRecord"
                />
              </el-col>
            </el-row>
            <el-empty v-if="!inProgressList.length" :description="t('projectManage.card.empty')" />
          </div>
          <pagination
            v-show="inProgressTotal > 0"
            v-model:page="inProgressPage.pageNum"
            v-model:limit="inProgressPage.pageSize"
            :total="inProgressTotal"
            @pagination="loadInProgress"
          />
        </el-tab-pane>

        <el-tab-pane :label="t('projectManage.tabs.archived')" name="archived">
          <el-table v-if="effectiveViewMode === 'table'" v-loading="loadingArchived" :data="archivedList" border stripe>
            <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="150" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="180" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.category')" prop="projectCategory" width="90">
              <template #default="scope">
                <dict-tag :options="rpm_project_category" :value="scope.row.projectCategory" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.leader')" prop="leaderNickName" min-width="120" />
            <el-table-column
              :label="t('projectManage.tableColumns.undertakingDept')"
              prop="undertakingDeptName"
              min-width="140"
              show-overflow-tooltip
            />
            <el-table-column :label="t('projectManage.tableColumns.projectStatus')" prop="projectStatus" width="120">
              <template #default="scope">
                <project-status-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.approvePassTime')" prop="approvePassTime" min-width="165" />
            <el-table-column :label="t('projectManage.tableColumns.entrySource')" prop="entrySource" width="110">
              <template #default="scope">
                <dict-tag :options="rpm_project_entry_source" :value="scope.row.entrySource || 'SYSTEM'" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.actions')" width="520" fixed="right">
              <template #default="scope">
                <el-button link type="primary" @click="openDetail(scope.row)">{{ t('projectManage.tableActions.detail') }}</el-button>
                <el-button link type="primary" @click="openMilestoneDetail(scope.row)">{{
                  t('projectManage.tableActions.milestoneDetail')
                }}</el-button>
                <el-button v-hasPermi="['rpm:processRecord:query']" link type="primary" @click="goProcessRecord(scope.row)">{{
                  t('projectManage.tableActions.processRecord')
                }}</el-button>
                <el-button v-hasPermi="['rpm:projectArchive:supplement']" link type="warning" @click="goHistoricalSupplement(scope.row)">{{
                  t('projectManage.tableActions.supplementArchive')
                }}</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div v-else v-loading="loadingArchived" class="portfolio-grid">
            <el-row :gutter="12">
              <el-col v-for="item in archivedList" :key="String(item.projectId)" :xs="24" :sm="24" :md="12" :lg="8" class="mb-3">
                <project-portfolio-card
                  :project="item"
                  :overview="overviewMap[String(item.projectId)]"
                  :category-options="rpm_project_category"
                  :status-options="rpm_project_status"
                  :subject-attribute-options="rpm_subject_attribute"
                  @detail="openDetail"
                  @milestone="openMilestoneDetail"
                  @process-record="goProcessRecord"
                />
              </el-col>
            </el-row>
            <el-empty v-if="!archivedList.length" :description="t('projectManage.card.empty')" />
          </div>
          <pagination
            v-show="archivedTotal > 0"
            v-model:page="archivedPage.pageNum"
            v-model:limit="archivedPage.pageSize"
            :total="archivedTotal"
            @pagination="loadArchived"
          />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-drawer v-model="detailVisible" :title="t('projectManage.drawer.title')" size="55%" destroy-on-close class="project-detail-drawer">
      <project-detail-content
        v-if="detailVisible && activeDetailId"
        :project-id="activeDetailId"
        :active-tab="activeTab"
        show-open-window
        @refresh="loadAll"
      />
    </el-drawer>
  </div>
</template>

<script setup name="RpmProjectManage" lang="ts">
import { getProjectManageOverviewBatch, listProject } from '@/api/rpm/project';
import { ProjectManageOverviewVO, ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { useDictStore } from '@/store/modules/dict';
import ProjectStatusTag from '../components/ProjectStatusTag.vue';
import ProjectPortfolioCard from '../components/ProjectPortfolioCard.vue';
import ProjectDetailContent from './components/ProjectDetailContent.vue';
import FeatureHint from '@/components/Page/FeatureHint.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { useI18n } from 'vue-i18n';
import { RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL } from '@/api/rpm/project/projectStatusFilters';
import { deptTreeSelect, listUserByDeptId } from '@/api/system/user';
import { DeptTreeVO } from '@/api/system/dept/types';
import { UserVO } from '@/api/system/user/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
// 直接 SQL 改字典不会清 Redis；清掉 Pinia 缓存以便进入本页时重新拉取（若后端仍旧缓存，ProjectStatusTag 对「已归档」仍有前端兜底）
useDictStore().removeDict('rpm_project_status');
const { rpm_project_category, rpm_project_status, rpm_subject_attribute, rpm_project_entry_source } = toRefs<any>(
  proxy?.useDict('rpm_project_category', 'rpm_project_status', 'rpm_subject_attribute', 'rpm_project_entry_source')
);
const router = useRouter();

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });
const activeTab = ref('inProgress');
const viewMode = ref<'table' | 'card'>('card');
const filterCollapsed = ref(true);

watch(
  isMobile,
  (mobile) => {
    if (mobile) {
      viewMode.value = 'card';
      filterCollapsed.value = true;
    }
  },
  { immediate: true }
);

const effectiveViewMode = computed(() => (isMobile.value ? 'card' : viewMode.value));
const loadingInProgress = ref(false);
const loadingArchived = ref(false);
const inProgressList = ref<ProjectVO[]>([]);
const archivedList = ref<ProjectVO[]>([]);
const overviewMap = ref<Record<string, ProjectManageOverviewVO>>({});
const loadedOverviewBatchKeys = ref<Set<string>>(new Set());
const deptOptions = ref<DeptTreeVO[]>([]);
const leaderOptions = ref<UserVO[]>([]);
const inProgressTotal = ref(0);
const archivedTotal = ref(0);
const inProgressPage = reactive({ pageNum: 1, pageSize: 10 });
const archivedPage = reactive({ pageNum: 1, pageSize: 10 });
const detailVisible = ref(false);
/** 当前抽屉/详情展示的项目 ID（详情数据由 ProjectDetailContent 自加载） */
const activeDetailId = ref<string | number>();
const filters = reactive({
  projectNo: '',
  projectName: '',
  projectCategory: '',
  subjectAttribute: '',
  undertakingDeptId: undefined as string | number | undefined,
  leaderUserId: undefined as string | number | undefined,
  projectStatusEq: '',
  approvePassRange: [] as string[]
});

const loadDeptTree = async () => {
  const res = await deptTreeSelect();
  deptOptions.value = res.data || [];
};

const loadLeaders = async (deptId?: string | number) => {
  leaderOptions.value = [];
  if (!deptId) return;
  const res = await listUserByDeptId(deptId);
  leaderOptions.value = res.data || [];
};

const onFilterDeptChange = () => {
  filters.leaderUserId = undefined;
  loadLeaders(filters.undertakingDeptId);
};

const loadOverviewMap = async (rows: ProjectVO[]) => {
  if (!rows.length) return;
  const targets = rows.filter((item) => item.projectId && !overviewMap.value[String(item.projectId)]);
  if (!targets.length) return;
  const projectIds = targets.map((item) => item.projectId!).filter((id): id is string | number => !!id);
  if (!projectIds.length) return;
  const batchKey = projectIds
    .map((id) => String(id))
    .sort()
    .join(',');
  if (loadedOverviewBatchKeys.value.has(batchKey)) {
    return;
  }
  const res = await getProjectManageOverviewBatch(projectIds);
  const data = res.data || {};
  projectIds.forEach((id) => {
    const key = String(id);
    if (data[key]) {
      overviewMap.value[key] = data[key];
    }
  });
  loadedOverviewBatchKeys.value.add(batchKey);
};

const loadInProgress = async () => {
  loadingInProgress.value = true;
  try {
    const res = await listProject({
      pageNum: inProgressPage.pageNum,
      pageSize: inProgressPage.pageSize,
      projectNo: filters.projectNo || undefined,
      projectName: filters.projectName || undefined,
      projectCategory: filters.projectCategory || undefined,
      subjectAttribute: filters.subjectAttribute || undefined,
      undertakingDeptId: filters.undertakingDeptId,
      leaderUserId: filters.leaderUserId,
      projectStatusEq: filters.projectStatusEq || undefined,
      applyStatusEq: '2',
      projectKind: 'STANDARD',
      projectStatusIn: RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL
    } as ProjectQuery);
    inProgressList.value = res.rows || [];
    inProgressTotal.value = res.total || 0;
    await loadOverviewMap(inProgressList.value);
  } finally {
    loadingInProgress.value = false;
  }
};

const loadArchived = async () => {
  loadingArchived.value = true;
  try {
    const begin = filters.approvePassRange?.[0];
    const end = filters.approvePassRange?.[1];
    const res = await listProject({
      pageNum: archivedPage.pageNum,
      pageSize: archivedPage.pageSize,
      projectNo: filters.projectNo || undefined,
      projectName: filters.projectName || undefined,
      projectCategory: filters.projectCategory || undefined,
      subjectAttribute: filters.subjectAttribute || undefined,
      undertakingDeptId: filters.undertakingDeptId,
      leaderUserId: filters.leaderUserId,
      projectStatusEq: filters.projectStatusEq || undefined,
      applyStatusEq: '2',
      projectKind: 'STANDARD',
      projectStatusIn: 'CLOSED,ARCHIVED,TERMINATED',
      approvePassTimeBegin: begin || undefined,
      approvePassTimeEnd: end || undefined
    } as ProjectQuery);
    archivedList.value = res.rows || [];
    archivedTotal.value = res.total || 0;
    await loadOverviewMap(archivedList.value);
  } finally {
    loadingArchived.value = false;
  }
};

const loadAll = async () => {
  inProgressPage.pageNum = 1;
  archivedPage.pageNum = 1;
  await Promise.all([loadInProgress(), loadArchived()]);
};

const openMilestoneDetail = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/milestoneDetail', query: { projectId: String(row.projectId) } });
};

/** 项目过程记录：谁在何时对该项目做了什么（审计时间线） */
const goProcessRecord = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/execution/processTrace', query: { projectId: String(row.projectId) } });
};

const goHistoricalSupplement = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/archive/historicalArchive', query: { projectId: String(row.projectId), mode: 'supplement' } });
};

/** 打开详情抽屉：数据由 ProjectDetailContent 按 projectId 自加载 */
const openDetail = (row: ProjectVO) => {
  if (!row.projectId) return;
  activeDetailId.value = row.projectId;
  detailVisible.value = true;
};

const resetFilters = () => {
  filters.projectNo = '';
  filters.projectName = '';
  filters.projectCategory = '';
  filters.subjectAttribute = '';
  filters.undertakingDeptId = undefined;
  filters.leaderUserId = undefined;
  filters.projectStatusEq = '';
  leaderOptions.value = [];
  filters.approvePassRange = [];
  loadAll();
};

watch(activeTab, (name) => {
  if (name === 'inProgress') loadInProgress();
  else loadArchived();
});

onMounted(() => {
  loadDeptTree();
  loadAll();
});
</script>

<style scoped>
.rpm-project-manage {
  background: transparent;
}

.hero {
  padding: 20px 24px;
  border-radius: var(--card-radius, 12px);
  background: var(--brand-gradient, linear-gradient(135deg, #4361ee 0%, #3f8cff 100%));
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

@media (max-width: 991px) {
  .hero {
    padding: 16px;
    flex-direction: column;
    align-items: stretch;
  }

  .hero-actions {
    width: 100%;
  }

  .hero-actions :deep(.el-button) {
    width: 100%;
  }

  .filter-panel {
    padding: 12px 12px 0;
  }

  .metric-value {
    font-size: 24px;
  }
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

.hero-actions :deep(.el-button) {
  border-color: rgba(255, 255, 255, 0.45);
  color: #fff;
  background: rgba(255, 255, 255, 0.06);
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
  font-size: 28px;
  font-weight: 700;
}

.metric-desc {
  color: var(--text-muted, #94a3b8);
  font-size: 12px;
}

.manage-card {
  border-radius: var(--card-radius, 12px);
}

.portfolio-grid {
  min-height: 140px;
}

.filter-panel {
  padding: 14px 14px 0;
  border-radius: var(--card-radius, 12px);
  background: var(--bg-elevated, #f8fafc);
}

:deep(.el-radio-button__inner) {
  transition: all var(--transition-fast, 0.2s ease);
}

:deep(.el-tabs__item.is-active) {
  color: var(--brand-primary, #4361ee);
  font-weight: 600;
}

:deep(.el-tabs__active-bar) {
  background: var(--brand-primary, #4361ee);
}

:deep(.project-detail-drawer .el-drawer__body) {
  background: var(--bg-page, #{$bg-page});
}

:deep(.el-button.is-plain) {
  border-color: rgba(67, 97, 238, 0.28);
  transition: all var(--transition-fast, 0.2s ease);
}

:deep(.el-button.is-plain:hover) {
  transform: translateY(-1px);
}

:deep(.el-table__body tr:hover > td.el-table__cell) {
  background: var(--bg-elevated, #f8fafc) !important;
}
</style>
