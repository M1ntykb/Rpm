<template>
  <div class="page-container project-detail-page">
    <el-card shadow="never" class="detail-header-card mb-4">
      <div class="detail-header">
        <div class="detail-header__left">
          <el-button link icon="Back" @click="goBack">{{ t('common.back') }}</el-button>
          <span class="detail-header__title">{{ t('projectManage.detailPage.title') }}</span>
        </div>
        <span v-if="projectId" class="detail-header__id">ID: {{ projectId }}</span>
      </div>
    </el-card>

    <template v-if="!projectId">
      <el-alert
        type="warning"
        :closable="false"
        show-icon
        :title="paramIssue === 'invalid' ? t('projectManage.detailPage.invalidId') : t('projectManage.detailPage.missingId')"
        class="mb-4"
      />
      <el-empty
        :description="paramIssue === 'invalid' ? t('projectManage.detailPage.invalidIdHint') : t('projectManage.detailPage.missingId')"
      >
        <div class="mt-2 flex flex-wrap justify-center gap-2">
          <el-button type="primary" @click="goBack">{{ t('projectManage.detailPage.backToList') }}</el-button>
          <el-button plain @click="retryEntry">{{ t('projectManage.detailPage.retry') }}</el-button>
        </div>
      </el-empty>
    </template>

    <project-detail-content v-else :project-id="projectId" active-tab="inProgress" />
  </div>
</template>

<script setup name="RpmProjectDetail" lang="ts">
import ProjectDetailContent from './components/ProjectDetailContent.vue';
import { useI18n } from 'vue-i18n';
import { resolveRouteEntityId, resolveRouteQueryId } from '@/utils/rpm/resolveRouteQueryId';

const { t } = useI18n();
const route = useRoute();
const router = useRouter();

const projectId = computed(() => resolveRouteEntityId(route.query.projectId));

const paramIssue = computed<'missing' | 'invalid'>(() => {
  const raw = resolveRouteQueryId(route.query.projectId);
  if (raw == null) {
    return 'missing';
  }
  return projectId.value == null ? 'invalid' : 'missing';
});

const goBack = () => {
  router.push({ path: '/rpm/execution/projectManage' });
};

/** 非法参数时「重试」回到列表重新选择；合法缺失时同样回列表 */
const retryEntry = () => {
  goBack();
};
</script>

<style lang="scss" scoped>
.project-detail-page {
  min-height: calc(100vh - var(--navbar-height, 56px) - var(--tags-view-height, 34px));
}

.detail-header-card {
  border-radius: var(--card-radius, 12px);
}

.detail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;

  &__left {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }

  &__title {
    font-size: var(--font-size-lg, 16px);
    font-weight: 600;
    color: var(--text-primary, #1e293b);
  }

  &__id {
    font-size: var(--font-size-sm, 13px);
    color: var(--text-muted, #94a3b8);
  }
}
</style>
