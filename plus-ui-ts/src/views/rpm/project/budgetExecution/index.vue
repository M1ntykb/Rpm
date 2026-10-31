<template>
  <div :class="embedded ? 'project-workspace-embedded' : 'page-container'">
    <search-panel v-if="!boundProject" :model="queryParams" :collapsible="false" @search="handleProjectChange" @reset="resetProjectFilter">
      <el-form-item :label="t('rpmCommon.ownerProject')">
        <el-select
          v-model="queryParams.projectId"
          filterable
          clearable
          :placeholder="t('rpmCommon.filterProjectOptional')"
          class="page-filter-select"
          @change="handleProjectChange"
        >
          <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
      </el-form-item>
    </search-panel>

    <el-card shadow="hover">
      <feature-hint
        v-if="!queryParams.projectId && !isMobile"
        storage-key="rpm-budgetExecution-portfolio"
        :title="t('rpmBudgetManage.portfolioOverviewHint')"
      />
      <div v-if="!queryParams.projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:budgetManage:query']" type="primary" plain size="small" @click="goBudgetManage">{{
          t('rpmBudget.goBudgetManage')
        }}</el-button>
        <el-button v-hasPermi="['rpm:budget:list']" type="primary" plain size="small" @click="goBudgetList">{{
          t('rpmBudget.goProjectBudget')
        }}</el-button>
        <el-button v-hasPermi="['rpm:budgetItem:list']" type="primary" plain size="small" @click="goBudgetItem">{{
          t('rpmBudgetExecution.goBudgetItem')
        }}</el-button>
      </div>

      <action-bar>
        <el-button v-hasPermi="['rpm:budgetExec:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
          t('workflowProcessDefinition.add')
        }}</el-button>
        <el-button v-if="!embedded" v-hasPermi="['rpm:invoice:list']" type="primary" plain @click="goInvoice">{{
          t('rpmBudgetExecution.goInvoice')
        }}</el-button>
        <el-button
          v-if="!isMobile"
          v-hasPermi="['rpm:budgetExec:edit']"
          type="success"
          plain
          icon="Edit"
          :disabled="single"
          @click="handleUpdate()"
          >{{ t('workflowProcessDefinition.edit') }}</el-button
        >
        <el-button
          v-if="!isMobile"
          v-hasPermi="['rpm:budgetExec:remove']"
          type="danger"
          plain
          icon="Delete"
          :disabled="multiple"
          @click="handleDelete()"
          >{{ t('workflowProcessDefinition.delete') }}</el-button
        >
      </action-bar>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmBudgetExecution.occurDate')" prop="occurDate" width="120" />
        <el-table-column :label="t('rpmBudgetExecution.amountYuan')" prop="amount" width="120" />
        <el-table-column :label="t('rpmBudgetExecution.executionType')" prop="executionType" width="110">
          <template #default="scope">
            <dict-tag :options="rpm_budget_execution_type" :value="scope.row.executionType || 'DAILY'" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmBudgetExecution.budgetItem')" min-width="150" show-overflow-tooltip>
          <template #default="scope">
            {{ resolveBudgetItemLabel(scope.row) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmBudgetExecution.voucherNo')" prop="voucherNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('rpmBudgetExecution.summary')" prop="summary" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('workflowTaskWait.actions')" width="140" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['rpm:budgetExec:edit']" link type="primary" @click="handleUpdate(scope.row)">{{
              t('workflowProcessDefinition.edit')
            }}</el-button>
            <el-button v-hasPermi="['rpm:budgetExec:remove']" link type="danger" @click="handleDelete(scope.row)">{{
              t('workflowProcessDefinition.delete')
            }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.executionId"
          :title="row.projectName"
          :subtitle="row.projectNo"
          :fields="[
            { label: t('rpmBudgetExecution.occurDate'), value: row.occurDate },
            { label: t('rpmBudgetExecution.amountYuan'), value: row.amount },
            {
              label: t('rpmBudgetExecution.executionType'),
              value: dictLabel(rpm_budget_execution_type, row.executionType || 'DAILY')
            },
            { label: t('rpmBudgetExecution.budgetItem'), value: resolveBudgetItemLabel(row) }
          ]"
        >
          <template #actions>
            <el-button v-hasPermi="['rpm:budgetExec:edit']" link type="primary" size="small" @click="handleUpdate(row)">
              {{ t('workflowProcessDefinition.edit') }}
            </el-button>
            <el-button v-hasPermi="['rpm:budgetExec:remove']" link type="danger" size="small" @click="handleDelete(row)">
              {{ t('workflowProcessDefinition.delete') }}
            </el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" :width="isMobile ? '92%' : '520px'" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" :label-width="isMobile ? 'auto' : '100px'" :label-position="isMobile ? 'top' : 'right'">
        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select
            v-model="form.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.validationProjectRequired')"
            style="width: 100%"
            @change="onFormProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmBudgetExecution.occurAmount')" prop="amount">
          <el-input-number v-model="form.amount" :min="0.01" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('rpmBudgetExecution.occurDate')" prop="occurDate">
          <el-date-picker v-model="form.occurDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item :label="t('rpmBudgetExecution.linkedBudget')">
          <el-select
            v-model="dialogBudgetId"
            filterable
            clearable
            :placeholder="t('rpmBudgetExecution.linkedBudgetPlaceholder')"
            style="width: 100%"
            @change="onDialogBudgetChange"
          >
            <el-option v-for="b in dialogBudgetOptions" :key="b.budgetId" :label="budgetOptionLabel(b)" :value="b.budgetId!" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmBudgetExecution.budgetItem')" prop="budgetItemId">
          <el-select
            v-model="form.budgetItemId"
            filterable
            clearable
            :placeholder="t('rpmBudgetExecution.budgetItemPlaceholder')"
            style="width: 100%"
            :disabled="!dialogBudgetId"
            @change="refreshItemBalance"
          >
            <el-option v-for="it in dialogBudgetItemOptions" :key="it.itemId" :label="budgetItemOptionLabel(it)" :value="it.itemId!" />
          </el-select>
          <div v-if="dialogBudgetId && dialogBudgetItemOptions.length === 0" class="text-xs text-[var(--el-text-color-secondary)] mt-1">
            {{ t('rpmBudgetExecution.budgetItemExecutableHint') }}
          </div>
          <div v-else-if="selectedItemBalance" class="text-xs text-[var(--el-text-color-secondary)] mt-1">
            {{ t('rpmBudgetExecution.itemBudgetYuan') }} {{ selectedItemBalance.budget }} · {{ t('rpmBudgetExecution.itemExecutedYuan') }}
            {{ selectedItemBalance.executed }} · {{ t('rpmBudgetExecution.itemRemainingYuan') }} {{ selectedItemBalance.remaining }}
          </div>
          <div v-if="itemOverBudget" class="text-xs text-[var(--el-color-warning)] mt-1">{{ t('rpmBudgetExecution.itemOverBudgetWarn') }}</div>
          <div v-if="!form.budgetItemId" class="text-xs text-[var(--el-text-color-secondary)] mt-1">{{ t('rpmBudgetExecution.noItemHint') }}</div>
        </el-form-item>
        <el-form-item :label="t('rpmBudgetExecution.executionType')" prop="executionType">
          <el-select v-model="form.executionType" :placeholder="t('workflowProcessComponents.selectPh')" style="width: 100%">
            <el-option v-for="d in rpm_budget_execution_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmBudgetExecution.voucherNo')" prop="voucherNo">
          <el-input v-model="form.voucherNo" maxlength="64" />
        </el-form-item>
        <el-form-item :label="t('rpmBudgetExecution.summary')" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
        <el-collapse class="mb-2">
          <el-collapse-item :title="t('rpmBudgetExecution.remarkMore')" name="remark">
            <el-form-item :label="t('workflowSpel.remark')" prop="remark">
              <el-input v-model="form.remark" maxlength="500" show-word-limit />
            </el-form-item>
            <el-form-item v-if="form.executionId" :label="t('rpmCommon.changeReason')" prop="changeReason">
              <el-input v-model="form.changeReason" maxlength="200" show-word-limit :placeholder="t('rpmCommon.changeReasonPlaceholder')" />
            </el-form-item>
          </el-collapse-item>
        </el-collapse>
      </el-form>
      <template #footer>
        <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="dialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmBudgetExecution" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  addBudgetExecution,
  BudgetExecutionForm,
  BudgetExecutionVO,
  delBudgetExecution,
  getBudgetExecution,
  listBudgetExecution,
  updateBudgetExecution
} from '@/api/rpm/project/budgetExecution';
import { listProjectBudget, ProjectBudgetVO } from '@/api/rpm/project/budget';
import { getProjectBudgetItem, listProjectBudgetItem, ProjectBudgetItemVO } from '@/api/rpm/project/budgetItem';
import { isExecutableBudgetItemSubjectCode } from '@/api/rpm/project/applyBudget/types';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';
import { resolveWorkspaceProjectId, type ProjectWorkspaceKey } from '@/utils/rpm/projectWorkspace';

