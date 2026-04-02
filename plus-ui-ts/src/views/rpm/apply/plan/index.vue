<template>
  <div class="p-2">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <div v-show="showSearch" class="mb-[10px]">
        <el-card shadow="hover">
          <el-form ref="queryFormRef" :model="queryParams" :inline="true">
            <el-form-item label="计划名称" prop="planName">
              <el-input v-model="queryParams.planName" placeholder="模糊查询" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="年度" prop="planYear">
              <el-input-number v-model="queryParams.planYear" :min="2000" :max="2100" controls-position="right" clearable />
            </el-form-item>
            <el-form-item label="计划状态" prop="planStatusEq">
              <el-select v-model="queryParams.planStatusEq" placeholder="全部" clearable>
                <el-option v-for="d in rpm_plan_status" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="项目类别" prop="projectCategory">
              <el-select v-model="queryParams.projectCategory" placeholder="全部" clearable>
                <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
              <el-button icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </div>
    </transition>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:plan:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:plan:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:plan:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()"
              >删除</el-button
            >
          </el-col>
          <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="计划名称" align="center" prop="planName" min-width="160" show-overflow-tooltip />
        <el-table-column label="年度" align="center" prop="planYear" width="80" />
        <el-table-column label="编号" align="center" prop="planCode" width="120" show-overflow-tooltip />
        <el-table-column label="类别" align="center" prop="projectCategory" width="72" />
        <el-table-column label="状态" align="center" prop="planStatus" width="100">
          <template #default="scope">
            <dict-tag :options="rpm_plan_status" :value="scope.row.planStatus" />
          </template>
        </el-table-column>
        <el-table-column label="申报起止" align="center" min-width="200">
          <template #default="scope">
            <span>{{ scope.row.applyStartTime }} ~ {{ scope.row.applyEndTime }}</span>
          </template>
        </el-table-column>
        <el-table-column label="预申报" align="center" prop="canPreApply" width="72" />
        <el-table-column label="正式申报" align="center" prop="canFormalApply" width="88" />
        <el-table-column label="操作" align="center" width="280" fixed="right" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.planStatus === '0' || scope.row.planStatus === '3'" content="发布" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="success" @click="handlePublish(scope.row)">发布</el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.planStatus === '1'" content="截止" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="warning" @click="handleClose(scope.row)">截止</el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.planStatus === '0' || scope.row.planStatus === '1'" content="停用" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="danger" @click="handleDisable(scope.row)">停用</el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.planStatus === '3'" content="恢复草稿" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="info" @click="handleReopenDraft(scope.row)">恢复草稿</el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['rpm:plan:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="920px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="计划名称" prop="planName">
              <el-input v-model="form.planName" maxlength="200" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计划年度" prop="planYear">
              <el-input-number v-model="form.planYear" :min="2000" :max="2100" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计划编号" prop="planCode">
              <el-input v-model="form.planCode" placeholder="租户内唯一，可空" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="项目类别" prop="projectCategory">
              <el-select v-model="form.projectCategory" placeholder="请选择" style="width: 100%">
                <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="限定部门" prop="undertakingDeptId">
              <el-tree-select
                v-model="form.undertakingDeptId"
                :data="deptOptions"
                :props="{ value: 'id', label: 'label', children: 'children' } as any"
                value-key="id"
                placeholder="空表示全租户"
                check-strictly
                clearable
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计划状态" prop="planStatus">
              <el-select v-model="form.planStatus" style="width: 100%">
                <el-option v-for="d in rpm_plan_status" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="允许预申报" prop="canPreApply">
              <el-select v-model="form.canPreApply" style="width: 100%">
                <el-option label="是" value="Y" />
                <el-option label="否" value="N" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="允许正式申报" prop="canFormalApply">
              <el-select v-model="form.canFormalApply" style="width: 100%">
                <el-option label="是" value="Y" />
                <el-option label="否" value="N" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="申报开始" prop="applyStartTime">
              <el-date-picker
                v-model="form.applyStartTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="开始时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="申报截止" prop="applyEndTime">
              <el-date-picker
                v-model="form.applyEndTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="截止时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年度预算上限" prop="annualBudgetLimit">
              <el-input-number v-model="form.annualBudgetLimit" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="单项目预算上限" prop="singleBudgetLimit">
              <el-input-number v-model="form.singleBudgetLimit" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="申报指南" prop="guideContent">
              <el-input v-model="form.guideContent" type="textarea" :rows="4" maxlength="4000" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="附件OSS ID" prop="attachmentOssIds">
              <el-input v-model="form.attachmentOssIds" placeholder="多个 OSS ID 逗号分隔" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" maxlength="500" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :loading="buttonLoading" type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmApplyPlan" lang="ts">
import {
  listApplyPlan,
  getApplyPlan,
  delApplyPlan,
  addApplyPlan,
  updateApplyPlan,
  publishApplyPlan,
  closeApplyPlan,
  disableApplyPlan,
  reopenDraftApplyPlan
} from '@/api/rpm/apply/plan';
import { ApplyPlanForm, ApplyPlanQuery, ApplyPlanVO } from '@/api/rpm/apply/plan/types';
import { DeptTreeVO } from '@/api/system/dept/types';
import { deptTreeSelect } from '@/api/system/user';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_plan_status, rpm_project_category } = toRefs<any>(proxy?.useDict('rpm_plan_status', 'rpm_project_category'));

