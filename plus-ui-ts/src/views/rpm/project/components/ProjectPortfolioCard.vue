<template>
  <el-card shadow="hover" class="project-portfolio-card" @click="emit('detail', project)">
    <div class="card-header">
      <div class="card-title-wrap">
        <div class="card-title" :title="project.projectName || '-'">{{ project.projectName || '-' }}</div>
        <div class="card-subtitle">{{ project.projectNo || '-' }}</div>
      </div>
      <project-status-tag :options="statusOptions" :value="project.projectStatus" />
    </div>
    <div class="card-tags">
      <el-tag size="small" type="info">
        {{ t('projectManage.card.category') }}:
        <dict-tag :options="categoryOptions" :value="project.projectCategory" />
      </el-tag>
      <el-tag size="small" type="info">
        {{ t('projectManage.card.subjectAttribute') }}:
        <dict-tag :options="subjectAttributeOptions" :value="project.subjectAttribute" />
      </el-tag>
      <el-tag size="small" type="info">{{ t('projectManage.card.leader') }}: {{ project.leaderNickName || '-' }}</el-tag>
      <el-tag size="small" type="info">{{ t('projectManage.card.dept') }}: {{ project.undertakingDeptName || '-' }}</el-tag>
    </div>
    <div class="card-metrics">
      <div class="metric-item">
        <span class="metric-label">{{ t('projectManage.card.metrics.milestone') }}</span>
        <span class="metric-value">{{ overview?.milestoneCompletedCount ?? '-' }}/{{ overview?.milestoneCount ?? '-' }}</span>
      </div>
      <div class="metric-item">
        <span class="metric-label">{{ t('projectManage.card.metrics.budgetExecution') }}</span>
        <span class="metric-value">{{ overview?.budgetExecutionCount ?? '-' }}</span>
      </div>
      <div class="metric-item">
        <span class="metric-label">{{ t('projectManage.card.metrics.achievement') }}</span>
        <span class="metric-value">{{ overview?.achievementCount ?? '-' }}</span>
      </div>
    </div>
    <div class="card-footer">
      <span class="footer-item">{{ t('projectManage.card.approvePassTime') }}: {{ project.approvePassTime || '-' }}</span>
      <div class="card-actions" @click.stop>
        <el-button link type="primary" size="small" @click="emit('detail', project)">{{ t('projectManage.tableActions.detail') }}</el-button>
        <el-button link type="primary" size="small" @click="emit('milestone', project)">{{ t('projectManage.tableActions.milestoneDetail') }}</el-button>
        <project-change-quick-menu v-if="showChangeActions" :project-id="project.projectId" />
        <el-button
          v-hasPermi="['rpm:processRecord:query']"
          link
          type="primary"
          size="small"
          @click="emit('processRecord', project)"
        >
          {{ t('projectManage.tableActions.processRecord') }}
        </el-button>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { ProjectManageOverviewVO, ProjectVO } from '@/api/rpm/project/types';
import ProjectStatusTag from './ProjectStatusTag.vue';
import ProjectChangeQuickMenu from './ProjectChangeQuickMenu.vue';
import { useI18n } from 'vue-i18n';

withDefaults(
  defineProps<{
    project: ProjectVO;
    overview?: ProjectManageOverviewVO;
    categoryOptions: any[];
    statusOptions: any[];
    subjectAttributeOptions: any[];
    /** 在研卡片展示「变动申请」入口；归档卡片默认不展示 */
    showChangeActions?: boolean;
  }>(),
  { showChangeActions: false }
);

const emit = defineEmits<{
  detail: [ProjectVO];
  milestone: [ProjectVO];
  processRecord: [ProjectVO];
}>();

const { t } = useI18n();
</script>

<style scoped>
.project-portfolio-card {
  height: 100%;
  border: 1px solid #ebeef5;
  cursor: pointer;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease;
}

.project-portfolio-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 24px rgba(26, 35, 126, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.card-title {
  color: #303133;
  font-size: 16px;
  font-weight: 600;
  line-height: 1.4;
}

.card-subtitle {
  margin-top: 4px;
  color: #606266;
  font-size: 12px;
}

.card-tags {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  flex-wrap: wrap;
}

.card-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  margin-top: 12px;
  padding: 10px;
  border-radius: 10px;
  background: #f8f9ff;
}

.metric-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.metric-label {
  color: #606266;
  font-size: 12px;
}

.metric-value {
  color: #1a237e;
  font-size: 16px;
  font-weight: 700;
}

.card-footer {
  margin-top: 12px;
}

.footer-item {
  display: block;
  color: #606266;
  font-size: 12px;
}

.card-actions {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 8px;
  margin-top: 8px;
}
</style>
