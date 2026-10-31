<template>
  <div :class="['rpm-achievement-collection', embedded ? 'project-workspace-embedded' : 'page-container']">
    <div v-if="!embedded" class="hero mb-4">
      <div>
        <div class="hero-title">{{ t('rpmAchievementCollection.heroTitle') }}</div>
        <div class="hero-subtitle">{{ t('rpmAchievementCollection.heroSubtitle') }}</div>
      </div>
    </div>

    <search-panel v-if="!boundProject" :model="queryParams" :collapsible="false" @search="handleProjectChange" @reset="resetProjectFilter">
      <el-form-item :label="t('rpmCommon.ownerProject')">
        <el-select
          v-model="queryParams.projectId"
          filterable
          clearable
          :placeholder="t('rpmAchievementCollection.projectPlaceholder')"
          style="width: 420px"
          @change="handleProjectChange"
        >
          <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
      </el-form-item>
    </search-panel>

    <el-card shadow="never" class="manage-card">
      <template #header>
        <span>{{ t('rpmAchievementCollection.title') }}</span>
      </template>

      <feature-hint
        v-if="!queryParams.projectId"
        storage-key="rpm-achievementCollection-portfolio"
        :title="t('rpmAchievementCollection.portfolioOverviewHint')"
      />

      <div v-if="!queryParams.projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{
          t('rpmAchievementCollection.goProjectManage')
        }}</el-button>
        <el-button v-hasPermi="['rpm:achievement:list']" type="primary" plain @click="goAchievementRegister">{{
          t('rpmAchievementCollection.goRegister')
        }}</el-button>
      </div>

      <template v-if="collectionSummary">
        <el-row :gutter="12" class="mb-3">
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">{{ t('rpmAchievementCollection.metricTotal') }}</div>
              <div class="metric-value">{{ collectionSummary.stats?.totalCount ?? 0 }}</div>
              <div class="metric-desc">
                {{ queryParams.projectId ? t('rpmAchievementCollection.metricTotalDesc') : t('rpmAchievementCollection.metricTotalDescPortfolio') }}
              </div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">{{ t('rpmAchievementCollection.metricTypeCount') }}</div>
              <div class="metric-value">{{ collectionSummary.stats?.byType?.length ?? 0 }}</div>
              <div class="metric-desc">
                {{
                  queryParams.projectId
                    ? t('rpmAchievementCollection.metricTypeCountDesc')
                    : t('rpmAchievementCollection.metricTypeCountDescPortfolio')
                }}
              </div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">{{ t('rpmAchievementCollection.metricLatestPublish') }}</div>
              <div class="metric-value metric-date">{{ collectionSummary.lastPublishDate || t('rpmWorkflowHandle.empty') }}</div>
              <div class="metric-desc">
                {{
                  queryParams.projectId
                    ? t('rpmAchievementCollection.metricLatestPublishDesc')
                    : t('rpmAchievementCollection.metricLatestPublishDescPortfolio')
                }}
              </div>
            </el-card>
          </el-col>
        </el-row>

        <div class="mb-3">
          <div class="flex flex-wrap items-center gap-2 mb-2">
            <span class="text-gray-600">{{ t('rpmAchievementCollection.byTypeSummary') }}</span>
            <el-tag type="primary" effect="plain">{{ t('rpmAchievement.totalCount') }} {{ collectionSummary.stats?.totalCount ?? 0 }}</el-tag>
            <template v-for="tc in collectionSummary.stats?.byType || []" :key="tc.achvType || ''">
              <dict-tag :options="rpm_achv_type" :value="tc.achvType" />
              <span class="text-gray-500">× {{ tc.count ?? 0 }}</span>
            </template>
          </div>
          <el-descriptions v-if="collectionSummary.lastPublishDate" :column="1" border size="small" class="max-w-xl">
            <el-descriptions-item :label="t('rpmAchievement.publishDate')">{{ collectionSummary.lastPublishDate }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <el-row :gutter="10" class="mb8 action-panel">
          <el-col :span="1.5">
            <el-tooltip v-if="!queryParams.projectId" :content="t('rpmAchievementCollection.exportNeedProject')" placement="top">
              <span class="inline-flex">
                <el-button v-hasPermi="['rpm:achievementCollection:export']" type="warning" plain icon="Download" disabled>{{
                  t('rpmAchievementCollection.exportCollection')
                }}</el-button>
              </span>
            </el-tooltip>
            <el-button
              v-else
              v-hasPermi="['rpm:achievementCollection:export']"
              type="warning"
              plain
              icon="Download"
              @click="handleExportCollection"
              >{{ t('rpmAchievementCollection.exportCollection') }}</el-button
            >
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:achievement:list']" type="primary" plain @click="goAchievementRegister">{{
              t('rpmAchievementCollection.goRegister')
            }}</el-button>
          </el-col>
        </el-row>

        <el-table v-if="!isMobile" v-loading="loading" border stripe :data="dataList">
          <el-table-column
            v-if="!queryParams.projectId"
            :label="t('projectManage.tableColumns.projectNo')"
            prop="projectNo"
            min-width="120"
            show-overflow-tooltip
          />
          <el-table-column
            v-if="!queryParams.projectId"
            :label="t('projectManage.tableColumns.projectName')"
            prop="projectName"
            min-width="140"
            show-overflow-tooltip
          />
          <el-table-column :label="t('rpmAchievement.achvTitle')" prop="achvTitle" min-width="180" show-overflow-tooltip />
          <el-table-column :label="t('rpmAchievement.achvType')" prop="achvType" width="120">
            <template #default="scope">
              <dict-tag :options="rpm_achv_type" :value="scope.row.achvType" />
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmAchievement.achvNo')" prop="achvNo" min-width="120" show-overflow-tooltip />
          <el-table-column :label="t('rpmAchievement.achvLevel')" prop="achvLevel" min-width="100" show-overflow-tooltip />
          <el-table-column :label="t('rpmAchievement.authors')" prop="authors" min-width="140" show-overflow-tooltip />
          <el-table-column :label="t('rpmAchievement.publishDate')" prop="publishDate" width="120" />
          <el-table-column :label="t('rpmAchievement.portalStatus')" width="100">
            <template #default="scope">
              <el-tag v-if="scope.row.isPublished === '1'" type="success" size="small">{{ t('rpmAchievement.published') }}</el-tag>
              <el-tag v-else type="info" size="small">{{ t('rpmAchievement.unpublished') }}</el-tag>
            </template>
          </el-table-column>
        </el-table>

        <div v-else v-loading="loading" class="mobile-card-list">
          <MobileDataCard
            v-for="row in dataList"
            :key="row.achievementId"
            :title="row.achvTitle"
            :subtitle="row.achvNo || row.projectNo"
            :fields="[
              ...(queryParams.projectId
                ? []
                : [
                    { label: t('projectManage.tableColumns.projectNo'), value: row.projectNo },
                    { label: t('projectManage.tableColumns.projectName'), value: row.projectName }
                  ]),
              { label: t('rpmAchievement.achvType'), value: dictLabel(rpm_achv_type, row.achvType) },
              { label: t('rpmAchievement.achvLevel'), value: row.achvLevel },
              { label: t('rpmAchievement.authors'), value: row.authors },
              { label: t('rpmAchievement.publishDate'), value: row.publishDate }
            ]"
          />
          <el-empty v-if="!loading && !dataList.length" :description="t('rpmAchievementCollection.emptyData')" />
        </div>

        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
      <div v-else-if="summaryLoading" class="min-h-[160px]" v-loading="true" />
      <el-empty v-else :description="t('rpmAchievementCollection.emptyData')" />
    </el-card>
  </div>
