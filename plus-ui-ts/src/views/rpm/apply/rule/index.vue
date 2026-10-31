<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <div v-show="showSearch" class="mb-[10px]">
        <el-card shadow="hover">
          <el-form ref="queryFormRef" :model="queryParams" :inline="true">
            <el-form-item :label="t('rpmApplyRule.search.ruleName')" prop="ruleName">
              <el-input v-model="queryParams.ruleName" :placeholder="t('rpmApplyRule.search.fuzzy')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('rpmApplyRule.search.ruleCode')" prop="ruleCode">
              <el-input v-model="queryParams.ruleCode" :placeholder="t('rpmApplyRule.search.fuzzy')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('rpmApplyRule.search.projectCategory')" prop="projectCategoryEq">
              <el-select v-model="queryParams.projectCategoryEq" :placeholder="t('rpmApplyRule.search.all')" clearable>
                <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('rpmApplyRule.search.applyStage')" prop="applyStageEq">
              <el-select v-model="queryParams.applyStageEq" :placeholder="t('rpmApplyRule.search.all')" clearable>
                <el-option v-for="d in rpm_rule_apply_stage" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('rpmApplyRule.search.status')" prop="statusEq">
              <el-select v-model="queryParams.statusEq" :placeholder="t('rpmApplyRule.search.all')" clearable>
                <el-option v-for="d in rpm_rule_status" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleQuery">{{ t('rpmApplyRule.search.search') }}</el-button>
              <el-button icon="Refresh" @click="resetQuery">{{ t('rpmApplyRule.search.reset') }}</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </div>
    </transition>

    <feature-hint storage-key="rpm-applyRule-navHint" :title="t('rpmApplyRule.navHint.title')">
      <div class="text-sm leading-relaxed text-[var(--el-text-color-regular)]">
        <p>{{ t('rpmApplyRule.navHint.body') }}</p>
        <div class="mt-2 flex flex-wrap gap-x-4 gap-y-1">
          <el-link v-hasPermi="['rpm:project:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/apply/project' })">
            {{ t('rpmApplyRule.navHint.linkProject') }}
          </el-link>
          <el-link v-hasPermi="['rpm:plan:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/apply/applyPlan' })">
            {{ t('rpmApplyRule.navHint.linkPlan') }}
          </el-link>
          <el-link v-hasPermi="['rpm:project:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/execution/projectManage' })">
            {{ t('rpmApplyRule.navHint.linkPortfolio') }}
          </el-link>
        </div>
      </div>
    </feature-hint>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:rule:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
              t('rpmApplyRule.actions.add')
            }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:rule:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
              t('rpmApplyRule.actions.edit')
            }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:rule:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
              t('rpmApplyRule.actions.delete')
            }}</el-button>
          </el-col>
          <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
        </el-row>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('rpmApplyRule.table.ruleCode')" align="center" prop="ruleCode" width="140" show-overflow-tooltip />
        <el-table-column :label="t('rpmApplyRule.table.ruleName')" align="center" prop="ruleName" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('rpmApplyRule.table.category')" align="center" min-width="120">
          <template #default="scope">
            <span>{{ formatCategoryLabels(scope.row.projectCategories) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApplyRule.table.stage')" align="center" min-width="120">
          <template #default="scope">
            <span>{{ formatStageLabels(scope.row.applyStages) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApplyRule.table.fieldCode')" align="center" prop="fieldCode" width="200" show-overflow-tooltip />
        <el-table-column :label="t('rpmApplyRule.table.checkType')" align="center" prop="checkType" width="120" />
        <el-table-column :label="t('rpmApplyRule.table.checkExpr')" align="center" prop="checkExpr" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('rpmApplyRule.table.sortOrder')" align="center" prop="sortOrder" width="72" />
        <el-table-column :label="t('rpmApplyRule.table.status')" align="center" prop="status" width="88">
          <template #default="scope">
            <dict-tag :options="rpm_rule_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApplyRule.table.actions')" align="center" width="140" fixed="right" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('rpmApplyRule.table.tipEdit')" placement="top">
              <el-button v-hasPermi="['rpm:rule:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip :content="t('rpmApplyRule.table.tipDelete')" placement="top">
              <el-button v-hasPermi="['rpm:rule:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.ruleId"
          :title="row.ruleName"
          :subtitle="row.ruleCode"
          :fields="[
            { label: t('rpmApplyRule.table.category'), value: formatCategoryLabels(row.projectCategories) },
            { label: t('rpmApplyRule.table.stage'), value: formatStageLabels(row.applyStages) },
            { label: t('rpmApplyRule.table.fieldCode'), value: row.fieldCode },
            { label: t('rpmApplyRule.table.checkType'), value: row.checkType }
          ]"
        >
          <template #status>
            <dict-tag :options="rpm_rule_status" :value="row.status" />
          </template>
          <template #actions>
            <el-button v-hasPermi="['rpm:rule:edit']" link type="primary" size="small" @click="handleUpdate(row)">
              {{ t('rpmApplyRule.actions.edit') }}
            </el-button>
            <el-button v-hasPermi="['rpm:rule:remove']" link type="danger" size="small" @click="handleDelete(row)">
              {{ t('rpmApplyRule.actions.delete') }}
            </el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="720px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="ruleFormRules" label-width="110px">
        <el-form-item :label="t('rpmApplyRule.form.ruleCode')" prop="ruleCode">
          <el-input v-model="form.ruleCode" maxlength="100" :disabled="!!form.ruleId" />
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.ruleName')" prop="ruleName">
          <el-input v-model="form.ruleName" maxlength="200" />
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.projectCategories')" prop="projectCategories">
          <el-select
            v-model="form.projectCategories"
            multiple
            collapse-tags
            collapse-tags-tooltip
            :placeholder="t('rpmApplyRule.form.selectPlaceholder')"
            style="width: 100%"
          >
            <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.applyStages')" prop="applyStages">
          <el-select v-model="form.applyStages" multiple collapse-tags collapse-tags-tooltip style="width: 100%">
            <el-option v-for="d in rpm_rule_apply_stage" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.fieldCode')" prop="fieldCode">
          <el-input
            v-model="form.fieldCode"
            :disabled="form.checkType === 'MATERIAL_REQUIRED'"
            :placeholder="t('rpmApplyRule.form.fieldCodePh')"
            maxlength="100"
          />
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.checkType')" prop="checkType">
          <el-select
            v-model="form.checkType"
            :placeholder="t('rpmApplyRule.form.selectPlaceholder')"
            filterable
            style="width: 100%"
            @change="onCheckTypeChange"
          >
            <el-option v-for="d in rpm_rule_check_type" :key="d.value" :label="d.label" :value="d.value" />
            <el-option :label="t('rpmApplyContinuity.materialRule')" value="MATERIAL_REQUIRED" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.checkExpr')" prop="checkExpr">
          <el-input v-model="form.checkExpr" type="textarea" :rows="2" :placeholder="t('rpmApplyRule.form.checkExprPh')" maxlength="1000" />
          <p v-if="form.checkType === 'MATERIAL_REQUIRED'" class="text-sm text-[var(--el-text-color-secondary)]">
            {{ t('rpmApplyContinuity.materialRuleHint') }}
          </p>
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.errorMessage')" prop="errorMessage">
          <el-input v-model="form.errorMessage" maxlength="500" />
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.sortOrder')" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" controls-position="right" />
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.status')" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="d in rpm_rule_status" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmApplyRule.form.remark')" prop="remark">
          <el-input v-model="form.remark" maxlength="500" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('rpmApplyRule.dialog.ok') }}</el-button>
          <el-button @click="cancel">{{ t('rpmApplyRule.dialog.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmApplyRule" lang="ts">
import { computed } from 'vue';
import { useI18n } from 'vue-i18n';
import { useRouter } from 'vue-router';
import { listApplyRule, getApplyRule, delApplyRule, addApplyRule, updateApplyRule } from '@/api/rpm/apply/rule';
import { ApplyRuleForm, ApplyRuleQuery, ApplyRuleVO } from '@/api/rpm/apply/rule/types';
import type { FormRules } from 'element-plus';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { t } = useI18n();
const router = useRouter();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_project_category, rpm_rule_apply_stage, rpm_rule_check_type, rpm_rule_status } = toRefs<any>(
  proxy?.useDict('rpm_project_category', 'rpm_rule_apply_stage', 'rpm_rule_check_type', 'rpm_rule_status')
);
const { isMobile, showSearch } = useMobileListView();

const dataList = ref<ApplyRuleVO[]>([]);
const buttonLoading = ref(false);
const loading = ref(true);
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

const data = reactive({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    ruleName: undefined,
    ruleCode: undefined,
    projectCategoryEq: undefined,
    applyStageEq: undefined,
    statusEq: undefined
  } as ApplyRuleQuery
});

const { queryParams, form } = toRefs(data);

const onCheckTypeChange = (type: string) => {
  if (type === 'MATERIAL_REQUIRED') form.value.fieldCode = 'project_material';
  else if (form.value.fieldCode === 'project_material') form.value.fieldCode = undefined;
};

const ruleFormRules = computed<FormRules>(() => ({
  ruleCode: [{ required: true, message: t('rpmApplyRule.rules.ruleCode'), trigger: 'blur' }],
  ruleName: [{ required: true, message: t('rpmApplyRule.rules.ruleName'), trigger: 'blur' }],
  projectCategories: [{ required: true, message: t('rpmApplyRule.rules.projectCategories'), trigger: 'change' }],
  applyStages: [{ required: true, message: t('rpmApplyRule.rules.applyStages'), trigger: 'change' }],
  fieldCode: [{ required: true, message: t('rpmApplyRule.rules.fieldCode'), trigger: 'blur' }],
  checkType: [{ required: true, message: t('rpmApplyRule.rules.checkType'), trigger: 'change' }],
  errorMessage: [{ required: true, message: t('rpmApplyRule.rules.errorMessage'), trigger: 'blur' }]
}));

const formatByDict = (values: string[] | undefined, options: any[]) => {
  if (!values?.length) return t('rpmApplyRule.table.emptyCell');
  const map = new Map((options || []).map((o: any) => [String(o.value), o.label]));
  return values.map((v) => map.get(String(v)) || v).join(' / ');
};

const formatCategoryLabels = (values?: string[]) => formatByDict(values, rpm_project_category.value || []);
const formatStageLabels = (values?: string[]) => formatByDict(values, rpm_rule_apply_stage.value || []);

const getList = async () => {
  loading.value = true;
  try {
    const res = await listApplyRule(queryParams.value);
    dataList.value = res.rows;
    total.value = res.total;
  } finally {
    loading.value = false;
  }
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
  dialog.title = t('rpmApplyRule.dialogTitle.add');
};

const handleUpdate = async (row?: ApplyRuleVO) => {
  reset();
  const id = row?.ruleId ?? ids.value[0];
  const res = await getApplyRule(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('rpmApplyRule.dialogTitle.edit');
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      buttonLoading.value = true;
      try {
        if (form.value.ruleId) {
          await updateApplyRule(form.value);
          proxy?.$modal.msgSuccess(t('rpmApplyRule.msg.updateOk'));
        } else {
          await addApplyRule(form.value);
          proxy?.$modal.msgSuccess(t('rpmApplyRule.msg.addOk'));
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
  await proxy?.$modal.confirm(t('rpmApplyRule.confirm.delete'));
  await delApplyRule(_ids);
  proxy?.$modal.msgSuccess(t('rpmApplyRule.msg.deleteOk'));
  await getList();
};

onMounted(() => {
  getList();
});
</script>