const props = withDefaults(defineProps<{ projectId?: string | number; embedded?: boolean }>(), { embedded: false });
const emit = defineEmits<{
  (e: 'changed'): void;
  (e: 'navigate', target: ProjectWorkspaceKey): void;
}>();
const boundProject = computed(() => props.embedded || props.projectId != null);

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_budget_execution_type } = toRefs<any>(proxy?.useDict('rpm_budget_execution_type'));
const route = useRoute();
const router = useRouter();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const dictLabel = (options: Array<{ label: string; value: string | number }> | undefined, value: string | number | undefined) => {
  if (value === undefined || value === null || value === '') return '—';
  const hit = (options || []).find((d) => String(d.value) === String(value));
  return hit?.label ?? String(value);
};

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dialogBudgetOptions = ref<ProjectBudgetVO[]>([]);
const dialogBudgetItemOptions = ref<ProjectBudgetItemVO[]>([]);
/** 弹窗内选择预算版本（仅 UI，提交仍只传 budgetItemId） */
const dialogBudgetId = ref<string | number | undefined>(undefined);
/** 列表行展示的预算明细科目名（前端按 budgetItemId 聚合拉取，key 为 string） */
const budgetItemLabelMap = ref<Map<string, string>>(new Map());
const dataList = ref<BudgetExecutionVO[]>([]);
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
  projectId: resolveWorkspaceProjectId(props.projectId, undefined) as string | number | undefined
});

