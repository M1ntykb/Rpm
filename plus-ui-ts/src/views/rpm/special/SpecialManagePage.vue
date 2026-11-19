<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>{{ title }}</template>
      <el-alert class="mb-3" type="info" show-icon :closable="false" :title="t('rpmSpecial.manageHint')" />
      <el-form :inline="true" :model="filters" class="mb-2">
        <el-form-item :label="t('projectManage.filters.projectNo.label')">
          <el-input v-model="filters.projectNo" :placeholder="t('projectManage.filters.projectNo.placeholder')" clearable @keyup.enter="loadAll" />
        </el-form-item>
        <el-form-item :label="t('projectManage.filters.projectName.label')">
          <el-input
            v-model="filters.projectName"
            :placeholder="t('projectManage.filters.projectName.placeholder')"
            clearable
            @keyup.enter="loadAll"
          />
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
        <el-form-item>
          <el-button type="primary" icon="Search" @click="loadAll">{{ t('projectManage.actions.search') }}</el-button>
          <el-button icon="Refresh" @click="resetFilters">{{ t('projectManage.actions.reset') }}</el-button>
        </el-form-item>
      </el-form>

      <el-tabs v-model="activeTab">
        <el-tab-pane :label="t('projectManage.tabs.inProgress')" name="inProgress">
          <el-table v-loading="loadingInProgress" border :data="inProgressList">
            <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="140" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="180" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.leader')" prop="leaderNickName" width="120" />
            <el-table-column :label="t('projectManage.tableColumns.projectStatus')" prop="projectStatus" width="120">
              <template #default="scope">
                <dict-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.actions')" width="360" fixed="right">
              <template #default="scope">
                <el-button link type="primary" @click="openDetail(scope.row)">{{ t('projectManage.tableActions.detail') }}</el-button>
                <el-button v-hasPermi="['rpm:budget:list']" link type="primary" @click="goFunding(scope.row)">{{
                  t('rpmSpecial.fundingJump')
                }}</el-button>
                <el-button link type="primary" @click="openMilestoneDetail(scope.row)">{{ t('rpmSpecial.milestoneJump') }}</el-button>
                <el-button v-hasPermi="['rpm:processRecord:query']" link type="primary" @click="goProcessRecord(scope.row)">{{
                  t('rpmSpecial.processJump')
                }}</el-button>
                <el-button
                  v-if="scope.row.deletable === true"
                  v-hasPermi="['rpm:project:remove']"
                  link
                  type="danger"
                  :disabled="deleting"
                  @click="handleDelete(scope.row)"
                >
                  {{ t('projectApply.actions.delete') }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <pagination
            v-show="inProgressTotal > 0"
            v-model:page="inProgressPage.pageNum"
            v-model:limit="inProgressPage.pageSize"
            :total="inProgressTotal"
            @pagination="loadInProgress"
          />
        </el-tab-pane>
        <el-tab-pane :label="t('projectManage.tabs.archived')" name="archived">
          <el-table v-loading="loadingArchived" border :data="archivedList">
            <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="140" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="180" show-overflow-tooltip />
            <el-table-column :label="t('projectManage.tableColumns.leader')" prop="leaderNickName" width="120" />
            <el-table-column :label="t('projectManage.tableColumns.projectStatus')" prop="projectStatus" width="120">
              <template #default="scope">
                <dict-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
              </template>
            </el-table-column>
            <el-table-column :label="t('projectManage.tableColumns.actions')" width="280" fixed="right">
              <template #default="scope">
                <el-button link type="primary" @click="openDetail(scope.row)">{{ t('projectManage.tableActions.detail') }}</el-button>
                <el-button link type="primary" @click="openMilestoneDetail(scope.row)">{{ t('rpmSpecial.milestoneJump') }}</el-button>
                <el-button v-hasPermi="['rpm:processRecord:query']" link type="primary" @click="goProcessRecord(scope.row)">{{
                  t('rpmSpecial.processJump')
                }}</el-button>
                <el-button
                  v-if="scope.row.deletable === true"
                  v-hasPermi="['rpm:project:remove']"
                  link
                  type="danger"
                  :disabled="deleting"
                  @click="handleDelete(scope.row)"
                >
                  {{ t('projectApply.actions.delete') }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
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
  </div>
</template>

<script setup lang="ts">
import { listProject } from '@/api/rpm/project';
import type { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL } from '@/api/rpm/project/projectStatusFilters';
import { useProjectDeletion } from '@/composables/rpm/useProjectDeletion';
import { useI18n } from 'vue-i18n';
import { useRouter } from 'vue-router';

const props = defineProps<{
  kind: 'OPEN_TOPIC' | 'COOP_RD';
}>();

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { deleting, deleteProjects } = useProjectDeletion();
const router = useRouter();
const { rpm_project_status } = toRefs<any>(proxy?.useDict('rpm_project_status'));

const title = computed(() => (props.kind === 'OPEN_TOPIC' ? t('rpmSpecial.openManageTitle') : t('rpmSpecial.coopManageTitle')));
const activeTab = ref('inProgress');
const loadingInProgress = ref(false);
const loadingArchived = ref(false);
const inProgressList = ref<ProjectVO[]>([]);
const archivedList = ref<ProjectVO[]>([]);
const inProgressTotal = ref(0);
const archivedTotal = ref(0);
const inProgressPage = reactive({ pageNum: 1, pageSize: 10 });
const archivedPage = reactive({ pageNum: 1, pageSize: 10 });
const filters = reactive({
  projectNo: undefined as string | undefined,
  projectName: undefined as string | undefined,
  projectStatusEq: undefined as string | undefined
});
const baseQuery = (): Omit<ProjectQuery, 'pageNum' | 'pageSize'> => ({
  projectKind: props.kind,
  applyStatusEq: '2',
  projectNo: filters.projectNo || undefined,
  projectName: filters.projectName || undefined,
  projectStatusEq: filters.projectStatusEq || undefined
});

const loadInProgress = async () => {
  loadingInProgress.value = true;
  try {
    const res = await listProject({
      ...baseQuery(),
      pageNum: inProgressPage.pageNum,
      pageSize: inProgressPage.pageSize,
      projectStatusIn: RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL
    });
    inProgressList.value = res.rows || [];
    inProgressTotal.value = res.total || 0;
  } finally {
    loadingInProgress.value = false;
  }
};

const loadArchived = async () => {
  loadingArchived.value = true;
  try {
    const res = await listProject({
      ...baseQuery(),
      pageNum: archivedPage.pageNum,
      pageSize: archivedPage.pageSize,
      projectStatusIn: 'CLOSED,ARCHIVED,TERMINATED,COMPLETED'
    });
    archivedList.value = res.rows || [];
    archivedTotal.value = res.total || 0;
  } finally {
    loadingArchived.value = false;
  }
};

const loadAll = async () => {
  inProgressPage.pageNum = 1;
  archivedPage.pageNum = 1;
  await Promise.all([loadInProgress(), loadArchived()]);
};

const handleDelete = async (row: ProjectVO) => {
  if (await deleteProjects([row])) await loadAll();
};

const resetFilters = () => {
  filters.projectNo = undefined;
  filters.projectName = undefined;
  filters.projectStatusEq = undefined;
  void loadAll();
};

const openDetail = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({
    path: '/rpm/execution/projectDetail',
    query: {
      projectId: String(row.projectId),
      title: row.projectNo || row.projectName || t('projectManage.detailPage.title')
    }
  });
};

const openMilestoneDetail = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/milestoneDetail', query: { projectId: String(row.projectId) } });
};

const goProcessRecord = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/execution/processTrace', query: { projectId: String(row.projectId) } });
};

const goFunding = (row: ProjectVO) => {
  if (!row.projectId) return;
  router.push({ path: '/rpm/funding/budget', query: { projectId: String(row.projectId) } });
};

onMounted(() => {
  void loadAll();
});
</script>
