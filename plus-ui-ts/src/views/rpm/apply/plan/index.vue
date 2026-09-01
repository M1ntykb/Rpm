<template>
  <div class="page-container">
    <transition :enter-active-class="proxy?.animate.searchAnimate.enter" :leave-active-class="proxy?.animate.searchAnimate.leave">
      <div v-show="showSearch" class="mb-[10px]">
        <el-card shadow="hover">
          <el-form ref="queryFormRef" :model="queryParams" :inline="true">
            <el-form-item :label="t('rpmApplyPlan.search.planName')" prop="planName">
              <el-input v-model="queryParams.planName" :placeholder="t('rpmApplyPlan.search.fuzzy')" clearable @keyup.enter="handleQuery" />
            </el-form-item>
            <el-form-item :label="t('rpmApplyPlan.search.planYear')" prop="planYear">
              <el-input-number v-model="queryParams.planYear" :min="2000" :max="2100" controls-position="right" clearable />
            </el-form-item>
            <el-form-item :label="t('rpmApplyPlan.search.planStatus')" prop="planStatusEq">
              <el-select v-model="queryParams.planStatusEq" :placeholder="t('rpmApplyPlan.search.all')" clearable>
                <el-option v-for="d in rpm_plan_status" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('rpmApplyPlan.search.projectCategory')" prop="projectCategory">
              <el-select v-model="queryParams.projectCategory" :placeholder="t('rpmApplyPlan.search.all')" clearable>
                <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item :label="t('rpmApplyPlan.search.planPurpose')" prop="planPurposeEq">
              <el-select v-model="queryParams.planPurposeEq" :placeholder="t('rpmApplyPlan.search.all')" clearable>
                <el-option v-for="d in rpm_plan_purpose" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="handleQuery">{{ t('rpmApplyPlan.search.search') }}</el-button>
              <el-button icon="Refresh" @click="resetQuery">{{ t('rpmApplyPlan.search.reset') }}</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </div>
    </transition>

    <feature-hint storage-key="rpm-applyPlan-navHint" :title="t('rpmApplyPlan.navHint.title')">
      <p>{{ t('rpmApplyPlan.navHint.body') }}</p>
      <div class="mt-2 flex flex-wrap gap-x-4 gap-y-1">
        <el-link v-hasPermi="['rpm:project:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/apply/project' })">
          {{ t('rpmApplyPlan.navHint.linkProject') }}
        </el-link>
        <el-link v-hasPermi="['rpm:rule:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/apply/applyRule' })">
          {{ t('rpmApplyPlan.navHint.linkRule') }}
        </el-link>
        <el-link v-hasPermi="['rpm:project:list']" type="primary" :underline="false" @click="router.push({ path: '/rpm/execution/projectManage' })">
          {{ t('rpmApplyPlan.navHint.linkPortfolio') }}
        </el-link>
      </div>
    </feature-hint>

    <el-card shadow="hover">
      <template #header>
        <el-row :gutter="10" class="mb8">
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:plan:add']" type="primary" plain icon="Plus" @click="handleAdd">{{ t('rpmApplyPlan.actions.add') }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:plan:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
              t('rpmApplyPlan.actions.edit')
            }}</el-button>
          </el-col>
          <el-col :span="1.5">
            <el-button v-hasPermi="['rpm:plan:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
              t('rpmApplyPlan.actions.delete')
            }}</el-button>
          </el-col>
          <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
        </el-row>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('rpmApplyPlan.table.planName')" align="center" prop="planName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmApplyPlan.table.planYear')" align="center" prop="planYear" width="80" />
        <el-table-column :label="t('rpmApplyPlan.table.planCode')" align="center" prop="planCode" width="120" show-overflow-tooltip />
        <el-table-column :label="t('rpmApplyPlan.table.category')" align="center" prop="projectCategory" width="72" />
        <el-table-column :label="t('rpmApplyPlan.table.planPurpose')" align="center" prop="planPurpose" width="110">
          <template #default="scope">
            <dict-tag :options="rpm_plan_purpose" :value="scope.row.planPurpose" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApplyPlan.table.status')" align="center" prop="planStatus" width="100">
          <template #default="scope">
            <dict-tag :options="rpm_plan_status" :value="scope.row.planStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApplyPlan.table.applyWindow')" align="center" min-width="200">
          <template #default="scope">
            <span>{{ scope.row.applyStartTime }} ~ {{ scope.row.applyEndTime }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApplyPlan.table.canPreApply')" align="center" prop="canPreApply" width="72" />
        <el-table-column :label="t('rpmApplyPlan.table.canFormalApply')" align="center" prop="canFormalApply" width="88" />
        <el-table-column :label="t('rpmApplyPlan.table.actions')" align="center" width="280" fixed="right" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip :content="t('rpmApplyPlan.table.tipEdit')" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.planStatus === '0' || scope.row.planStatus === '3'" :content="t('rpmApplyPlan.table.tipPublish')" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="success" @click="handlePublish(scope.row)">{{ t('rpmApplyPlan.table.btnPublish') }}</el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.planStatus === '1'" :content="t('rpmApplyPlan.table.tipClose')" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="warning" @click="handleClose(scope.row)">{{ t('rpmApplyPlan.table.btnClose') }}</el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.planStatus === '0' || scope.row.planStatus === '1'" :content="t('rpmApplyPlan.table.tipDisable')" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="danger" @click="handleDisable(scope.row)">{{ t('rpmApplyPlan.table.btnDisable') }}</el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.planStatus === '3'" :content="t('rpmApplyPlan.table.tipReopenDraft')" placement="top">
              <el-button v-hasPermi="['rpm:plan:edit']" link type="info" @click="handleReopenDraft(scope.row)">{{
                t('rpmApplyPlan.table.btnReopenDraft')
              }}</el-button>
            </el-tooltip>
            <el-tooltip :content="t('rpmApplyPlan.table.tipDelete')" placement="top">
              <el-button v-hasPermi="['rpm:plan:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.planId"
          :title="row.planName"
          :subtitle="row.planCode"
          :more-visible="row.planStatus === '0' || row.planStatus === '1' || row.planStatus === '3'"
          :fields="[
            { label: t('rpmApplyPlan.table.planYear'), value: row.planYear },
            { label: t('rpmApplyPlan.table.category'), value: row.projectCategory },
            { label: t('rpmApplyPlan.table.applyWindow'), value: `${row.applyStartTime || ''} ~ ${row.applyEndTime || ''}` },
            { label: t('rpmApplyPlan.table.canPreApply'), value: row.canPreApply }
          ]"
        >
          <template #status>
            <dict-tag :options="rpm_plan_status" :value="row.planStatus" />
          </template>
          <template #actions>
            <el-button v-hasPermi="['rpm:plan:edit']" link type="primary" size="small" @click="handleUpdate(row)">
              {{ t('rpmApplyPlan.actions.edit') }}
            </el-button>
            <el-button v-hasPermi="['rpm:plan:remove']" link type="danger" size="small" @click="handleDelete(row)">
              {{ t('rpmApplyPlan.actions.delete') }}
            </el-button>
          </template>
          <template #more>
            <el-dropdown-item
              v-if="row.planStatus === '0' || row.planStatus === '3'"
              v-hasPermi="['rpm:plan:edit']"
              @click="handlePublish(row)"
            >
              {{ t('rpmApplyPlan.table.btnPublish') }}
            </el-dropdown-item>
            <el-dropdown-item v-if="row.planStatus === '1'" v-hasPermi="['rpm:plan:edit']" @click="handleClose(row)">
              {{ t('rpmApplyPlan.table.btnClose') }}
            </el-dropdown-item>
            <el-dropdown-item
              v-if="row.planStatus === '0' || row.planStatus === '1'"
              v-hasPermi="['rpm:plan:edit']"
              @click="handleDisable(row)"
            >
              {{ t('rpmApplyPlan.table.btnDisable') }}
            </el-dropdown-item>
            <el-dropdown-item v-if="row.planStatus === '3'" v-hasPermi="['rpm:plan:edit']" @click="handleReopenDraft(row)">
              {{ t('rpmApplyPlan.table.btnReopenDraft') }}
            </el-dropdown-item>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" :width="dialogWidth" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="planFormRules" :label-width="formLabelWidth">
        <el-row :gutter="16">
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.planName')" prop="planName">
              <el-input v-model="form.planName" maxlength="200" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.planYear')" prop="planYear">
              <el-input-number v-model="form.planYear" :min="2000" :max="2100" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.planCode')" prop="planCode">
              <el-input v-model="form.planCode" :placeholder="t('rpmApplyPlan.form.planCodePh')" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.projectCategory')" prop="projectCategory">
              <el-select v-model="form.projectCategory" :placeholder="t('rpmApplyPlan.form.selectPlaceholder')" style="width: 100%">
                <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.planPurpose')" prop="planPurpose">
              <el-select v-model="form.planPurpose" :placeholder="t('rpmApplyPlan.form.selectPlaceholder')" style="width: 100%">
                <el-option v-for="d in rpm_plan_purpose" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.undertakingDept')" prop="undertakingDeptId">
              <el-tree-select
                v-model="form.undertakingDeptId"
                :data="deptOptions"
                :props="{ value: 'id', label: 'label', children: 'children' } as any"
                value-key="id"
                :placeholder="t('rpmApplyPlan.form.undertakingDeptPh')"
                check-strictly
                clearable
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.planStatus')" prop="planStatus">
              <el-select v-model="form.planStatus" style="width: 100%">
                <el-option v-for="d in rpm_plan_status" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.canPreApply')" prop="canPreApply">
              <el-select v-model="form.canPreApply" style="width: 100%">
                <el-option :label="t('rpmApplyPlan.form.yes')" value="Y" />
                <el-option :label="t('rpmApplyPlan.form.no')" value="N" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.canFormalApply')" prop="canFormalApply">
              <el-select v-model="form.canFormalApply" style="width: 100%">
                <el-option :label="t('rpmApplyPlan.form.yes')" value="Y" />
                <el-option :label="t('rpmApplyPlan.form.no')" value="N" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.applyStart')" prop="applyStartTime">
              <el-date-picker
                v-model="form.applyStartTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                :placeholder="t('rpmApplyPlan.form.applyStartPh')"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.applyEnd')" prop="applyEndTime">
              <el-date-picker
                v-model="form.applyEndTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                :placeholder="t('rpmApplyPlan.form.applyEndPh')"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.annualBudgetLimit')" prop="annualBudgetLimit">
              <el-input-number v-model="form.annualBudgetLimit" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :span="12">
            <el-form-item :label="t('rpmApplyPlan.form.singleBudgetLimit')" prop="singleBudgetLimit">
              <el-input-number v-model="form.singleBudgetLimit" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('rpmApplyPlan.form.guideContent')" prop="guideContent">
              <el-input v-model="form.guideContent" type="textarea" :rows="4" maxlength="4000" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('rpmApplyPlan.form.attachmentOssIds')" prop="attachmentOssIds">
              <FileUpload v-model="form.attachmentOssIds" :limit="10" :file-size="20" />
              <div class="text-gray-400 text-xs mt-1">{{ t('rpmApplyPlan.form.attachmentOssIdsHelp') }}</div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item :label="t('rpmApplyPlan.form.remark')" prop="remark">
              <el-input v-model="form.remark" maxlength="500" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('rpmApplyPlan.dialog.ok') }}</el-button>
          <el-button @click="cancel">{{ t('rpmApplyPlan.dialog.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmApplyPlan" lang="ts">
import { computed } from 'vue';
import { useI18n } from 'vue-i18n';
import { useRouter } from 'vue-router';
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
import type { FormRules } from 'element-plus';
import FileUpload from '@/components/FileUpload/index.vue';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { t } = useI18n();
const router = useRouter();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { rpm_plan_status, rpm_project_category, rpm_plan_purpose } = toRefs<any>(
  proxy?.useDict('rpm_plan_status', 'rpm_project_category', 'rpm_plan_purpose')
);
const { isMobile, showSearch } = useMobileListView();
const dialogWidth = computed(() => (isMobile.value ? '92%' : '920px'));
const formLabelWidth = computed(() => (isMobile.value ? '96px' : '120px'));

const dataList = ref<ApplyPlanVO[]>([]);
const buttonLoading = ref(false);
const loading = ref(true);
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
  planPurpose: 'NEW_APPLY',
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

const data = reactive({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    planName: undefined,
    planYear: undefined,
    planStatusEq: undefined,
    projectCategory: undefined,
    planPurposeEq: undefined
  } as ApplyPlanQuery
});

const { queryParams, form } = toRefs(data);

const planFormRules = computed<FormRules>(() => ({
  planName: [{ required: true, message: t('rpmApplyPlan.rules.planName'), trigger: 'blur' }],
  planYear: [{ required: true, message: t('rpmApplyPlan.rules.planYear'), trigger: 'change' }],
  projectCategory: [{ required: true, message: t('rpmApplyPlan.rules.projectCategory'), trigger: 'change' }],
  planPurpose: [{ required: true, message: t('rpmApplyPlan.rules.planPurpose'), trigger: 'change' }],
  applyStartTime: [{ required: true, message: t('rpmApplyPlan.rules.applyStartTime'), trigger: 'change' }],
  applyEndTime: [{ required: true, message: t('rpmApplyPlan.rules.applyEndTime'), trigger: 'change' }]
}));

const loadDeptTree = async () => {
  const res = await deptTreeSelect();
  deptOptions.value = res.data;
};

const getList = async () => {
  loading.value = true;
  try {
    const res = await listApplyPlan(queryParams.value);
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
  dialog.title = t('rpmApplyPlan.dialogTitle.add');
};

const handleUpdate = async (row?: ApplyPlanVO) => {
  reset();
  const id = row?.planId ?? ids.value[0];
  const res = await getApplyPlan(id);
  Object.assign(form.value, res.data);
  dialog.visible = true;
  dialog.title = t('rpmApplyPlan.dialogTitle.edit');
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (valid) {
      buttonLoading.value = true;
      try {
        if (form.value.planId) {
          await updateApplyPlan(form.value);
          proxy?.$modal.msgSuccess(t('rpmApplyPlan.msg.updateOk'));
        } else {
          await addApplyPlan(form.value);
          proxy?.$modal.msgSuccess(t('rpmApplyPlan.msg.addOk'));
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
  await proxy?.$modal.confirm(t('rpmApplyPlan.confirm.delete'));
  await delApplyPlan(_ids);
  proxy?.$modal.msgSuccess(t('rpmApplyPlan.msg.deleteOk'));
  await getList();
};

const handlePublish = async (row: ApplyPlanVO) => {
  await proxy?.$modal.confirm(t('rpmApplyPlan.confirm.publish'));
  await publishApplyPlan(row.planId!);
  proxy?.$modal.msgSuccess(t('rpmApplyPlan.msg.published'));
  await getList();
};

const handleClose = async (row: ApplyPlanVO) => {
  await proxy?.$modal.confirm(t('rpmApplyPlan.confirm.close'));
  await closeApplyPlan(row.planId!);
  proxy?.$modal.msgSuccess(t('rpmApplyPlan.msg.closed'));
  await getList();
};

const handleDisable = async (row: ApplyPlanVO) => {
  await proxy?.$modal.confirm(t('rpmApplyPlan.confirm.disable'));
  await disableApplyPlan(row.planId!);
  proxy?.$modal.msgSuccess(t('rpmApplyPlan.msg.disabled'));
  await getList();
};

const handleReopenDraft = async (row: ApplyPlanVO) => {
  await proxy?.$modal.confirm(t('rpmApplyPlan.confirm.reopenDraft'));
  await reopenDraftApplyPlan(row.planId!);
  proxy?.$modal.msgSuccess(t('rpmApplyPlan.msg.draftRestored'));
  await getList();
};

onMounted(() => {
  loadDeptTree();
  getList();
});
</script>