</template>

<script setup name="RpmAchievementCollection" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  AchievementCollectionSummaryVO,
  getAchievementCollectionPortfolioSummary,
  getAchievementCollectionSummary,
  listAchievementCollection
} from '@/api/rpm/project/achievementCollection';
import type { AchievementVO } from '@/api/rpm/project/achievement';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';
import { resolveWorkspaceProjectId, type ProjectWorkspaceKey } from '@/utils/rpm/projectWorkspace';

const props = withDefaults(defineProps<{ projectId?: string | number; embedded?: boolean }>(), { embedded: false });
const emit = defineEmits<{
  (e: 'changed'): void;
  (e: 'navigate', target: ProjectWorkspaceKey): void;
}>();
const boundProject = computed(() => props.embedded || props.projectId != null);

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_achv_type } = toRefs<any>(proxy?.useDict('rpm_achv_type'));
const route = useRoute();
const router = useRouter();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const dictLabel = (options: Array<{ label: string; value: string | number }> | undefined, value?: string | number | null) => {
  if (value === undefined || value === null || value === '') return undefined;
  const hit = (options || []).find((d) => String(d.value) === String(value));
  return hit?.label ?? String(value);
};

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const collectionSummary = ref<AchievementCollectionSummaryVO | null>(null);
const summaryLoading = ref(false);
const dataList = ref<AchievementVO[]>([]);
const loading = ref(false);
const total = ref(0);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: resolveWorkspaceProjectId(props.projectId, undefined) as string | number | undefined
});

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