const dataList = ref<ApplyPlanVO[]>([]);
const buttonLoading = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);
const deptOptions = ref<DeptTreeVO[]>([]);

const queryFormRef = ref<ElFormInstance>();
const formRef = ref<ElFormInstance>();

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const initFormData: ApplyPlanForm = {
  planId: undefined,
  planName: undefined,
  planYear: new Date().getFullYear(),
  planCode: undefined,
  projectCategory: undefined,
  undertakingDeptId: undefined,
  planStatus: '0',
  canPreApply: 'Y',
  canFormalApply: 'Y',
  applyStartTime: undefined,
  applyEndTime: undefined,
  annualBudgetLimit: undefined,
  singleBudgetLimit: undefined,
  guideContent: undefined,
  attachmentOssIds: undefined,
  remark: undefined
};

const data = reactive<PageData<ApplyPlanForm, ApplyPlanQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    planName: undefined,
    planYear: undefined,
    planStatusEq: undefined,
    projectCategory: undefined
  },
  rules: {
    planName: [{ required: true, message: '计划名称不能为空', trigger: 'blur' }],
    planYear: [{ required: true, message: '计划年度不能为空', trigger: 'change' }],
    projectCategory: [{ required: true, message: '项目类别不能为空', trigger: 'change' }],
    applyStartTime: [{ required: true, message: '申报开始时间不能为空', trigger: 'change' }],
    applyEndTime: [{ required: true, message: '申报截止时间不能为空', trigger: 'change' }]
  }
});

const { queryParams, form, rules } = toRefs(data);

const loadDeptTree = async () => {
  const res = await deptTreeSelect();
  deptOptions.value = res.data;
};

const getList = async () => {
  loading.value = true;
  const res = await listApplyPlan(queryParams.value);
  dataList.value = res.rows;
  total.value = res.total;
  loading.value = false;
};

const cancel = () => {
  reset();
  dialog.visible = false;
};

const reset = () => {
  form.value = { ...initFormData };
  form.value.planYear = new Date().getFullYear();
  form.value.planStatus = '0';
  form.value.canPreApply = 'Y';
  form.value.canFormalApply = 'Y';
  formRef.value?.resetFields();
};

const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryFormRef.value?.resetFields();
  handleQuery();
};

const handleSelectionChange = (selection: ApplyPlanVO[]) => {
  ids.value = selection.map((item) => item.planId!);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};

const handleAdd = () => {
  reset();
  dialog.visible = true;
  dialog.title = '新增申报计划';
};

const handleUpdate = async (row?: ApplyPlanVO) => {
  reset();
  const id = row?.planId ?? ids.value[0];
  const res = await getApplyPlan(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = '修改申报计划';
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      buttonLoading.value = true;
      try {
        if (form.value.planId) {
          await updateApplyPlan(form.value);
          proxy?.$modal.msgSuccess('修改成功');
        } else {
          await addApplyPlan(form.value);
          proxy?.$modal.msgSuccess('新增成功');
        }
        dialog.visible = false;
        await getList();
      } finally {
        buttonLoading.value = false;
      }
    }
  });
};

const handleDelete = async (row?: ApplyPlanVO) => {
  const _ids = row?.planId ?? ids.value;
  await proxy?.$modal.confirm('是否确认删除选中的申报计划？');
  await delApplyPlan(_ids);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

const handlePublish = async (row: ApplyPlanVO) => {
  await proxy?.$modal.confirm('确认发布该申报计划？发布后项目可按窗口提交。');
  await publishApplyPlan(row.planId!);
  proxy?.$modal.msgSuccess('已发布');
  await getList();
};

const handleClose = async (row: ApplyPlanVO) => {
  await proxy?.$modal.confirm('确认截止该申报计划？截止后不再允许提交。');
  await closeApplyPlan(row.planId!);
  proxy?.$modal.msgSuccess('已截止');
  await getList();
};

const handleDisable = async (row: ApplyPlanVO) => {
  await proxy?.$modal.confirm('确认停用该申报计划？停用后不允许提交。');
  await disableApplyPlan(row.planId!);
  proxy?.$modal.msgSuccess('已停用');
  await getList();
};

const handleReopenDraft = async (row: ApplyPlanVO) => {
  await proxy?.$modal.confirm('确认将该申报计划恢复为草稿？');
  await reopenDraftApplyPlan(row.planId!);
  proxy?.$modal.msgSuccess('已恢复为草稿');
  await getList();
};

onMounted(() => {
  loadDeptTree();
  getList();
});
</script>
