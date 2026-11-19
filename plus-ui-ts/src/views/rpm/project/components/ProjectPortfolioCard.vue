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
      <el-tag size="small" type="info" round>
        {{ t('projectManage.card.category') }}:
        <dict-tag :options="categoryOptions" :value="project.projectCategory" />
      </el-tag>
      <el-tag size="small" type="info" round>{{ t('projectManage.card.leader') }}: {{ project.leaderNickName || '-' }}</el-tag>
      <el-tag size="small" type="info" round>{{ t('projectManage.card.dept') }}: {{ project.undertakingDeptName || '-' }}</el-tag>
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
        <el-button link type="primary" size="small" @click="emit('milestone', project)">{{
          t('projectManage.tableActions.milestoneDetail')
        }}</el-button>
        <el-dropdown v-if="hasMoreActions" trigger="click">
          <el-button link type="primary" size="small">
            {{ $t('common.more') }}
            <el-icon class="el-icon--right"><ArrowDown /></el-icon>
          </el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item v-for="item in changeItems" :key="item.kind" @click="onChangeCommand(item.kind)">
                {{ t(item.labelKey) }}
              </el-dropdown-item>
              <el-dropdown-item v-if="canProcessRecord" @click="emit('processRecord', project)">
                {{ t('projectManage.tableActions.processRecord') }}
              </el-dropdown-item>
              <el-dropdown-item v-if="canDelete" :disabled="deleting" @click="emit('delete', project)">
                {{ t('projectApply.actions.delete') }}
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { ArrowDown } from '@element-plus/icons-vue';
import { ProjectManageOverviewVO, ProjectVO } from '@/api/rpm/project/types';
import ProjectStatusTag from './ProjectStatusTag.vue';
import { navigateProjectChange, type ProjectChangeNavKind } from '@/composables/rpm/useProjectChangeNavigation';
import auth from '@/plugins/auth';
import { useI18n } from 'vue-i18n';

const props = withDefaults(
  defineProps<{
    project: ProjectVO;
    overview?: ProjectManageOverviewVO;
    categoryOptions: any[];
    statusOptions: any[];
    deleting?: boolean;
    /** 在研卡片展示「变动申请」入口；归档卡片默认不展示 */
    showChangeActions?: boolean;
  }>(),
  { showChangeActions: false }
);

const emit = defineEmits<{
  detail: [ProjectVO];
  milestone: [ProjectVO];
  processRecord: [ProjectVO];
  delete: [ProjectVO];
}>();

const { t } = useI18n();
const router = useRouter();

const changeMenuDefs: Array<{ kind: ProjectChangeNavKind; labelKey: string; perm: string | string[] }> = [
  { kind: 'field', labelKey: 'projectManage.card.changeMenu.field', perm: 'rpm:changeReq:list' },
  { kind: 'member', labelKey: 'projectManage.card.changeMenu.member', perm: 'rpm:changeReq:list' },
  { kind: 'status', labelKey: 'projectManage.card.changeMenu.statusHub', perm: 'rpm:statusReq:list' },
  { kind: 'collection', labelKey: 'projectManage.card.changeMenu.collection', perm: ['rpm:changeReq:list', 'rpm:collectionSubmit:add'] }
];

const hasPerm = (perm: string | string[]) => (Array.isArray(perm) ? perm.some((p) => auth.hasPermi(p)) : auth.hasPermi(perm));

const changeItems = computed(() => (props.showChangeActions ? changeMenuDefs.filter((item) => hasPerm(item.perm)) : []));
const canProcessRecord = computed(() => auth.hasPermi('rpm:processRecord:query'));
const canDelete = computed(() => props.project.deletable === true && auth.hasPermi('rpm:project:remove'));
const hasMoreActions = computed(() => changeItems.value.length > 0 || canProcessRecord.value || canDelete.value);

const onChangeCommand = (kind: ProjectChangeNavKind) => {
  if (props.project.projectId === undefined || props.project.projectId === null || props.project.projectId === '') {
    return;
  }
  navigateProjectChange(router, props.project.projectId, kind);
};
</script>

<style scoped>
.project-portfolio-card {
  height: 100%;
  border: 1px solid var(--border-light, #e2e8f0);
  border-radius: var(--card-radius, 12px);
  cursor: pointer;
  transition:
    transform var(--transition-base, 0.25s ease),
    box-shadow var(--transition-base, 0.25s ease),
    border-color var(--transition-base, 0.25s ease);
}

.project-portfolio-card:hover {
  transform: translateY(-2px);
  border-color: var(--brand-primary, #4361ee);
  box-shadow: 0 12px 24px rgba(67, 97, 238, 0.12);
}

.card-header {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.card-title {
  color: var(--text-primary, #1e293b);
  font-size: 16px;
  font-weight: 600;
  line-height: 1.4;
}

.card-subtitle {
  margin-top: 4px;
  color: var(--text-secondary, #64748b);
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
  background: var(--bg-elevated, #f8fafc);
}

.metric-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.metric-label {
  color: var(--text-secondary, #64748b);
  font-size: 12px;
}

.metric-value {
  color: var(--brand-primary, #4361ee);
  font-size: 16px;
  font-weight: 700;
}

.card-footer {
  margin-top: 12px;
}

.footer-item {
  display: block;
  color: var(--text-secondary, #64748b);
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
