<template>
  <section v-loading="loading || saving" class="startup-plan-panel">
    <h3>{{ t('rpmProjectExecution.startupTitle') }}</h3>
    <p class="startup-description">{{ t('rpmProjectExecution.startupHint') }}</p>
    <el-button v-hasPermi="['rpm:milestone:add']" :loading="loading" @click="loadPreview">{{ t('rpmProjectExecution.startupPreview') }}</el-button>
    <template v-if="plan">
      <p class="startup-description">{{ plan.planStartDate?.slice(0, 10) }} — {{ plan.planEndDate?.slice(0, 10) }}</p>
      <div v-for="item in plan.milestones" :key="item.taskKey" class="startup-task">
        <el-checkbox v-model="selected[item.taskKey]" :disabled="item.existing">
          {{ item.existing ? t('rpmProjectExecution.startupExisting') : item.milestoneName }}
        </el-checkbox>
        <el-form label-position="top" :disabled="item.existing">
          <div class="startup-fields">
            <el-form-item :label="t('rpmProjectExecution.startupName')">
              <el-input v-model="item.milestoneName" maxlength="200" />
            </el-form-item>
            <el-form-item :label="t('rpmProjectExecution.startupDate')">
              <el-date-picker v-model="item.planDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
            </el-form-item>
          </div>
          <el-form-item :label="t('rpmProjectExecution.startupDeliverable')">
            <el-input v-model="item.milestoneDesc" type="textarea" :rows="2" maxlength="2000" />
          </el-form-item>
        </el-form>
      </div>
      <el-empty v-if="plan.milestones.every((item) => item.existing)" :description="t('rpmProjectExecution.startupNothing')" />
      <el-button v-else v-hasPermi="['rpm:milestone:add']" type="primary" :loading="saving" @click="confirmPlan">
        {{ t('rpmProjectExecution.startupConfirm') }}
      </el-button>
    </template>
    <p class="startup-description">{{ t('rpmProjectExecution.startupBudgetHint') }}</p>
  </section>
</template>

<script setup lang="ts">
import { confirmStartupPlan, previewStartupPlan } from '@/api/rpm/project/startup';
import type { StartupMilestone, StartupPlan } from '@/api/rpm/project/startup';
import { useI18n } from 'vue-i18n';

const props = defineProps<{ projectId: string | number }>();
const emit = defineEmits<{ changed: [] }>();
const { t } = useI18n();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const loading = ref(false);
const saving = ref(false);
const plan = ref<StartupPlan>();
const selected = reactive<Record<StartupMilestone['taskKey'], boolean>>({ OPENING: true, MID_TERM: true, FINAL_CLOSURE: true });

const loadPreview = async () => {
  loading.value = true;
  const requestedId = String(props.projectId);
  try {
    const res = await previewStartupPlan(props.projectId);
    if (requestedId !== String(props.projectId)) return;
    plan.value = res.data;
    for (const item of res.data.milestones) selected[item.taskKey] = !item.existing;
  } finally {
    loading.value = false;
  }
};

const confirmPlan = async () => {
  if (saving.value || loading.value) return;
  const rows = plan.value?.milestones.filter((item) => !item.existing && selected[item.taskKey]) || [];
  if (!rows.length) {
    proxy?.$modal.msgWarning(t('rpmProjectExecution.startupSelectionRequired'));
    return;
  }
  if (rows.some((item) => !item.planDate || !item.milestoneName.trim())) {
    proxy?.$modal.msgWarning(t('rpmProjectExecution.startupDatesRequired'));
    return;
  }
  saving.value = true;
  try {
    await confirmStartupPlan(props.projectId, rows);
    proxy?.$modal.msgSuccess(t('rpmProjectExecution.startupConfirmed'));
    emit('changed');
    await loadPreview();
  } finally {
    saving.value = false;
  }
};

watch(
  () => props.projectId,
  () => {
    plan.value = undefined;
  }
);
</script>

<style scoped>
.startup-description {
  color: var(--el-text-color-secondary);
  line-height: 1.7;
  margin: 12px 0;
}
.startup-task {
  border-bottom: 1px solid var(--el-border-color-lighter);
  padding: 20px 0 8px;
}
.startup-fields {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 20px;
  margin-top: 12px;
}
@media (max-width: 640px) {
  .startup-fields {
    grid-template-columns: 1fr;
    gap: 0;
  }
}
</style>
