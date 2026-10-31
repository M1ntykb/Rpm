<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmUpgrade.title') }}</span>
          <el-select v-model="queryParams.toCategory" clearable :placeholder="t('rpmUpgrade.filterTarget')" style="width: 160px" @change="getList">
            <el-option label="B" value="B" />
            <el-option label="A" value="A" />
          </el-select>
          <el-select v-model="queryParams.upgradeStatusEq" clearable :placeholder="t('rpmUpgrade.filterStatus')" style="width: 160px" @change="getList">
            <el-option v-for="d in rpm_upgrade_status" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </div>
      </template>

      <el-alert class="mb-3" type="info" show-icon :closable="false" :title="t('rpmUpgrade.hint')" />

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:upgrade:add']" type="primary" plain icon="Plus" @click="openCreate">{{
            t('rpmUpgrade.actions.create')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-loading="loading" border :data="dataList">
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="180" show-overflow-tooltip />
        <el-table-column :label="t('rpmUpgrade.fromCategory')" prop="fromCategory" width="80" align="center" />
        <el-table-column :label="t('rpmUpgrade.toCategory')" prop="toCategory" width="80" align="center" />
        <el-table-column :label="t('rpmUpgrade.reason')" prop="upgradeReason" min-width="200" show-overflow-tooltip />
        <el-table-column :label="t('rpmUpgrade.status')" prop="upgradeStatus" width="110" align="center">
          <template #default="scope">
            <dict-tag :options="rpm_upgrade_status" :value="scope.row.upgradeStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmUpgrade.applyTime')" prop="applyTime" width="170" />
        <el-table-column :label="t('workflowTaskWait.actions')" width="280" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['rpm:upgrade:query']" link type="primary" @click="openDetail(scope.row)">{{
              t('rpmApproval.table.detail')
            }}</el-button>
            <el-button
              v-if="scope.row.upgradeStatus === 'DRAFT'"
              v-hasPermi="['rpm:upgrade:edit']"
              link
              type="primary"
              @click="openEdit(scope.row)"
              >{{ t('rpmUpgrade.actions.edit') }}</el-button
            >
            <el-button
              v-if="scope.row.upgradeStatus === 'DRAFT'"
              v-hasPermi="['rpm:upgrade:submit']"
              link
              type="success"
              @click="handleSubmit(scope.row)"
              >{{ t('rpmUpgrade.actions.submit') }}</el-button
            >
            <el-button
              v-if="scope.row.upgradeStatus === 'DRAFT'"
              v-hasPermi="['rpm:upgrade:remove']"
              link
              type="danger"
              @click="handleDelete(scope.row)"
              >{{ t('rpmUpgrade.actions.remove') }}</el-button
            >
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="formDialog.visible" :title="formDialog.title" width="720px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="120px">
        <el-form-item :label="t('rpmUpgrade.toCategory')" prop="toCategory">
          <el-radio-group v-model="form.toCategory" :disabled="!!form.upgradeId" @change="onTargetChange">
            <el-radio value="B">C → B</el-radio>
            <el-radio value="A">B → A</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('rpmUpgrade.sourceProject')" prop="projectId">
          <el-select
            v-model="form.projectId"
            filterable
            :disabled="!!form.upgradeId"
            :placeholder="t('rpmUpgrade.sourceProjectPh')"
            style="width: 100%"
            @change="onSourceChange"
          >
            <el-option
              v-for="p in eligibleOptions"
              :key="p.projectId"
              :label="`${p.projectNo || '-'} / ${p.projectName}`"
              :value="p.projectId"
            />
          </el-select>
          <div v-if="eligibleLoaded && !eligibleOptions.length" class="text-gray-400 text-xs mt-1">{{
            t('rpmUpgrade.eligibleEmpty')
          }}</div>
        </el-form-item>
        <el-descriptions v-if="selectedSource" :column="2" border class="mb-3">
          <el-descriptions-item :label="t('rpmUpgrade.fromCategory')">{{ selectedSource.projectCategory }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmUpgrade.currentNo')">{{ selectedSource.projectNo || '-' }}</el-descriptions-item>
          <el-descriptions-item :label="t('projectApply.form.projectName.label')" :span="2">{{
            selectedSource.projectName
          }}</el-descriptions-item>
        </el-descriptions>
        <el-form-item :label="t('rpmUpgrade.plan')" prop="planId">
          <el-select v-model="form.planId" filterable :placeholder="t('rpmUpgrade.planPh')" style="width: 100%">
            <el-option v-for="p in upgradePlans" :key="p.planId" :label="`${p.planName}（${p.planYear}）`" :value="p.planId" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmUpgrade.reason')" prop="upgradeReason">
          <el-input v-model="form.upgradeReason" type="textarea" :rows="4" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('projectApply.form.expectedTarget.label')">
          <el-input v-model="form.expectedTarget" type="textarea" :rows="3" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('rpmUpgrade.planEndDate')">
          <el-date-picker v-model="form.planEndDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('rpmUpgrade.totalBudget')">
          <el-input-number v-model="form.totalBudgetAmount" :min="0" :precision="2" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formDialog.visible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" :loading="saving" @click="saveDraft">{{ t('common.save') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailDialog.visible" :title="t('rpmUpgrade.detailTitle')" width="680px" append-to-body>
      <el-descriptions v-if="detailDialog.data" :column="2" border>
        <el-descriptions-item :label="t('projectManage.tableColumns.projectNo')">{{
          detailDialog.data.projectNo || detailDialog.data.oldProjectNo
        }}</el-descriptions-item>
        <el-descriptions-item :label="t('projectManage.tableColumns.projectName')">{{ detailDialog.data.projectName }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmUpgrade.fromCategory')">{{ detailDialog.data.fromCategory }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmUpgrade.toCategory')">{{ detailDialog.data.toCategory }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmUpgrade.status')">
          <dict-tag :options="rpm_upgrade_status" :value="detailDialog.data.upgradeStatus" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('rpmUpgrade.applyTime')">{{ detailDialog.data.applyTime || '-' }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmUpgrade.reason')" :span="2">{{ detailDialog.data.upgradeReason }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmUpgrade.remark')" :span="2">{{ detailDialog.data.remark || '-' }}</el-descriptions-item>
      </el-descriptions>
      <div v-if="detailDiffRows.length" class="mt-3">
        <div class="mb-2 text-sm font-medium">{{ t('rpmUpgrade.snapshotDiff') }}</div>
        <el-table :data="detailDiffRows" border size="small">
          <el-table-column :label="t('rpmUpgrade.snapshotField')" prop="field" min-width="140" />
          <el-table-column :label="t('rpmUpgrade.snapshotBefore')" prop="before" min-width="160" show-overflow-tooltip />
          <el-table-column :label="t('rpmUpgrade.snapshotAfter')" prop="after" min-width="160" show-overflow-tooltip />
        </el-table>
      </div>
      <el-empty v-else-if="detailDialog.data" :description="t('rpmUpgrade.snapshotEmpty')" />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { addProjectUpgrade, delProjectUpgrade, getProjectUpgrade, listProjectUpgrade, listUpgradeEligible, submitProjectUpgrade, updateProjectUpgrade } from '@/api/rpm/project/upgrade';
import type { ProjectUpgradeForm, ProjectUpgradeVO } from '@/api/rpm/project/upgrade';
import { listPublishedApplyPlans } from '@/api/rpm/apply/plan';
import type { ApplyPlanOption } from '@/api/rpm/apply/plan/types';
import { getProject } from '@/api/rpm/project';
import type { ProjectVO } from '@/api/rpm/project/types';
import { useI18n } from 'vue-i18n';
import { applyRouteProjectIdToQuery, resolveRouteQueryId } from '@/utils/rpm/resolveRouteQueryId';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();
const { rpm_upgrade_status } = toRefs<any>(proxy?.useDict('rpm_upgrade_status'));

const loading = ref(false);
const saving = ref(false);
const total = ref(0);
const dataList = ref<ProjectUpgradeVO[]>([]);
const eligibleOptions = ref<ProjectVO[]>([]);
const eligibleLoaded = ref(false);
const planOptions = ref<ApplyPlanOption[]>([]);
const formRef = ref<ElFormInstance>();

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  toCategory: undefined as string | undefined,
  upgradeStatusEq: undefined as string | undefined,
  projectId: undefined as string | number | undefined
});