const initForm: BudgetExecutionForm = {
  executionId: undefined,
  projectId: undefined,
  budgetItemId: undefined,
  amount: undefined,
  occurDate: undefined,
  voucherNo: undefined,
  summary: undefined,
  executionType: 'DAILY',
  remark: undefined,
  changeReason: undefined
};

const form = ref<BudgetExecutionForm>({ ...initForm });
const itemExecutedAmount = ref(0);

const selectedItemBalance = computed(() => {
  const itemId = form.value.budgetItemId;
  if (itemId === undefined || itemId === null || itemId === '') return null;
  const item = dialogBudgetItemOptions.value.find((it) => String(it.itemId) === String(itemId));
  if (!item) return null;
  const budget = Number(item.amount ?? 0);
  let executed = itemExecutedAmount.value;
  if (form.value.executionId) {
    const self = Number(form.value.amount ?? 0);
    executed = Math.max(0, executed - self);
  }
  return {
    budget,
    executed,
    remaining: Math.round((budget - executed) * 100) / 100
  };
});

const itemOverBudget = computed(() => {
  if (!selectedItemBalance.value) return false;
  const amt = Number(form.value.amount ?? 0);
  return amt > 0 && amt > selectedItemBalance.value.remaining;
});

const todayYmd = () => {
  const d = new Date();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${d.getFullYear()}-${m}-${day}`;
};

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
  amount: [{ required: true, message: t('rpmBudgetExecution.validationAmountRequired'), trigger: 'change' }],
  occurDate: [{ required: true, message: t('rpmBudgetExecution.validationDateRequired'), trigger: 'change' }]
}));

const budgetOptionLabel = (b: ProjectBudgetVO) =>
  `V${b.versionNo ?? '-'} ${b.budgetName || ''}`.trim() + (b.totalAmount != null ? ` (${b.totalAmount} ${t('rpmBudgetItem.yuan')})` : '');

const budgetItemOptionLabel = (it: ProjectBudgetItemVO) => {
  const name = it.subjectName || it.subjectCode || t('rpmBudgetExecution.detailFallback');
  return `${name}${it.amount != null ? ` · ${it.amount} ${t('rpmBudgetItem.yuan')}` : ''}`;
};

const resolveBudgetItemLabel = (row: BudgetExecutionVO) => {
  const id = row.budgetItemId;
  if (id === undefined || id === null || id === '') {
    return t('rpmWorkflowHandle.empty');
  }
  return budgetItemLabelMap.value.get(String(id)) ?? t('rpmWorkflowHandle.empty');
};

/** 当前页执行记录：去重 budgetItemId，仅请求缓存中未出现的明细，并行聚合展示用 */
const hydrateBudgetItemLabels = async (rows: BudgetExecutionVO[]) => {
  const seen = new Set<string>();
  const uniqueIds: Array<string | number> = [];
  for (const r of rows) {
    const id = r.budgetItemId;
    if (id === undefined || id === null || id === '') {
      continue;
    }
    const key = String(id);
    if (seen.has(key)) {
      continue;
    }
    seen.add(key);
    uniqueIds.push(id);
  }
  const missing = uniqueIds.filter((itemId) => !budgetItemLabelMap.value.has(String(itemId)));
  if (!missing.length) {
    return;
  }
  const results = await Promise.all(
    missing.map(async (itemId) => {
      try {
        const res = await getProjectBudgetItem(itemId);
        const vo = res.data as ProjectBudgetItemVO | undefined;
        const label = vo?.subjectName?.trim() || vo?.subjectCode?.trim() || String(itemId);
        return { itemId, label };
      } catch {
        return { itemId, label: String(itemId) };
      }
    })
  );
  const next = new Map(budgetItemLabelMap.value);
  for (const { itemId, label } of results) {
    next.set(String(itemId), label);
  }
  budgetItemLabelMap.value = next;
};

const loadDialogBudgetOptions = async () => {
  dialogBudgetOptions.value = [];
  dialogBudgetId.value = undefined;
  dialogBudgetItemOptions.value = [];
  const pid = queryParams.projectId ?? form.value.projectId;
  if (pid === undefined || pid === null || pid === '') return;
  const res = await listProjectBudget({ projectId: pid, pageNum: 1, pageSize: 100 });
  dialogBudgetOptions.value = res.rows || [];
};

const onFormProjectChange = async () => {
  dialogBudgetId.value = undefined;
  dialogBudgetItemOptions.value = [];
  form.value.budgetItemId = undefined;
  await loadDialogBudgetOptions();
};

const loadDialogBudgetItems = async (budgetId: string | number) => {
  const res = await listProjectBudgetItem({ budgetId, pageNum: 1, pageSize: 500 });
  dialogBudgetItemOptions.value = (res.rows || []).filter((it) => isExecutableBudgetItemSubjectCode(it.subjectCode));
};

const onDialogBudgetChange = async (budgetId: string | number | undefined | null) => {
  if (budgetId === undefined || budgetId === null || budgetId === '') {
    dialogBudgetId.value = undefined;
    dialogBudgetItemOptions.value = [];
    form.value.budgetItemId = undefined;
    itemExecutedAmount.value = 0;
    return;
  }
  dialogBudgetId.value = budgetId;
  form.value.budgetItemId = undefined;
  itemExecutedAmount.value = 0;
  await loadDialogBudgetItems(budgetId);
};

const refreshItemBalance = async () => {
  itemExecutedAmount.value = 0;
  const itemId = form.value.budgetItemId;
  const pid = queryParams.projectId ?? form.value.projectId;
  if (itemId === undefined || itemId === null || itemId === '' || pid === undefined || pid === null || pid === '') return;
  try {
    const res = await listBudgetExecution({ projectId: pid, budgetItemId: itemId, pageNum: 1, pageSize: 500 });
    itemExecutedAmount.value = (res.rows || []).reduce((s, r) => s + Number(r.amount ?? 0), 0);
  } catch {
    itemExecutedAmount.value = 0;
  }
};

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

const getList = async () => {
  if (boundProject.value && !resolveWorkspaceProjectId(props.projectId, undefined)) {
    dataList.value = [];
    total.value = 0;
    return;
  }
  loading.value = true;
  try {
    const params: Record<string, unknown> = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      params.projectId = queryParams.projectId;
    }
    const res = await listBudgetExecution(params);
    const rows = res.rows || [];
    dataList.value = rows;
    total.value = res.total || 0;
    await hydrateBudgetItemLabels(rows);
  } finally {
    loading.value = false;
  }
};

const resetProjectFilter = () => {
  queryParams.projectId = undefined;
  handleProjectChange();
};

const handleProjectChange = () => {
  budgetItemLabelMap.value = new Map();
  queryParams.pageNum = 1;
  getList();
};

const goBudgetManage = () => {
  router.push({ path: '/rpm/funding/budgetManage' });
};

const goBudgetList = () => {
  router.push({ path: '/rpm/funding/budget' });
};

const goBudgetItem = () => {
  router.push({ path: '/rpm/funding/budgetItem' });
};

const goInvoice = () => {
  router.push({
    path: '/rpm/funding/invoice',
    query: queryParams.projectId ? { projectId: String(queryParams.projectId) } : {}
  });
};

const handleSelectionChange = (selection: BudgetExecutionVO[]) => {
  ids.value = selection.map((r) => r.executionId!);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { ...initForm, projectId: queryParams.projectId };
  dialogBudgetId.value = undefined;
  dialogBudgetItemOptions.value = [];
  formRef.value?.resetFields();
};

const handleAdd = async () => {
  resetForm();
  form.value.occurDate = todayYmd();
  await loadDialogBudgetOptions();
  dialog.visible = true;
  dialog.title = t('rpmBudgetExecution.dialogAdd');
};

const handleUpdate = async (row?: BudgetExecutionVO) => {
  resetForm();
  const id = row?.executionId ?? ids.value[0];
  const res = await getBudgetExecution(id);
  Object.assign(form.value, res.data);
  await loadDialogBudgetOptions();
  const itemId = form.value.budgetItemId;
  if (itemId != null && itemId !== '') {
    try {
      const itemRes = await getProjectBudgetItem(itemId);
      const bid = itemRes.data?.budgetId;
      if (bid != null && bid !== '') {
        dialogBudgetId.value = bid;
        await loadDialogBudgetItems(bid);
      }
    } catch {
      dialogBudgetId.value = undefined;
      dialogBudgetItemOptions.value = [];
    }
  }
  dialog.visible = true;
  dialog.title = t('rpmBudgetExecution.dialogEdit');
  await refreshItemBalance();
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const effectivePid = queryParams.projectId ?? form.value.projectId;
    if (effectivePid === undefined || effectivePid === null || effectivePid === '') {
      proxy?.$modal.msgWarning(t('rpmCommon.validationProjectRequired'));
      return;
    }
    if (itemOverBudget.value) {
      try {
        await proxy?.$modal.confirm(t('rpmBudgetExecution.itemOverBudgetWarn'));
      } catch {
        return;
      }
    }
    buttonLoading.value = true;
    try {
      form.value.projectId = effectivePid;
      if (form.value.budgetItemId === undefined || form.value.budgetItemId === null) {
        form.value.budgetItemId = undefined;
      }
      if (form.value.executionId) {
        await updateBudgetExecution(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.updateSuccess'));
      } else {
        await addBudgetExecution(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.addSuccess'));
      }
      dialog.visible = false;
      await getList();
      emit('changed');
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: BudgetExecutionVO) => {
  const _ids = row?.executionId ?? ids.value;
  await proxy?.$modal.confirm(t('rpmMilestone.deleteConfirm'));
  await delBudgetExecution(_ids);
  proxy?.$modal.msgSuccess(t('rpmMilestone.deleteSuccess'));
  await getList();
  emit('changed');
};

const applyProjectIdFromRoute = (): boolean =>
  applyRouteProjectIdToQuery(
    resolveWorkspaceProjectId(props.projectId, route.query.projectId, props.embedded),
    queryParams.projectId,
    (id) => {
      queryParams.projectId = id;
    },
    projectOptions.value
  );

onMounted(async () => {
  if (!boundProject.value) await loadProjectOptions();
  applyProjectIdFromRoute();
  await getList();
});

watch(
  () => [props.projectId, boundProject.value ? undefined : route.query.projectId],
  async () => {
    if (boundProject.value && !resolveWorkspaceProjectId(props.projectId, undefined)) {
      queryParams.projectId = undefined;
      dataList.value = [];
      total.value = 0;
      return;
    }
    if (!applyProjectIdFromRoute()) {
      return;
    }
    queryParams.pageNum = 1;
    await getList();
  }
);
</script>
