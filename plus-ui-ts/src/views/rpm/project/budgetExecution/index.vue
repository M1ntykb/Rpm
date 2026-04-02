<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>预算执行</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            placeholder="选择在研项目"
            style="width: 320px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <el-row v-if="queryParams.projectId" :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budgetExec:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budgetExec:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budgetExec:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()"
            >删除</el-button
          >
        </el-col>
      </el-row>

      <el-empty v-if="!queryParams.projectId" description="请先选择在研项目" />
      <template v-else>
        <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="发生日期" prop="occurDate" width="120" />
          <el-table-column label="金额(元)" prop="amount" width="120" />
          <el-table-column label="预算明细" min-width="150" show-overflow-tooltip>
            <template #default="scope">
              {{ resolveBudgetItemLabel(scope.row) }}
            </template>
          </el-table-column>
          <el-table-column label="凭证号" prop="voucherNo" min-width="120" show-overflow-tooltip />
          <el-table-column label="摘要" prop="summary" min-width="160" show-overflow-tooltip />
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:budgetExec:edit']" link type="primary" @click="handleUpdate(scope.row)">修改</el-button>
              <el-button v-hasPermi="['rpm:budgetExec:remove']" link type="danger" @click="handleDelete(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="520px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="发生金额" prop="amount">
          <el-input-number v-model="form.amount" :min="0.01" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="发生日期" prop="occurDate">
          <el-date-picker v-model="form.occurDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="关联预算">
          <el-select
            v-model="dialogBudgetId"
            filterable
            clearable
            placeholder="先选预算版本（可选）"
            style="width: 100%"
            @change="onDialogBudgetChange"
          >
            <el-option v-for="b in dialogBudgetOptions" :key="b.budgetId" :label="budgetOptionLabel(b)" :value="b.budgetId!" />
          </el-select>
        </el-form-item>
        <el-form-item label="预算明细" prop="budgetItemId">
          <el-select
            v-model="form.budgetItemId"
            filterable
            clearable
            placeholder="选在对应预算下的科目（可选）"
            style="width: 100%"
            :disabled="!dialogBudgetId"
          >
            <el-option v-for="it in dialogBudgetItemOptions" :key="it.itemId" :label="budgetItemOptionLabel(it)" :value="it.itemId!" />
          </el-select>
        </el-form-item>
        <el-form-item label="凭证号" prop="voucherNo">
          <el-input v-model="form.voucherNo" maxlength="64" />
        </el-form-item>
        <el-form-item label="摘要" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="buttonLoading" type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="dialog.visible = false">取 消</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmBudgetExecution" lang="ts">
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

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();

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
  projectId: undefined as string | number | undefined
});

const initForm: BudgetExecutionForm = {
  executionId: undefined,
  projectId: undefined,
  budgetItemId: undefined,
  amount: undefined,
  occurDate: undefined,
  voucherNo: undefined,
  summary: undefined,
  remark: undefined
};

const form = ref<BudgetExecutionForm>({ ...initForm });

const rules = {
  amount: [{ required: true, message: '金额不能为空', trigger: 'change' }],
  occurDate: [{ required: true, message: '日期不能为空', trigger: 'change' }]
};

const budgetOptionLabel = (b: ProjectBudgetVO) =>
  `V${b.versionNo ?? '-'} ${b.budgetName || ''}`.trim() + (b.totalAmount != null ? `（${b.totalAmount} 元）` : '');

const budgetItemOptionLabel = (it: ProjectBudgetItemVO) => {
  const name = it.subjectName || it.subjectCode || '明细';
  return `${name}${it.amount != null ? ` · ${it.amount} 元` : ''}`;
};

const resolveBudgetItemLabel = (row: BudgetExecutionVO) => {
  const id = row.budgetItemId;
  if (id === undefined || id === null || id === '') {
    return '—';
  }
  return budgetItemLabelMap.value.get(String(id)) ?? '—';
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
  if (!queryParams.projectId) return;
  const res = await listProjectBudget({ projectId: queryParams.projectId, pageNum: 1, pageSize: 100 });
  dialogBudgetOptions.value = res.rows || [];
};

const loadDialogBudgetItems = async (budgetId: string | number) => {
  const res = await listProjectBudgetItem({ budgetId, pageNum: 1, pageSize: 500 });
  dialogBudgetItemOptions.value = res.rows || [];
};

const onDialogBudgetChange = async (budgetId: string | number | undefined | null) => {
  if (budgetId === undefined || budgetId === null || budgetId === '') {
    dialogBudgetId.value = undefined;
    dialogBudgetItemOptions.value = [];
    form.value.budgetItemId = undefined;
    return;
  }
  dialogBudgetId.value = budgetId;
  form.value.budgetItemId = undefined;
  await loadDialogBudgetItems(budgetId);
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
  if (!queryParams.projectId) return;
  loading.value = true;
  try {
    const res = await listBudgetExecution({
      projectId: queryParams.projectId,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    });
    const rows = res.rows || [];
    dataList.value = rows;
    total.value = res.total || 0;
    await hydrateBudgetItemLabels(rows);
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  budgetItemLabelMap.value = new Map();
  queryParams.pageNum = 1;
  getList();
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
  await loadDialogBudgetOptions();
  dialog.visible = true;
  dialog.title = '新增预算执行';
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
  dialog.title = '修改预算执行';
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId) return;
    buttonLoading.value = true;
    try {
      form.value.projectId = queryParams.projectId;
      if (form.value.budgetItemId === undefined || form.value.budgetItemId === null) {
        form.value.budgetItemId = undefined;
      }
      if (form.value.executionId) {
        await updateBudgetExecution(form.value);
        proxy?.$modal.msgSuccess('修改成功');
      } else {
        await addBudgetExecution(form.value);
        proxy?.$modal.msgSuccess('新增成功');
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: BudgetExecutionVO) => {
  const _ids = row?.executionId ?? ids.value;
  await proxy?.$modal.confirm('是否确认删除？');
  await delBudgetExecution(_ids);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

onMounted(async () => {
  await loadProjectOptions();
  const q = route.query.projectId;
  if (q) {
    const id = Array.isArray(q) ? q[0] : q;
    queryParams.projectId = id as string | number;
    await getList();
  }
});
</script>