const form = ref<ProjectUpgradeForm>({
  toCategory: 'B'
});

const formDialog = reactive({ visible: false, title: '' });
const detailDialog = reactive<{ visible: boolean; data: ProjectUpgradeVO | null }>({ visible: false, data: null });

const formRules = computed(() => ({
  toCategory: [{ required: true, message: t('rpmUpgrade.rules.toCategory'), trigger: 'change' }],
  projectId: [{ required: true, message: t('rpmUpgrade.rules.projectId'), trigger: 'change' }],
  planId: [{ required: true, message: t('rpmUpgrade.rules.planId'), trigger: 'change' }],
  upgradeReason: [{ required: true, message: t('rpmUpgrade.rules.reason'), trigger: 'blur' }]
}));

const upgradePlans = computed(() =>
  planOptions.value.filter((p) => p.planPurpose === 'UPGRADE' && p.projectCategory === form.value.toCategory)
);

const selectedSource = computed(() => eligibleOptions.value.find((p) => String(p.projectId) === String(form.value.projectId)));

const detailDiffRows = computed(() => buildSnapshotDiff(detailDialog.data?.beforeSnapshot, detailDialog.data?.afterSnapshot));

const buildSnapshotDiff = (beforeRaw?: string, afterRaw?: string) => {
  const before = parseSnapshot(beforeRaw);
  const after = parseSnapshot(afterRaw);
  const keys = Array.from(new Set([...Object.keys(before), ...Object.keys(after)])).sort();
  return keys
    .filter((k) => String(before[k] ?? '') !== String(after[k] ?? ''))
    .map((k) => ({ field: k, before: String(before[k] ?? '-'), after: String(after[k] ?? '-') }));
};

