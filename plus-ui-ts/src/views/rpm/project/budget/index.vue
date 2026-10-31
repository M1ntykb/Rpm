<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmBudget.title') }}</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.filterProjectOptional')"
            style="width: 320px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <feature-hint v-if="!queryParams.projectId" storage-key="rpm-budget-portfolio" :title="t('rpmBudgetManage.portfolioOverviewHint')" />

      <el-row v-if="!queryParams.projectId && portfolioStrip" :gutter="12" class="mb-3">
        <el-col :xs="24" :sm="8">
          <div class="rounded border border-[var(--el-border-color-lighter)] bg-[var(--el-fill-color-light)] p-3">
            <div class="text-sm text-[var(--el-text-color-secondary)]">{{ t('rpmBudgetManage.metricBudgetVersions') }}</div>
            <div class="mt-1 text-2xl font-bold text-[var(--brand-primary)]">{{ portfolioStrip.budgetVersionCount ?? 0 }}</div>
            <div class="mt-1 text-xs text-[var(--el-text-color-placeholder)]">{{ t('rpmBudgetManage.metricBudgetVersionsDesc') }}</div>
          </div>
        </el-col>
        <el-col :xs="24" :sm="8">
          <div class="rounded border border-[var(--el-border-color-lighter)] bg-[var(--el-fill-color-light)] p-3">
            <div class="text-sm text-[var(--el-text-color-secondary)]">{{ t('rpmBudgetManage.metricExecutionRecords') }}</div>
            <div class="mt-1 text-2xl font-bold text-[var(--brand-primary)]">{{ portfolioStrip.executionRecordCount ?? 0 }}</div>
            <div class="mt-1 text-xs text-[var(--el-text-color-placeholder)]">{{ t('rpmBudgetManage.metricExecutionRecordsDesc') }}</div>
          </div>
        </el-col>
        <el-col :xs="24" :sm="8">
          <div class="rounded border border-[var(--el-border-color-lighter)] bg-[var(--el-fill-color-light)] p-3">
            <div class="text-sm text-[var(--el-text-color-secondary)]">{{ t('rpmBudgetManage.metricCurrentItemRows') }}</div>
            <div class="mt-1 text-2xl font-bold text-[var(--brand-primary)]">{{ portfolioStrip.currentVersionItemCount ?? 0 }}</div>
            <div class="mt-1 text-xs text-[var(--el-text-color-placeholder)]">{{ t('rpmBudgetManage.metricCurrentItemRowsDesc') }}</div>
          </div>
        </el-col>
      </el-row>

      <div v-if="!queryParams.projectId" class="mb-3">
        <el-button v-hasPermi="['rpm:budgetManage:query']" type="primary" plain @click="goBudgetManage">{{
          t('rpmBudget.goBudgetManage')
        }}</el-button>
      </div>

      <el-descriptions
        v-if="queryParams.projectId && budgetOverview"
        :title="t('rpmBudget.overviewTitle')"
        :column="3"
        border
        size="small"
        class="mb-3"
      >
        <el-descriptions-item :label="t('rpmBudget.selectedVersion')">{{
          budgetOverview.versionNo != null ? `${t('rpmBudget.versionPrefix')}${budgetOverview.versionNo}` : t('rpmWorkflowHandle.empty')
        }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmBudget.budgetStatus')">
          <dict-tag v-if="budgetOverview.budgetStatus != null" :options="rpm_budget_status" :value="budgetOverview.budgetStatus" />
          <span v-else>{{ t('rpmWorkflowHandle.empty') }}</span>
        </el-descriptions-item>
        <el-descriptions-item :label="t('rpmBudget.totalAmountYuan')">{{ budgetOverview.budgetTotalAmount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmBudget.itemAmountSumYuan')">{{ budgetOverview.itemAmountSum ?? 0 }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmBudget.executedAmountYuan')">{{ budgetOverview.executedAmount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmBudget.executionRate')">
          {{ budgetOverview.executionRatePercent != null ? `${budgetOverview.executionRatePercent}%` : t('rpmWorkflowHandle.empty') }}
        </el-descriptions-item>
      </el-descriptions>

      <el-alert
        v-if="queryParams.projectId && hrLeaderStatus"
        class="mb-3"
        :type="hrLeaderStatus.leaderMatched ? 'success' : 'warning'"
        :closable="false"
        show-icon
      >
        <template #title>
          {{ t('rpmBudget.hrLeaderTitle') }} · {{ hrLeaderStatus.providerType || '-' }}
          <el-tag v-if="hrLeaderStatus.leaderMatched" size="small" type="success" class="ml-2">{{ t('rpmBudget.hrLeaderMatched') }}</el-tag>
          <el-tag v-else size="small" type="warning" class="ml-2">{{ t('rpmBudget.hrLeaderMismatch') }}</el-tag>
        </template>
        <div class="text-sm">
          {{ t('rpmBudget.hrProjectLeader') }}{{ hrLeaderStatus.projectLeaderNickName || hrLeaderStatus.projectLeaderUserId || '-' }}
          · {{ t('rpmBudget.hrMasterLeader') }}{{ hrLeaderStatus.hrLeaderNickName || hrLeaderStatus.hrLeaderUserId || '-' }}
        </div>
        <div v-if="hrLeaderStatus.hintMessage" class="text-xs text-[var(--el-text-color-secondary)] mt-1">{{ hrLeaderStatus.hintMessage }}</div>
        <div class="mt-2">
          <el-button v-hasPermi="['rpm:budget:edit']" type="primary" plain size="small" :loading="hrSyncLoading" @click="handleHrLeaderSync">
            {{ t('rpmBudget.hrLeaderSync') }}
          </el-button>
        </div>
      </el-alert>

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
            t('workflowProcessDefinition.add')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:edit']" type="success" plain icon="Edit" :disabled="single || !canEditSelected" @click="handleUpdate()">{{
            t('workflowProcessDefinition.edit')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:edit']" type="primary" plain icon="Upload" :disabled="!canSubmitSelected" @click="handleSubmit()">{{
            t('rpmBudget.actionSubmit')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:edit']" type="warning" plain icon="Lock" :disabled="!canLockSelected" @click="handleLock()">{{
            t('rpmBudget.actionLock')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:edit']" type="info" plain icon="CopyDocument" :disabled="!canReviseSelected" @click="handleRevise()">{{
            t('rpmBudget.actionRevise')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:remove']" type="danger" plain icon="Delete" :disabled="multiple || !canDeleteSelected" @click="handleDelete()">{{
            t('workflowProcessDefinition.delete')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button
            v-hasPermi="['rpm:budget:export']"
            type="warning"
            plain
            icon="Download"
            :disabled="!queryParams.projectId"
            @click="handleExportCollection"
            >{{ t('rpmBudget.exportCollection') }}</el-button
          >
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading || versionActionLoading" border :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
          <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
          <el-table-column :label="t('rpmBudget.versionNo')" prop="versionNo" width="88" />
          <el-table-column :label="t('rpmBudget.budgetName')" prop="budgetName" min-width="140" show-overflow-tooltip />
          <el-table-column :label="t('rpmBudget.totalAmountYuanShort')" prop="totalAmount" width="160">
            <template #default="scope">
              <span>{{ scope.row.totalAmount ?? 0 }}</span>
              <el-tag v-if="!Number(scope.row.totalAmount)" type="info" size="small" class="ml-1">{{
                t('rpmBudget.emptyItemsHint')
              }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column :label="t('rpmMilestone.status')" prop="budgetStatus" width="100">
            <template #default="scope">
              <dict-tag :options="rpm_budget_status" :value="scope.row.budgetStatus" />
            </template>
          </el-table-column>
          <el-table-column :label="t('workflowTaskWait.actions')" width="280" fixed="right">
            <template #default="scope">
              <el-button
                v-if="scope.row.budgetStatus === '0'"
                v-hasPermi="['rpm:budget:edit']"
                link
                type="primary"
                @click="handleUpdate(scope.row)"
                >{{ t('workflowProcessDefinition.edit') }}</el-button
              >
              <el-button
                v-if="scope.row.budgetStatus === '0'"
                v-hasPermi="['rpm:budget:edit']"
                link
                type="primary"
                @click="handleSubmit(scope.row)"
                >{{ t('rpmBudget.actionSubmit') }}</el-button
              >
              <el-button
                v-if="scope.row.budgetStatus === '1'"
                v-hasPermi="['rpm:budget:edit']"
                link
                type="warning"
                @click="handleLock(scope.row)"
                >{{ t('rpmBudget.actionLock') }}</el-button
              >
              <el-button
                v-if="scope.row.budgetStatus === '2'"
                v-hasPermi="['rpm:budget:edit']"
                link
                type="info"
                @click="handleRevise(scope.row)"
                >{{ t('rpmBudget.actionRevise') }}</el-button
              >
              <el-button
                v-if="scope.row.budgetStatus === '0'"
                v-hasPermi="['rpm:budget:remove']"
                link
                type="danger"
                @click="handleDelete(scope.row)"
                >{{ t('workflowProcessDefinition.delete') }}</el-button
              >
            </template>
          </el-table-column>
        </el-table>

      <div v-else v-loading="loading || versionActionLoading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.budgetId"
          :title="row.projectName || row.budgetName"
          :subtitle="row.projectNo"
          :more-visible="row.budgetStatus === '0'"
          :fields="[
            { label: t('rpmBudget.budgetName'), value: row.budgetName },
            { label: t('rpmBudget.versionNo'), value: row.versionNo != null ? `V${row.versionNo}` : '—' },
            { label: t('rpmBudget.totalAmountYuanShort'), value: row.totalAmount },
            ...(!Number(row.totalAmount) ? [{ label: t('rpmBudget.emptyItemsHint'), value: t('rpmBudget.emptyItemsHint') }] : [])
          ]"
        >
          <template #status>
            <dict-tag :options="rpm_budget_status" :value="row.budgetStatus" />
          </template>
          <template #actions>
            <el-button
              v-if="row.budgetStatus === '0'"
              v-hasPermi="['rpm:budget:edit']"
              link
              type="primary"
              size="small"
              @click="handleUpdate(row)"
            >
              {{ t('workflowProcessDefinition.edit') }}
            </el-button>
            <el-button
              v-if="row.budgetStatus === '0'"
              v-hasPermi="['rpm:budget:edit']"
              link
              type="primary"
              size="small"
              @click="handleSubmit(row)"
            >
              {{ t('rpmBudget.actionSubmit') }}
            </el-button>
            <el-button
              v-if="row.budgetStatus === '1'"
              v-hasPermi="['rpm:budget:edit']"
              link
              type="warning"
              size="small"
              @click="handleLock(row)"
            >
              {{ t('rpmBudget.actionLock') }}
            </el-button>
            <el-button
              v-if="row.budgetStatus === '2'"
              v-hasPermi="['rpm:budget:edit']"
              link
              type="info"
              size="small"
              @click="handleRevise(row)"
            >
              {{ t('rpmBudget.actionRevise') }}
            </el-button>
          </template>
          <template #more>
            <el-dropdown-item v-hasPermi="['rpm:budget:remove']" @click="handleDelete(row)">
              {{ t('workflowProcessDefinition.delete') }}
            </el-dropdown-item>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="520px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select
            v-model="form.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.validationProjectRequired')"
            style="width: 100%"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmBudget.budgetName')" prop="budgetName">
          <el-input v-model="form.budgetName" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item v-if="form.budgetId" :label="t('rpmMilestone.status')">
          <dict-tag :options="rpm_budget_status" :value="form.budgetStatus" />
          <div class="mt-1 text-xs text-[var(--el-text-color-secondary)]">{{ t('rpmBudget.statusReadonlyHint') }}</div>
        </el-form-item>
        <el-form-item :label="t('workflowSpel.remark')" prop="remark">
          <el-input v-model="form.remark" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="dialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectBudget" lang="ts">
import { useI18n } from 'vue-i18n';
import { useRoute, useRouter } from 'vue-router';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  addProjectBudget,
  BudgetOverviewVO,
  delProjectBudget,
  getBudgetOverview,
  getBudgetHrLeaderStatus,
  getProjectBudget,
  listProjectBudget,
  lockProjectBudget,
  ProjectBudgetForm,
  ProjectBudgetVO,
  BudgetHrLeaderStatusVO,
  reviseProjectBudget,
  submitProjectBudget,
  syncBudgetHrLeader,
  updateProjectBudget
} from '@/api/rpm/project/budget';
import { BudgetManageDashboardVO, getBudgetManagePortfolioDashboard } from '@/api/rpm/project/budgetManage';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const router = useRouter();
const { rpm_budget_status } = toRefs<any>(proxy?.useDict('rpm_budget_status'));
const route = useRoute();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const budgetOverview = ref<BudgetOverviewVO | null>(null);
/** 未选项目时：经费看板跨项目聚合（需 rpm:budgetManage:query，失败则静默） */
const portfolioStrip = ref<BudgetManageDashboardVO | null>(null);
const dataList = ref<ProjectBudgetVO[]>([]);
const loading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const selectedRows = ref<ProjectBudgetVO[]>([]);
const single = ref(true);
const multiple = ref(true);
const versionActionLoading = ref(false);
const hrLeaderStatus = ref<BudgetHrLeaderStatusVO | null>(null);
const hrSyncLoading = ref(false);

const selectedOne = computed(() => (selectedRows.value.length === 1 ? selectedRows.value[0] : null));
const canEditSelected = computed(() => selectedOne.value?.budgetStatus === '0');
const canSubmitSelected = computed(() => selectedOne.value?.budgetStatus === '0');
const canLockSelected = computed(() => selectedOne.value?.budgetStatus === '1');
const canReviseSelected = computed(() => selectedOne.value?.budgetStatus === '2');
const canDeleteSelected = computed(() => {
  if (selectedRows.value.length === 0) return false;
  return selectedRows.value.every((r) => r.budgetStatus === '0');
});
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const initForm: ProjectBudgetForm = {
  budgetId: undefined,
  projectId: undefined,
  budgetName: undefined,
  budgetStatus: '0',
  remark: undefined
};

const form = ref<ProjectBudgetForm>({ ...initForm });

const rules = computed(() => ({
  projectId: [
    {
      validator: (_r: unknown, _v: unknown, cb: (e?: Error) => void) => {
        if (!queryParams.projectId && (form.value.projectId === undefined || form.value.projectId === null || form.value.projectId === '')) {
          cb(new Error(t('rpmCommon.validationProjectRequired')));
          return;
        }
        cb();
      },
      trigger: 'change'
    }
  ],
  budgetName: [{ required: true, message: t('rpmBudget.validationBudgetNameRequired'), trigger: 'blur' }]
}));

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

const loadOverview = async () => {
  if (!queryParams.projectId) {
    budgetOverview.value = null;
    hrLeaderStatus.value = null;
    return;
  }
  try {
    const res = await getBudgetOverview(queryParams.projectId);
    budgetOverview.value = res.data || null;
  } catch {
    budgetOverview.value = null;
  }
  await loadHrLeaderStatus();
};

const loadHrLeaderStatus = async () => {
  if (!queryParams.projectId) {
    hrLeaderStatus.value = null;
    return;
  }
  try {
    const res = await getBudgetHrLeaderStatus(queryParams.projectId);
    hrLeaderStatus.value = res.data || null;
  } catch {
    hrLeaderStatus.value = null;
  }
};

const handleHrLeaderSync = async () => {
  if (!queryParams.projectId) return;
  hrSyncLoading.value = true;
  try {
    await syncBudgetHrLeader(queryParams.projectId);
    proxy?.$modal.msgSuccess(t('rpmBudget.hrLeaderSyncSuccess'));
    await loadHrLeaderStatus();
    await getList();
  } finally {
    hrSyncLoading.value = false;
  }
};

const loadPortfolioStrip = async () => {
  portfolioStrip.value = null;
  if (queryParams.projectId != null && queryParams.projectId !== '') {
    return;
  }
  try {
    const res = await getBudgetManagePortfolioDashboard(12);
    portfolioStrip.value = res.data ?? null;
  } catch {
    portfolioStrip.value = null;
  }
};

const goBudgetManage = () => {
  router.push({ path: '/rpm/funding/budgetManage' });
};

const getList = async () => {
  loading.value = true;
  try {
    const params: Record<string, unknown> = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      params.projectId = queryParams.projectId;
    }
    const res = await listProjectBudget(params);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
    await Promise.all([loadOverview(), loadPortfolioStrip()]);
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  if (!queryParams.projectId) {
    budgetOverview.value = null;
    hrLeaderStatus.value = null;
  }
  getList();
};

const handleSelectionChange = (selection: ProjectBudgetVO[]) => {
  selectedRows.value = selection;
  ids.value = selection.map((r) => r.budgetId!);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { ...initForm, projectId: queryParams.projectId, budgetStatus: '0' };
  formRef.value?.resetFields();
};

const handleAdd = () => {
  resetForm();
  dialog.visible = true;
  dialog.title = t('rpmBudget.dialogAdd');
};

const handleUpdate = async (row?: ProjectBudgetVO) => {
  resetForm();
  const id = row?.budgetId ?? ids.value[0];
  const res = await getProjectBudget(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('rpmBudget.dialogEdit');
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const effectivePid = queryParams.projectId ?? form.value.projectId;
    if (effectivePid === undefined || effectivePid === null || effectivePid === '') return;
    buttonLoading.value = true;
    try {
      form.value.projectId = effectivePid;
      if (form.value.budgetId) {
        const payload = { ...form.value };
        delete payload.budgetStatus;
        await updateProjectBudget(payload);
        proxy?.$modal.msgSuccess(t('rpmMilestone.updateSuccess'));
      } else {
        const payload = { ...form.value };
        delete payload.budgetStatus;
        await addProjectBudget(payload);
        proxy?.$modal.msgSuccess(t('rpmMilestone.addSuccess'));
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: ProjectBudgetVO) => {
  const targets = row ? [row] : selectedRows.value;
  if (targets.some((r) => r.budgetStatus !== '0')) {
    return;
  }
  const _ids = row?.budgetId ?? ids.value;
  await proxy?.$modal.confirm(t('rpmMilestone.deleteConfirm'));
  await delProjectBudget(_ids);
  proxy?.$modal.msgSuccess(t('rpmMilestone.deleteSuccess'));
  await getList();
};

const resolveBudgetId = (row?: ProjectBudgetVO) => row?.budgetId ?? selectedOne.value?.budgetId;

const handleSubmit = async (row?: ProjectBudgetVO) => {
  const budgetId = resolveBudgetId(row);
  if (!budgetId) return;
  await proxy?.$modal.confirm(t('rpmBudget.confirmSubmit'));
  versionActionLoading.value = true;
  try {
    await submitProjectBudget(budgetId);
    proxy?.$modal.msgSuccess(t('rpmBudget.submitSuccess'));
    await getList();
  } finally {
    versionActionLoading.value = false;
  }
};

const handleLock = async (row?: ProjectBudgetVO) => {
  const budgetId = resolveBudgetId(row);
  if (!budgetId) return;
  await proxy?.$modal.confirm(t('rpmBudget.confirmLock'));
  versionActionLoading.value = true;
  try {
    await lockProjectBudget(budgetId);
    proxy?.$modal.msgSuccess(t('rpmBudget.lockSuccess'));
    await getList();
  } finally {
    versionActionLoading.value = false;
  }
};

const handleRevise = async (row?: ProjectBudgetVO) => {
  const budgetId = resolveBudgetId(row);
  if (!budgetId) return;
  await proxy?.$modal.confirm(t('rpmBudget.confirmRevise'));
  versionActionLoading.value = true;
  try {
    await reviseProjectBudget(budgetId);
    proxy?.$modal.msgSuccess(t('rpmBudget.reviseSuccess'));
    await getList();
  } finally {
    versionActionLoading.value = false;
  }
};

const handleExportCollection = () => {
  if (!queryParams.projectId) return;
  proxy?.download(
    '/rpm/project/budget/export/' + queryParams.projectId,
    {},
    `rpm_budget_collection_${queryParams.projectId}_${new Date().getTime()}.xlsx`
  );
};

const applyProjectIdFromRoute = (): boolean =>
  applyRouteProjectIdToQuery(
    route.query.projectId,
    queryParams.projectId,
    (id) => {
      queryParams.projectId = id;
    },
    projectOptions.value
  );

onMounted(async () => {
  await loadProjectOptions();
  applyProjectIdFromRoute();
  await getList();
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
