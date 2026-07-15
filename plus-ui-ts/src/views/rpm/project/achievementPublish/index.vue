<template>
  <div class="page-container rpm-achievement-publish">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmAchievementPublish.title') }}</span>
          <el-select v-model="queryParams.achvType" clearable :placeholder="t('rpmAchievement.achvType')" style="width: 160px" @change="getList">
            <el-option v-for="d in rpm_achv_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
          <el-input
            v-model="queryParams.achvTitle"
            clearable
            :placeholder="t('rpmAchievementPublish.searchTitle')"
            style="width: 240px"
            @keyup.enter="getList"
            @clear="getList"
          />
          <el-button type="primary" plain icon="Search" @click="getList">{{ t('rightToolbar.search') }}</el-button>
        </div>
      </template>

      <el-alert type="info" :closable="false" show-icon class="mb-3" :title="t('rpmAchievementPublish.hint')" />

      <el-table v-loading="loading" border :data="dataList">
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmAchievement.achvTitle')" prop="achvTitle" min-width="200" show-overflow-tooltip />
        <el-table-column :label="t('rpmAchievement.achvType')" prop="achvType" width="120">
          <template #default="scope">
            <dict-tag :options="rpm_achv_type" :value="scope.row.achvType" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmAchievement.authors')" prop="authors" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('rpmAchievement.publishDate')" prop="publishDate" width="110" />
        <el-table-column :label="t('rpmAchievementPublish.portalPublishTime')" prop="publishTime" width="165" />
      </el-table>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>
  </div>
</template>

<script setup name="RpmAchievementPublish" lang="ts">
import { useI18n } from 'vue-i18n';
import { AchievementVO, listPublishedAchievement } from '@/api/rpm/project/achievement';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_achv_type } = toRefs<any>(proxy?.useDict('rpm_achv_type'));

const dataList = ref<AchievementVO[]>([]);
const loading = ref(false);
const total = ref(0);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  achvType: undefined as string | undefined,
  achvTitle: undefined as string | undefined
});

const getList = async () => {
  loading.value = true;
  try {
    const res = (await listPublishedAchievement({
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize,
      achvType: queryParams.achvType,
      achvTitle: queryParams.achvTitle
    })) as { rows?: AchievementVO[]; total?: number };
    dataList.value = res.rows || [];
    total.value = res.total ?? 0;
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  getList();
});
</script>