const loadSummary = async () => {
  summaryLoading.value = true;
  try {
    if (!queryParams.projectId) {
      const res = await getAchievementCollectionPortfolioSummary();
      collectionSummary.value = res.data || null;
    } else {
      const res = await getAchievementCollectionSummary(queryParams.projectId);
      collectionSummary.value = res.data || null;
    }
  } catch {
    collectionSummary.value = null;
  } finally {
    summaryLoading.value = false;
  }
};

const getList = async () => {
  if (boundProject.value && !resolveWorkspaceProjectId(props.projectId, undefined)) {
    dataList.value = [];
    total.value = 0;
    return;
  }
  loading.value = true;
  try {
    const params: Record<string, unknown> = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      params.projectId = queryParams.projectId;
    }
    const res = await listAchievementCollection(params);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
    await loadSummary();
  } finally {
    loading.value = false;
  }
};

const resetProjectFilter = () => {
  queryParams.projectId = undefined;
  handleProjectChange();
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  getList();
};

const goProjectManage = () => {
  router.push({ path: '/rpm/execution/projectManage' });
};

const handleExportCollection = () => {
  if (!queryParams.projectId) return;
  proxy?.download(
    '/rpm/project/achievementCollection/export/' + queryParams.projectId,
    {},
    `rpm_achievement_collection_${queryParams.projectId}_${new Date().getTime()}.xlsx`
  );
};

const goAchievementRegister = () => {
  if (props.embedded) {
    emit('navigate', 'achievement');
    return;
  }
  if (queryParams.projectId) {
    router.push({ path: '/rpm/achv/achievement', query: { projectId: String(queryParams.projectId) } });
    return;
  }
  router.push({ path: '/rpm/achv/achievement' });
};

const applyProjectIdFromRoute = (): boolean =>
  applyRouteProjectIdToQuery(
    resolveWorkspaceProjectId(props.projectId, route.query.projectId, props.embedded),
    queryParams.projectId,
    (id) => {
      queryParams.projectId = id;
    },
    projectOptions.value
  );

onMounted(async () => {
  if (!boundProject.value) await loadProjectOptions();
  applyProjectIdFromRoute();
  await getList();
});

watch(
  () => [props.projectId, boundProject.value ? undefined : route.query.projectId],
  async () => {
    if (boundProject.value && !resolveWorkspaceProjectId(props.projectId, undefined)) {
      queryParams.projectId = undefined;
      dataList.value = [];
      total.value = 0;
      return;
    }
    if (!applyProjectIdFromRoute()) {
      return;
    }
    queryParams.pageNum = 1;
    await getList();
  }
);
</script>

<style scoped>
.rpm-achievement-collection {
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

.metric-date {
  font-size: 18px;
}

.metric-desc {
  color: var(--text-muted, #94a3b8);
  font-size: 12px;
}

.action-panel {
  padding: 10px 6px;
  border-radius: var(--card-radius, 12px);
  background: var(--bg-elevated, #f8fafc);
  margin-bottom: 12px;
}

:deep(.action-panel .el-button.is-plain) {
  border-color: rgba(67, 97, 238, 0.28);
  color: var(--brand-primary, #4361ee);
  transition: all var(--transition-fast, 0.2s ease);
}

:deep(.action-panel .el-button.is-plain:hover) {
  transform: translateY(-1px);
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
