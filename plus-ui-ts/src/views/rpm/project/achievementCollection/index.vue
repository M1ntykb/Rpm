<template>
  <div class="p-4 rpm-achievement-collection">
    <div class="hero mb-4">
      <div>
        <div class="hero-title">{{ t('rpmAchievementCollection.heroTitle') }}</div>
        <div class="hero-subtitle">{{ t('rpmAchievementCollection.heroSubtitle') }}</div>
      </div>
    </div>

    <el-card shadow="never" class="manage-card">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmAchievementCollection.title') }}</span>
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
        </div>
      </template>

      <template v-if="queryParams.projectId">
        <el-row :gutter="12" class="mb-3" v-if="collectionSummary">
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">{{ t('rpmAchievementCollection.metricTotal') }}</div>
              <div class="metric-value">{{ collectionSummary.stats?.totalCount ?? 0 }}</div>
              <div class="metric-desc">{{ t('rpmAchievementCollection.metricTotalDesc') }}</div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">{{ t('rpmAchievementCollection.metricTypeCount') }}</div>
              <div class="metric-value">{{ collectionSummary.stats?.byType?.length ?? 0 }}</div>
              <div class="metric-desc">{{ t('rpmAchievementCollection.metricTypeCountDesc') }}</div>
            </el-card>
          </el-col>
          <el-col :xs="24" :sm="8">
            <el-card shadow="never" class="metric-card">
              <div class="metric-title">{{ t('rpmAchievementCollection.metricLatestPublish') }}</div>
              <div class="metric-value metric-date">{{ collectionSummary.lastPublishDate || t('rpmWorkflowHandle.empty') }}</div>
              <div class="metric-desc">{{ t('rpmAchievementCollection.metricLatestPublishDesc') }}</div>
            </el-card>
          </el-col>
        </el-row>

        <div v-if="collectionSummary" class="mb-3">
          <div class="flex flex-wrap items-center gap-2 mb-2">
            <span class="text-gray-600">{{ t('rpmAchievementCollection.byTypeSummary') }}</span>
            <el-tag type="primary" effect="plain">{{ t('rpmAchievement.totalCount') }} {{ collectionSummary.stats?.totalCount ?? 0 }}</el-tag>
            <template v-for="t in collectionSummary.stats?.byType || []" :key="t.achvType || ''">
              <dict-tag :options="rpm_achv_type" :value="t.achvType" />
              <span class="text-gray-500">× {{ t.count ?? 0 }}</span>
            </template>
          </div>
          <el-descriptions v-if="collectionSummary.lastPublishDate" :column="1" border size="small" class="max-w-xl">
            <el-descriptions-item :label="t('rpmAchievement.publishDate')">{{ collectionSummary.lastPublishDate }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <el-row :gutter="10" class="mb8 action-panel">
          <el-col :span="1.5">
            <el-button
              v-hasPermi="['rpm:achievementCollection:export']"
              type="warning"
              plain
              icon="Download"
              :disabled="!queryParams.projectId"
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

        <el-table v-loading="loading" border stripe :data="dataList">
          <el-table-column :label="t('rpmAchievement.achvTitle')" prop="achvTitle" min-width="180" show-overflow-tooltip />
          <el-table-column :label="t('rpmAchievement.achvType')" prop="achvType" width="120">
            <template #default="scope">
              <dict-tag :options="rpm_achv_type" :value="scope.row.achvType" />
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmAchievement.achvNo')" prop="achvNo" min-width="120" show-overflow-tooltip />
          <el-table-column :label="t('rpmAchievement.publishDate')" prop="publishDate" width="120" />
        </el-table>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
      <el-empty v-else :description="t('rpmProjectFile.emptySelectProject')" />
    </el-card>
  </div>
</template>

<script setup name="RpmAchievementCollection" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { AchievementCollectionSummaryVO, getAchievementCollectionSummary, listAchievementCollection } from '@/api/rpm/project/achievementCollection';
import type { AchievementVO } from '@/api/rpm/project/achievement';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_achv_type } = toRefs<any>(proxy?.useDict('rpm_achv_type'));
const router = useRouter();

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const collectionSummary = ref<AchievementCollectionSummaryVO | null>(null);
const dataList = ref<AchievementVO[]>([]);
const loading = ref(false);
const total = ref(0);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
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
  if (!queryParams.projectId) {
    collectionSummary.value = null;
    return;
  }
  try {
    const res = await getAchievementCollectionSummary(queryParams.projectId);
    collectionSummary.value = res.data || null;
  } catch {
    collectionSummary.value = null;
  }
};

const getList = async () => {
  if (!queryParams.projectId) return;
  loading.value = true;
  try {
    const res = await listAchievementCollection({
      projectId: queryParams.projectId,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    });
    dataList.value = res.rows || [];
    total.value = res.total || 0;
    await loadSummary();
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  if (!queryParams.projectId) {
    collectionSummary.value = null;
    dataList.value = [];
    total.value = 0;
    return;
  }
  getList();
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
  if (!queryParams.projectId) return;
  router.push({ path: '/rpm/achv/achievement', query: { projectId: String(queryParams.projectId) } });
};

onMounted(loadProjectOptions);
</script>

<style scoped>
.rpm-achievement-collection {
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

.metric-date {
  font-size: 18px;
}

.metric-desc {
  color: #909399;
  font-size: 12px;
}

.action-panel {
  padding: 10px 6px;
  border-radius: 10px;
  background: #f3f4f5;
  margin-bottom: 12px;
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
