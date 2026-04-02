<template>
  <div class="p-2">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>项目预算</span>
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

      <el-descriptions v-if="queryParams.projectId && budgetOverview" title="经费总览" :column="3" border size="small" class="mb-3">
        <el-descriptions-item label="选用版本">{{ budgetOverview.versionNo != null ? 'v' + budgetOverview.versionNo : '—' }}</el-descriptions-item>
        <el-descriptions-item label="预算状态">
          <dict-tag v-if="budgetOverview.budgetStatus != null" :options="rpm_budget_status" :value="budgetOverview.budgetStatus" />
          <span v-else>—</span>
        </el-descriptions-item>
        <el-descriptions-item label="预算总额(元)">{{ budgetOverview.budgetTotalAmount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="明细合计(元)">{{ budgetOverview.itemAmountSum ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="已执行(元)">{{ budgetOverview.executedAmount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item label="执行率">
          {{ budgetOverview.executionRatePercent != null ? budgetOverview.executionRatePercent + '%' : '—' }}
        </el-descriptions-item>
      </el-descriptions>

      <el-row v-if="queryParams.projectId" :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:budget:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()"
            >删除</el-button
          >
        </el-col>
        <el-col :span="1.5">
          <el-button
            v-hasPermi="['rpm:budget:export']"
            type="warning"
            plain
            icon="Download"
            :disabled="!queryParams.projectId"
            @click="handleExportCollection"
            >导出归集</el-button
          >
        </el-col>
      </el-row>

      <el-empty v-if="!queryParams.projectId" description="请先选择在研项目" />
      <template v-else>
        <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
          <el-table-column type="selection" width="55" align="center" />
          <el-table-column label="版本号" prop="versionNo" width="88" />
          <el-table-column label="预算名称" prop="budgetName" min-width="140" show-overflow-tooltip />
          <el-table-column label="总额(元)" prop="totalAmount" width="120" />
          <el-table-column label="状态" prop="budgetStatus" width="100">
            <template #default="scope">
              <dict-tag :options="rpm_budget_status" :value="scope.row.budgetStatus" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="scope">
              <el-button v-hasPermi="['rpm:budget:edit']" link type="primary" @click="handleUpdate(scope.row)">修改</el-button>
              <el-button v-hasPermi="['rpm:budget:remove']" link type="danger" @click="handleDelete(scope.row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
      </template>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="520px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="预算名称" prop="budgetName">
          <el-input v-model="form.budgetName" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="状态" prop="budgetStatus">
          <el-select v-model="form.budgetStatus" style="width: 100%">
            <el-option v-for="d in rpm_budget_status" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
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

<script setup name="RpmProjectBudget" lang="ts">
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

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_budget_status } = toRefs<any>(proxy?.useDict('rpm_budget_status'));
const route = useRoute();

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const budgetOverview = ref<BudgetOverviewVO | null>(null);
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

const rules = {
  budgetName: [{ required: true, message: '预算名称不能为空', trigger: 'blur' }]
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

const getList = async () => {
  if (!queryParams.projectId) return;
  loading.value = true;
  try {
    const res = await listProjectBudget({
      projectId: queryParams.projectId,
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    });
    dataList.value = res.rows || [];
    total.value = res.total || 0;
    await loadOverview();
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  if (!queryParams.projectId) {
    budgetOverview.value = null;
    dataList.value = [];
    total.value = 0;
    return;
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
  dialog.title = '新增预算';
};

const handleUpdate = async (row?: ProjectBudgetVO) => {
  resetForm();
  const id = row?.budgetId ?? ids.value[0];
  const res = await getProjectBudget(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = '修改预算';
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId) return;
    buttonLoading.value = true;
    try {
      form.value.projectId = queryParams.projectId;
      if (form.value.budgetId) {
        await updateProjectBudget(form.value);
        proxy?.$modal.msgSuccess('修改成功');
      } else {
        await addProjectBudget(form.value);
        proxy?.$modal.msgSuccess('新增成功');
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
  await proxy?.$modal.confirm('是否确认删除？');
  await delProjectBudget(_ids);
  proxy?.$modal.msgSuccess('删除成功');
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
    queryParams.projectId = id as string | number;
    await getList();
  }
});
</script>
