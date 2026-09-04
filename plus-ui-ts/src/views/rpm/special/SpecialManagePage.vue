<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>{{ title }}</template>
      <el-table v-loading="loading" border :data="dataList" @row-click="openDetail">
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="200" />
        <el-table-column :label="t('projectManage.tableColumns.projectStatus')" prop="projectStatus" width="120">
          <template #default="scope">
            <dict-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('projectManage.tableColumns.leader')" prop="leaderNickName" width="120" />
        <el-table-column :label="t('workflowTaskWait.actions')" width="120">
          <template #default="scope">
            <el-button link type="primary" @click.stop="openDetail(scope.row)">{{ t('rpmApproval.table.detail') }}</el-button>
          </template>
        </el-table-column>
      </el-table>
      <pagination v-show="total > 0" v-model:page="page.pageNum" v-model:limit="page.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-drawer v-model="detailVisible" size="70%" destroy-on-close :title="t('projectManage.drawer.title')">
      <template v-if="activeId">
        <el-descriptions v-if="extBlock" :column="2" border class="mb-3">
          <el-descriptions-item v-for="item in extBlock" :key="item.label" :label="item.label">{{ item.value }}</el-descriptions-item>
        </el-descriptions>
        <ProjectDetailContent :project-id="activeId" />
      </template>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { getProject, listProject } from '@/api/rpm/project';
import type { ProjectVO } from '@/api/rpm/project/types';
import ProjectDetailContent from '@/views/rpm/project/manage/components/ProjectDetailContent.vue';
import { useI18n } from 'vue-i18n';

const props = defineProps<{
  kind: 'OPEN_TOPIC' | 'COOP_RD';
}>();

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_project_status } = toRefs<any>(proxy?.useDict('rpm_project_status'));

const title = computed(() => (props.kind === 'OPEN_TOPIC' ? t('rpmSpecial.openManageTitle') : t('rpmSpecial.coopManageTitle')));
const loading = ref(false);
const total = ref(0);
const dataList = ref<ProjectVO[]>([]);
const page = reactive({ pageNum: 1, pageSize: 10 });
const detailVisible = ref(false);
const activeId = ref<string | number>();
const extBlock = ref<Array<{ label: string; value: string }>>([]);

const getList = async () => {
  loading.value = true;
  try {
    const res = await listProject({
      ...page,
      projectKind: props.kind,
      applyStatusEq: '2'
    });
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const openDetail = async (row: ProjectVO) => {
  activeId.value = row.projectId;
  const res = await getProject(row.projectId!);
  if (props.kind === 'OPEN_TOPIC' && res.data.openExt) {
    const e = res.data.openExt;
    extBlock.value = [
      { label: t('rpmSpecial.openYear'), value: String(e.openYear ?? '-') },
      { label: t('rpmSpecial.guideName'), value: e.guideName || '-' },
      { label: t('rpmSpecial.hostUnit'), value: e.hostUnit || '-' },
      { label: t('rpmSpecial.applicantOrg'), value: e.applicantOrg || '-' }
    ];
  } else if (res.data.coopExt) {
    const e = res.data.coopExt;
    extBlock.value = [
      { label: t('rpmSpecial.partnerOrgName'), value: e.partnerOrgName || '-' },
      { label: t('rpmSpecial.partnerContact'), value: e.partnerContact || '-' },
      { label: t('rpmSpecial.cooperationMode'), value: e.cooperationMode || '-' },
      { label: t('rpmSpecial.ipArrangement'), value: e.ipArrangement || '-' }
    ];
  } else {
    extBlock.value = [];
  }
  detailVisible.value = true;
};

onMounted(() => {
  void getList();
});
</script>