const parseSnapshot = (raw?: string): Record<string, unknown> => {
  if (!raw?.trim()) {
    return {};
  }
  try {
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : {};
  } catch {
    return {};
  }
};

const getList = async () => {
  loading.value = true;
  try {
    const res = await listProjectUpgrade(queryParams);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const loadPlans = async () => {
  const res = await listPublishedApplyPlans('UPGRADE');
  planOptions.value = res.data || [];
};

const loadEligible = async (target: string) => {
  eligibleLoaded.value = false;
  const res = await listUpgradeEligible(target);
  eligibleOptions.value = res.data || [];
  eligibleLoaded.value = true;
};

const onTargetChange = async () => {
  form.value.projectId = undefined;
  form.value.planId = undefined;
  if (form.value.toCategory) {
    await loadEligible(form.value.toCategory);
  }
};

const onSourceChange = () => {
  const src = selectedSource.value;
  if (!src) return;
  form.value.expectedTarget = src.expectedTarget;
  form.value.progressPlan = src.progressPlan;
  form.value.planEndDate = src.planEndDate;
  form.value.totalBudgetAmount = src.totalBudgetAmount;
};

const openCreate = async () => {
  form.value = { toCategory: 'B' };
  await loadPlans();
  const qid = resolveRouteQueryId(route.query.projectId);
  if (qid) {
    try {
      const pr = await getProject(qid);
      form.value.toCategory = pr.data?.projectCategory === 'B' ? 'A' : 'B';
      form.value.projectId = qid;
    } catch {
      form.value.projectId = qid;
    }
  }
  if (form.value.toCategory) {
    await loadEligible(form.value.toCategory);
  }
  onSourceChange();
  formDialog.title = t('rpmUpgrade.actions.create');
  formDialog.visible = true;
};

const openEdit = async (row: ProjectUpgradeVO) => {
  const res = await getProjectUpgrade(row.upgradeId!);
  form.value = {
    upgradeId: res.data.upgradeId,
    projectId: res.data.projectId,
    toCategory: res.data.toCategory,
    planId: res.data.planId,
    upgradeReason: res.data.upgradeReason
  };
  await loadPlans();
  if (form.value.toCategory) {
    await loadEligible(form.value.toCategory);
  }
  formDialog.title = t('rpmUpgrade.actions.edit');
  formDialog.visible = true;
};

const saveDraft = async () => {
  await formRef.value?.validate();
  saving.value = true;
  try {
    if (form.value.upgradeId) {
      await updateProjectUpgrade(form.value);
    } else {
      await addProjectUpgrade(form.value);
    }
    proxy?.$modal.msgSuccess(t('common.saveSuccess') || '保存成功');
    formDialog.visible = false;
    await getList();
  } finally {
    saving.value = false;
  }
};

const handleSubmit = async (row: ProjectUpgradeVO) => {
  await proxy?.$modal.confirm(t('rpmUpgrade.confirmSubmit', { name: row.projectName || '' }));
  await submitProjectUpgrade(row.upgradeId!);
  proxy?.$modal.msgSuccess(t('rpmUpgrade.submitSuccess'));
  await getList();
};

const handleDelete = async (row: ProjectUpgradeVO) => {
  await proxy?.$modal.confirm(t('rpmUpgrade.confirmDelete'));
  await delProjectUpgrade(row.upgradeId!);
  proxy?.$modal.msgSuccess(t('rpmUpgrade.deleteSuccess'));
  await getList();
};

const openDetail = async (row: ProjectUpgradeVO) => {
  const res = await getProjectUpgrade(row.upgradeId!);
  detailDialog.data = res.data;
  detailDialog.visible = true;
};

const applyProjectIdFromRoute = (): boolean =>
  applyRouteProjectIdToQuery(route.query.projectId, queryParams.projectId, (id) => {
    queryParams.projectId = id;
  });

onMounted(async () => {
  applyProjectIdFromRoute();
  await getList();
  if (route.query.autoCreate === '1') {
    await openCreate();
  }
});

watch(
  () => route.query.projectId,
  async () => {
    if (!applyProjectIdFromRoute()) {
      return;
    }
    queryParams.pageNum = 1;
    await getList();
  }
);
</script>
