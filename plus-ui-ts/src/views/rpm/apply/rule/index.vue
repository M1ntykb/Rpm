<template>
  <div class="p-2">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <div v-show="showSearch" class="mb-[10px]">
        <el-card shadow="hover">
          <el-form ref="queryFormRef" :model="queryParams" :inline="true">
            <el-form-item label="规则名称" prop="ruleName">
              <el-input v-model="queryParams.ruleName" placeholder="模糊查询" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="规则编码" prop="ruleCode">
              <el-input v-model="queryParams.ruleCode" placeholder="模糊查询" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item label="项目类别" prop="projectCategoryEq">
              <el-select v-model="queryParams.projectCategoryEq" placeholder="全部" clearable>
                <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="适用阶段" prop="applyStageEq">
              <el-select v-model="queryParams.applyStageEq" placeholder="全部" clearable>
                <el-option v-for="d in rpm_rule_apply_stage" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="状态" prop="statusEq">
              <el-select v-model="queryParams.statusEq" placeholder="全部" clearable>
                <el-option v-for="d in rpm_rule_status" :key="d.value" :label="d.label" :value="d.value" />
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
            <el-button v-hasPermi="['rpm:rule:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:rule:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">修改</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:rule:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()"
              >删除</el-button
            >
          </el-col>
          <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="规则编码" align="center" prop="ruleCode" width="140" show-overflow-tooltip />
        <el-table-column label="规则名称" align="center" prop="ruleName" min-width="140" show-overflow-tooltip />
        <el-table-column label="类别" align="center" min-width="120">
          <template #default="scope">
            <span>{{ formatCategoryLabels(scope.row.projectCategories) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="阶段" align="center" min-width="120">
          <template #default="scope">
            <span>{{ formatStageLabels(scope.row.applyStages) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="字段编码" align="center" prop="fieldCode" width="200" show-overflow-tooltip />
        <el-table-column label="校验类型" align="center" prop="checkType" width="120" />
        <el-table-column label="表达式" align="center" prop="checkExpr" min-width="120" show-overflow-tooltip />
        <el-table-column label="排序" align="center" prop="sortOrder" width="72" />
        <el-table-column label="状态" align="center" prop="status" width="88">
          <template #default="scope">
            <dict-tag :options="rpm_rule_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="140" fixed="right" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button v-hasPermi="['rpm:rule:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['rpm:rule:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="720px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="规则编码" prop="ruleCode">
          <el-input v-model="form.ruleCode" maxlength="100" :disabled="!!form.ruleId" />
        </el-form-item>
        <el-form-item label="规则名称" prop="ruleName">
          <el-input v-model="form.ruleName" maxlength="200" />
        </el-form-item>
        <el-form-item label="项目类别" prop="projectCategories">
          <el-select v-model="form.projectCategories" multiple collapse-tags collapse-tags-tooltip placeholder="请选择" style="width: 100%">
            <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用阶段" prop="applyStages">
          <el-select v-model="form.applyStages" multiple collapse-tags collapse-tags-tooltip style="width: 100%">
            <el-option v-for="d in rpm_rule_apply_stage" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="字段编码" prop="fieldCode">
          <el-input v-model="form.fieldCode" placeholder="如 expected_target、total_budget_amount" maxlength="100" />
        </el-form-item>
        <el-form-item label="校验类型" prop="checkType">
          <el-select v-model="form.checkType" placeholder="请选择" filterable style="width: 100%">
            <el-option v-for="d in rpm_rule_check_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="校验表达式" prop="checkExpr">
          <el-input v-model="form.checkExpr" type="textarea" :rows="2" placeholder="如 1~1000000、正则、枚举值等" maxlength="1000" />
        </el-form-item>
        <el-form-item label="错误提示" prop="errorMessage">
          <el-input v-model="form.errorMessage" maxlength="500" />
        </el-form-item>
        <el-form-item label="排序" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" controls-position="right" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="d in rpm_rule_status" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" maxlength="500" />
        </el-form-item>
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

<script setup name="RpmApplyRule" lang="ts">
import { listApplyRule, getApplyRule, delApplyRule, addApplyRule, updateApplyRule } from '@/api/rpm/apply/rule';
import { ApplyRuleForm, ApplyRuleQuery, ApplyRuleVO } from '@/api/rpm/apply/rule/types';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_project_category, rpm_rule_apply_stage, rpm_rule_check_type, rpm_rule_status } = toRefs<any>(
  proxy?.useDict('rpm_project_category', 'rpm_rule_apply_stage', 'rpm_rule_check_type', 'rpm_rule_status')
);

const dataList = ref<ApplyRuleVO[]>([]);
const buttonLoading = ref(false);
const loading = ref(true);
const showSearch = ref(true);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const total = ref(0);

const queryFormRef = ref<ElFormInstance>();
const formRef = ref<ElFormInstance>();

const dialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const initFormData: ApplyRuleForm = {
  ruleId: undefined,
  ruleCode: undefined,
  ruleName: undefined,
  projectCategories: [],
  applyStages: ['1'],
  fieldCode: undefined,
  checkType: undefined,
  checkExpr: undefined,
  errorMessage: undefined,
  sortOrder: 0,
  status: '0',
  remark: undefined
};

const data = reactive<PageData<ApplyRuleForm, ApplyRuleQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    ruleName: undefined,
    ruleCode: undefined,
    projectCategoryEq: undefined,
    applyStageEq: undefined,
    statusEq: undefined
  },
  rules: {
    ruleCode: [{ required: true, message: '规则编码不能为空', trigger: 'blur' }],
    ruleName: [{ required: true, message: '规则名称不能为空', trigger: 'blur' }],
    projectCategories: [{ required: true, message: '项目类别不能为空', trigger: 'change' }],
    applyStages: [{ required: true, message: '适用阶段不能为空', trigger: 'change' }],
    fieldCode: [{ required: true, message: '字段编码不能为空', trigger: 'blur' }],
    checkType: [{ required: true, message: '校验类型不能为空', trigger: 'change' }],
    errorMessage: [{ required: true, message: '错误提示不能为空', trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs(data);

const formatByDict = (values: string[] | undefined, options: any[]) => {
  if (!values?.length) return '-';
  const map = new Map((options || []).map((o: any) => [String(o.value), o.label]));
  return values.map((v) => map.get(String(v)) || v).join(' / ');
};

const formatCategoryLabels = (values?: string[]) => formatByDict(values, rpm_project_category.value || []);
const formatStageLabels = (values?: string[]) => formatByDict(values, rpm_rule_apply_stage.value || []);

const getList = async () => {
  loading.value = true;
  const res = await listApplyRule(queryParams.value);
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
  form.value.sortOrder = 0;
  form.value.status = '0';
  form.value.applyStages = ['1'];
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

const handleSelectionChange = (selection: ApplyRuleVO[]) => {
  ids.value = selection.map((item) => item.ruleId!);
  single.value = selection.length != 1;
  multiple.value = !selection.length;
};

const handleAdd = () => {
  reset();
  dialog.visible = true;
  dialog.title = '新增申报规则';
};

const handleUpdate = async (row?: ApplyRuleVO) => {
  reset();
  const id = row?.ruleId ?? ids.value[0];
  const res = await getApplyRule(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = '修改申报规则';
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      buttonLoading.value = true;
      try {
        if (form.value.ruleId) {
          await updateApplyRule(form.value);
          proxy?.$modal.msgSuccess('修改成功');
        } else {
          await addApplyRule(form.value);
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

const handleDelete = async (row?: ApplyRuleVO) => {
  const _ids = row?.ruleId ?? ids.value;
  await proxy?.$modal.confirm('是否确认删除选中的申报规则？');
  await delApplyRule(_ids);
  proxy?.$modal.msgSuccess('删除成功');
  await getList();
};

onMounted(() => {
  getList();
});
</script>
