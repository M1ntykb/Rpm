<template>
  <div class="p-2">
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

      <el-alert
        v-if="!queryParams.projectId"
        type="info"
        :closable="false"
        show-icon
        class="mb-3"
        :title="t('rpmBudgetManage.portfolioOverviewHint')"
      />

      <el-row v-if="!queryParams.projectId && portfolioStrip" :gutter="12" class="mb-3">
        <el-col :xs="24" :sm="8">
          <div class="rounded border border-[var(--el-border-color-lighter)] bg-[var(--el-fill-color-light)] p-3">
            <div class="text-sm text-[var(--el-text-color-secondary)]">{{ t('rpmBudgetManage.metricBudgetVersions') }}</div>
            <div class="mt-1 text-2xl font-bold text-[#1a237e]">{{ portfolioStrip.budgetVersionCount ?? 0 }}</div>
            <div class="mt-1 text-xs text-[var(--el-text-color-placeholder)]">{{ t('rpmBudgetManage.metricBudgetVersionsDesc') }}</div>
          </div>
        </el-col>
        <el-col :xs="24" :sm="8">
          <div class="rounded border border-[var(--el-border-color-lighter)] bg-[var(--el-fill-color-light)] p-3">
            <div class="text-sm text-[var(--el-text-color-secondary)]">{{ t('rpmBudgetManage.metricExecutionRecords') }}</div>
            <div class="mt-1 text-2xl font-bold text-[#1a237e]">{{ portfolioStrip.executionRecordCount ?? 0 }}</div>
            <div class="mt-1 text-xs text-[var(--el-text-color-placeholder)]">{{ t('rpmBudgetManage.metricExecutionRecordsDesc') }}</div>
          </div>
        </el-col>
        <el-col :xs="24" :sm="8">
          <div class="rounded border border-[var(--el-border-color-lighter)] bg-[var(--el-fill-color-light)] p-3">
            <div class="text-sm text-[var(--el-text-color-secondary)]">{{ t('rpmBudgetManage.metricCurrentItemRows') }}</div>
            <div class="mt-1 text-2xl font-bold text-[#1a237e]">{{ portfolioStrip.currentVersionItemCount ?? 0 }}</div>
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

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
            t('workflowProcessDefinition.add')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
            t('workflowProcessDefinition.edit')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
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

      <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
          <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
          <el-table-column :label="t('rpmBudget.versionNo')" prop="versionNo" width="88" />
          <el-table-column :label="t('rpmBudget.budgetName')" prop="budgetName" min-width="140" show-overflow-tooltip />
          <el-table-column :label="t('rpmBudget.totalAmountYuanShort')" prop="totalAmount" width="120" />
          <el-table-column :label="t('rpmMilestone.status')" prop="budgetStatus" width="100">
            <template #default="scope">
              <dict-tag :options="rpm_budget_status" :value="scope.row.budgetStatus" />
            </template>
          </el-table-column>
          <el-table-column :label="t('workflowTaskWait.actions')" width="140" fixed="right">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:budget:edit']" link type="primary" @click="handleUpdate(scope.row)">{{
                t('workflowProcessDefinition.edit')
              }}</el-button>
              <el-button v-hasPermi="['rpm:budget:remove']" link type="danger" @click="handleDelete(scope.row)">{{
                t('workflowProcessDefinition.delete')
              }}</el-button>
            </template>
          </el-table-column>
        </el-table>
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
        <el-form-item :label="t('rpmMilestone.status')" prop="budgetStatus">
          <el-select v-model="form.budgetStatus" style="width: 100%">
            <el-option v-for="d in rpm_budget_status" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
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
  getProjectBudget,
  listProjectBudget,
  ProjectBudgetForm,
  ProjectBudgetVO,
  updateProjectBudget
} from '@/api/rpm/project/budget';
import { BudgetManageDashboardVO, getBudgetManagePortfolioDashboard } from '@/api/rpm/project/budgetManage';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const router = useRouter();
const { rpm_budget_status } = toRefs<any>(proxy?.useDict('rpm_budget_status'));
const route = useRoute();

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const budgetOverview = ref<BudgetOverviewVO | null>(null);
/** 未选项目时：经费看板跨项目聚合（需 rpm:budgetManage:query，失败则静默） */
const portfolioStrip = ref<BudgetManageDashboardVO | null>(null);
const dataList = ref<ProjectBudgetVO[]>([]);
const loading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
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
    return;
  }
  try {
    const res = await getBudgetOverview(queryParams.projectId);
    budgetOverview.value = res.data || null;
  } catch {
    budgetOverview.value = null;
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
  }
  getList();
};

const handleSelectionChange = (selection: ProjectBudgetVO[]) => {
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
        await updateProjectBudget(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.updateSuccess'));
      } else {
        await addProjectBudget(form.value);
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
  const _ids = row?.budgetId ?? ids.value;
  await proxy?.$modal.confirm(t('rpmMilestone.deleteConfirm'));
  await delProjectBudget(_ids);
  proxy?.$modal.msgSuccess(t('rpmMilestone.deleteSuccess'));
  await getList();
};

const handleExportCollection = () => {
  if (!queryParams.projectId) return;
  proxy?.download(
    '/rpm/project/budget/export/' + queryParams.projectId,
    {},
    `rpm_budget_collection_${queryParams.projectId}_${new Date().getTime()}.xlsx`
  );
};

onMounted(async () => {
  await loadProjectOptions();
  const q = route.query.projectId;
  if (q) {
    const id = Array.isArray(q) ? q[0] : q;
    if (id != null && String(id) !== '') {
      queryParams.projectId = id as string | number;
    }
  }
  await getList();
});
</script>
