<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmInvoice.title') }}</span>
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
          <el-select
            v-model="queryParams.subjectCode"
            filterable
            clearable
            :placeholder="t('rpmInvoice.subjectFilter')"
            class="page-filter-select"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in subjectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <feature-hint v-if="!isMobile" storage-key="rpm-invoice" :title="t('rpmInvoice.usageHint')" />

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:invoice:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
            t('rpmInvoice.add')
          }}</el-button>
        </el-col>
        <el-col v-if="!isMobile" :span="1.5">
          <el-button v-hasPermi="['rpm:invoice:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
            t('rpmInvoice.edit')
          }}</el-button>
        </el-col>
        <el-col v-if="!isMobile" :span="1.5">
          <el-button v-hasPermi="['rpm:invoice:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
            t('rpmInvoice.remove')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:invoice:export']" type="warning" plain icon="Download" @click="handleExport">{{
            t('rpmInvoice.exportCollection')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button
            v-hasPermi="['rpm:invoice:toExecution']"
            type="primary"
            plain
            :disabled="!ids.length"
            :loading="execLoading"
            @click="handleToExecution"
          >
            {{ t('rpmInvoice.toExecution') }}
          </el-button>
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="110" show-overflow-tooltip />
        <el-table-column :label="t('rpmInvoice.subjectName')" prop="subjectName" min-width="150" show-overflow-tooltip />
        <el-table-column :label="t('rpmInvoice.summary')" prop="summary" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('rpmInvoice.invoiceNumber')" prop="invoiceNumber" min-width="110" show-overflow-tooltip />
        <el-table-column :label="t('rpmInvoice.invoiceDate')" prop="invoiceDate" width="120" />
        <el-table-column :label="t('rpmInvoice.amountWithTax')" prop="amountWithTax" width="110" />
        <el-table-column :label="t('rpmInvoice.currency')" prop="currency" width="70" />
        <el-table-column :label="t('rpmInvoice.paymentMethod')" prop="paymentMethod" width="120" show-overflow-tooltip>
          <template #default="scope">{{ formatPaymentMethod(scope.row.paymentMethod) }}</template>
        </el-table-column>
        <el-table-column :label="t('rpmInvoice.sellerName')" prop="sellerName" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('rpmInvoice.parseStatus')" prop="parseStatus" width="90" />
        <el-table-column :label="t('rpmInvoice.executionLinked')" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.budgetExecutionId" type="success" size="small">{{ t('rpmInvoice.linked') }}</el-tag>
            <el-tag v-else type="info" size="small">{{ t('rpmInvoice.unlinked') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowTaskWait.actions')" width="160" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['rpm:invoice:edit']" link type="primary" @click="handleUpdate(scope.row)">{{
              t('rpmInvoice.edit')
            }}</el-button>
            <el-button v-hasPermi="['rpm:invoice:remove']" link type="danger" @click="handleDelete(scope.row)">{{
              t('rpmInvoice.remove')
            }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.invoiceId"
          :title="row.subjectName || row.invoiceNumber || '—'"
          :subtitle="row.projectNo"
          :fields="[
            { label: t('rpmInvoice.invoiceNumber'), value: row.invoiceNumber },
            { label: t('rpmInvoice.invoiceDate'), value: row.invoiceDate },
            { label: t('rpmInvoice.amountWithTax'), value: row.amountWithTax },
            { label: t('rpmInvoice.sellerName'), value: row.sellerName }
          ]"
        >
          <template #status>
            <el-tag v-if="row.budgetExecutionId" type="success" size="small">{{ t('rpmInvoice.linked') }}</el-tag>
            <el-tag v-else type="info" size="small">{{ t('rpmInvoice.unlinked') }}</el-tag>
          </template>
          <template #actions>
            <el-button v-hasPermi="['rpm:invoice:edit']" link type="primary" size="small" @click="handleUpdate(row)">
              {{ t('rpmInvoice.edit') }}
            </el-button>
            <el-button v-hasPermi="['rpm:invoice:remove']" link type="danger" size="small" @click="handleDelete(row)">
              {{ t('rpmInvoice.remove') }}
            </el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" :width="isMobile ? '92%' : '780px'" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :label-width="isMobile ? 'auto' : '120px'" :label-position="isMobile ? 'top' : 'right'">
        <feature-hint storage-key="rpm-invoice-form" :title="t('rpmInvoice.formHint')" />

        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select v-model="form.projectId" filterable clearable style="width: 100%" @change="onFormProjectChange">
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>

        <el-form-item :label="t('rpmInvoice.attachment')" prop="ossId">
          <div v-if="!effectiveProjectId" class="mb-2 text-xs text-[var(--el-color-warning)]">
            {{ t('rpmInvoice.needProjectForUpload') }}
          </div>
          <!-- 勿对 FileUpload 传 disabled：组件在 disabled 时会整块隐藏「选取文件」按钮 -->
          <FileUpload
            v-model="formOssIds"
            :upload-url="rpmOssUploadUrl"
            :data="rpmOssData"
            :limit="3"
            :file-size="20"
            :file-type="['pdf', 'xml', 'ofd', 'png', 'jpg', 'jpeg', 'webp']"
          />
          <div class="mt-2 flex flex-wrap items-center gap-2">
            <el-button
              v-hasPermi="['rpm:invoice:add']"
              type="primary"
              plain
              :loading="parseLoading"
              :disabled="!formOssIds || !effectiveProjectId"
              @click="handleParseFill"
            >
              {{ t('rpmInvoice.parseFill') }}
            </el-button>
            <span class="text-xs text-[var(--el-text-color-secondary)]">{{ t('rpmInvoice.attachmentHint') }}</span>
          </div>
        </el-form-item>

        <el-divider content-position="left">{{ t('rpmInvoice.sectionBasic') }}</el-divider>
        <el-form-item :label="t('rpmInvoice.subjectName')" prop="subjectCode">
          <el-select v-model="form.subjectCode" filterable clearable style="width: 100%" @change="onSubjectChange">
            <el-option v-for="opt in subjectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <div class="mt-1 text-xs text-[var(--el-text-color-secondary)]">{{ t('rpmInvoice.subjectHint') }}</div>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item :label="t('rpmInvoice.amountYuan')" prop="amountWithTax">
              <el-input-number v-model="form.amountWithTax" :min="0" :precision="2" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmInvoice.invoiceDate')" prop="invoiceDate">
              <el-date-picker v-model="form.invoiceDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmInvoice.summary')" prop="summary">
              <el-input v-model="form.summary" maxlength="500" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmInvoice.sellerName')" prop="sellerName">
              <el-input v-model="form.sellerName" maxlength="200" :placeholder="t('rpmInvoice.sellerNamePh')" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmInvoice.deptName')" prop="deptName">
              <el-tree-select
                v-model="selectedDeptId"
                :data="deptOptions"
                :props="{ value: 'id', label: 'label', children: 'children' } as any"
                value-key="id"
                filterable
                check-strictly
                clearable
                :placeholder="t('rpmInvoice.deptNamePh')"
                style="width: 100%"
                @change="onDeptSelect"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="mb-2">
          <el-button link type="primary" @click="extraExpanded = !extraExpanded">
            {{ extraExpanded ? t('rpmInvoice.vatExpanded') : t('rpmInvoice.vatCollapsed') }}
          </el-button>
        </div>
        <template v-if="extraExpanded">
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item :label="t('rpmInvoice.currency')" prop="currency">
                <el-select v-model="form.currency" clearable style="width: 100%">
                  <el-option label="CNY" value="CNY" />
                  <el-option label="USD" value="USD" />
                  <el-option label="EUR" value="EUR" />
                  <el-option label="HKD" value="HKD" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('rpmInvoice.paymentMethod')" prop="paymentMethod">
                <el-select v-model="form.paymentMethod" filterable clearable :placeholder="t('rpmInvoice.paymentMethodPh')" style="width: 100%">
                  <el-option v-for="opt in paymentMethodOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
                </el-select>
              </el-form-item>
              <el-form-item v-if="isPaymentOther" :label="t('rpmInvoice.paymentOtherDetail')" prop="paymentMethodOther" :rules="paymentOtherRules">
                <el-input
                  v-model="paymentMethodOther"
                  maxlength="50"
                  show-word-limit
                  clearable
                  :placeholder="t('rpmInvoice.paymentOtherDetailPh')"
                />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('rpmInvoice.invoiceNumber')" prop="invoiceNumber">
                <el-input v-model="form.invoiceNumber" maxlength="64" :placeholder="t('rpmInvoice.invoiceNumberPh')" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-divider content-position="left">{{ t('rpmInvoice.sectionVat') }}</el-divider>
          <el-row :gutter="12">
            <el-col :span="12">
              <el-form-item :label="t('rpmInvoice.invoiceType')" prop="invoiceType">
                <el-input v-model="form.invoiceType" maxlength="64" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('rpmInvoice.invoiceCode')" prop="invoiceCode">
                <el-input v-model="form.invoiceCode" maxlength="32" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('rpmInvoice.checkCode')" prop="checkCode">
                <el-input v-model="form.checkCode" maxlength="64" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item :label="t('rpmInvoice.taxAmount')" prop="taxAmount">
                <el-input-number v-model="form.taxAmount" :min="0" :precision="2" style="width: 100%" />
              </el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item :label="t('rpmInvoice.buyerName')" prop="buyerName">
                <el-input v-model="form.buyerName" maxlength="200" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <el-form-item :label="t('workflowSpel.remark')" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item v-if="form.invoiceId" :label="t('rpmCommon.changeReason')" prop="changeReason">
          <el-input v-model="form.changeReason" maxlength="200" show-word-limit :placeholder="t('rpmCommon.changeReasonPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="dialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="postDialog.visible" :title="t('rpmInvoice.toExecution')" width="520px" append-to-body destroy-on-close>
      <el-alert type="warning" :closable="false" show-icon class="mb-3" :title="t('rpmInvoice.toExecutionOverBudgetHint')" />
      <el-form label-width="120px">
        <el-form-item :label="t('rpmInvoice.selectBudgetItemForPost')">
          <el-select
            v-model="postBudgetId"
            filterable
            clearable
            :placeholder="t('rpmBudgetExecution.linkedBudgetPlaceholder')"
            class="w-full mb-2"
            @change="onPostBudgetChange"
          >
            <el-option v-for="b in postBudgetOptions" :key="b.budgetId" :label="postBudgetLabel(b)" :value="b.budgetId!" />
          </el-select>
          <el-select
            v-model="postBudgetItemId"
            filterable
            clearable
            :placeholder="t('rpmBudgetExecution.budgetItemPlaceholder')"
            class="w-full"
            :disabled="!postBudgetId"
          >
            <el-option v-for="it in postBudgetItemOptions" :key="it.itemId" :label="postItemLabel(it)" :value="it.itemId!" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="execLoading" type="primary" @click="confirmToExecution">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="postDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmBillUpload" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  APPLY_BUDGET_MAJOR_BLOCKS,
  DEFAULT_APPLY_BUDGET_TEMPLATE,
  isExecutableBudgetItemSubjectCode
} from '@/api/rpm/project/applyBudget/types';
import { listProjectBudget, ProjectBudgetVO } from '@/api/rpm/project/budget';
import { listProjectBudgetItem, ProjectBudgetItemVO } from '@/api/rpm/project/budgetItem';
import {
  addInvoice,
  delInvoice,
  getInvoice,
  InvoiceRecordForm,
  InvoiceRecordVO,
  invoiceToExecution,
  listInvoice,
  parseInvoice,
  updateInvoice
} from '@/api/rpm/project/invoice';
import { deptTreeSelect } from '@/api/system/user';
import { DeptTreeVO } from '@/api/system/dept/types';
import FileUpload from '@/components/FileUpload/index.vue';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

/** 账单分类：仅申报经费预算表十个支出大类（不含专项拨款 I 行） */
const BILL_MAJOR_CODES = APPLY_BUDGET_MAJOR_BLOCKS.filter((b) => !b.incomeBlock).map((b) => b.parentCode);

const subjectOptions = computed(() =>
  BILL_MAJOR_CODES.map((code) => {
    const line = DEFAULT_APPLY_BUDGET_TEMPLATE.find((x) => x.subjectCode === code);
    const name = String(line?.subjectName || code).replace(/^[　\s]+/, '');
    return { value: code, label: name };
  })
);

const projectRows = ref<ProjectVO[]>([]);
const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const deptOptions = ref<DeptTreeVO[]>([]);
const selectedDeptId = ref<string | number | undefined>();
const dataList = ref<InvoiceRecordVO[]>([]);
const loading = ref(false);
const parseLoading = ref(false);
const execLoading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const formOssIds = ref('');
const extraExpanded = ref(false);

const shouldExpandExtra = (row: InvoiceRecordForm) =>
  !!(
    row.invoiceCode ||
    row.checkCode ||
    row.taxAmount ||
    row.invoiceType ||
    row.buyerName ||
    row.invoiceNumber ||
    row.paymentMethod ||
    (row.currency && row.currency !== 'CNY')
  );

const postDialog = reactive({ visible: false });
const postBudgetItemId = ref<string | number | undefined>(undefined);
const postBudgetOptions = ref<ProjectBudgetVO[]>([]);
const postBudgetId = ref<string | number | undefined>(undefined);
const postBudgetItemOptions = ref<ProjectBudgetItemVO[]>([]);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined,
  subjectCode: undefined as string | undefined
});

const initForm: InvoiceRecordForm = {
  invoiceId: undefined,
  projectId: undefined,
  ossId: undefined,
  invoiceType: undefined,
  invoiceCode: undefined,
  invoiceNumber: undefined,
  invoiceDate: undefined,
  checkCode: undefined,
  taxAmount: undefined,
  amountWithTax: undefined,
  buyerName: undefined,
  sellerName: undefined,
  subjectCode: undefined,
  subjectName: undefined,
  summary: undefined,
  currency: 'CNY',
  paymentMethod: undefined,
  deptName: undefined,
  collectMethod: 'UPLOAD',
  parseStatus: 'SUCCESS',
  remark: undefined,
  changeReason: undefined
};
const form = ref<InvoiceRecordForm>({ ...initForm });

const PAYMENT_OTHER_PREFIX = '其他:';
const PAYMENT_OTHER_VALUE = '其他';

/** 「其他」支付方式的自定义内容（提交时拼接为「其他:自定义」存入 payment_method） */
const paymentMethodOther = ref('');

const paymentMethodOptions = computed(() => {
  const base = [
    { value: '对公转账', label: t('rpmInvoice.paymentCorporate') },
    { value: '微信', label: t('rpmInvoice.paymentWechat') },
    { value: '支付宝', label: t('rpmInvoice.paymentAlipay') },
    { value: '银行/网银转账', label: t('rpmInvoice.paymentBank') },
    { value: PAYMENT_OTHER_VALUE, label: t('rpmInvoice.paymentOther') }
  ];
  const cur = form.value.paymentMethod;
  // 拼装值（其他:xxx）回显为「其他」选项，自定义部分进补充输入框
  const normalized = cur && cur.startsWith(PAYMENT_OTHER_PREFIX) ? PAYMENT_OTHER_VALUE : cur;
  if (normalized && !base.some((o) => o.value === normalized)) {
    return [...base, { value: normalized, label: normalized }];
  }
  return base;
});

const isPaymentOther = computed(() => {
  const cur = form.value.paymentMethod;
  return cur === PAYMENT_OTHER_VALUE || (!!cur && cur.startsWith(PAYMENT_OTHER_PREFIX));
});

/** 表格展示：「其他:现金」→「其他（现金）」 */
const formatPaymentMethod = (value?: string) => {
  if (!value) return '-';
  if (value.startsWith(PAYMENT_OTHER_PREFIX)) {
    const extra = value.slice(PAYMENT_OTHER_PREFIX.length);
    return `${t('rpmInvoice.paymentOther')}（${extra}）`;
  }
  return value;
};

const paymentOtherRules = [
  {
    required: true,
    message: t('rpmInvoice.paymentOtherDetailRequired'),
    trigger: 'blur'
  }
];

watch(
  () => form.value.paymentMethod,
  (val, old) => {
    if (val !== PAYMENT_OTHER_VALUE && !(val && val.startsWith(PAYMENT_OTHER_PREFIX))) {
      paymentMethodOther.value = '';
    } else if (val === PAYMENT_OTHER_VALUE && old && old.startsWith(PAYMENT_OTHER_PREFIX)) {
      // 从拼装值切回「其他」时保留已填内容
      paymentMethodOther.value = old.slice(PAYMENT_OTHER_PREFIX.length);
    }
  }
);

const effectiveProjectId = computed(() => queryParams.projectId ?? form.value.projectId);
const rpmOssUploadUrl = computed(() =>
  effectiveProjectId.value ? import.meta.env.VITE_APP_BASE_API + '/rpm/oss/upload' : ''
);
const rpmOssData = computed(() =>
  effectiveProjectId.value ? { projectId: effectiveProjectId.value, category: 'OTHER' } : {}
);

watch(formOssIds, (val) => {
  const first = String(val || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)[0];
  form.value.ossId = first || undefined;
});

const findDeptLabelById = (nodes: DeptTreeVO[], id: string | number | undefined): string | undefined => {
  if (id == null || id === '') return undefined;
  for (const n of nodes) {
    if (String(n.id) === String(id)) return n.label;
    if (n.children?.length) {
      const hit = findDeptLabelById(n.children as DeptTreeVO[], id);
      if (hit) return hit;
    }
  }
  return undefined;
};

const findDeptIdByLabel = (nodes: DeptTreeVO[], label: string | undefined): string | number | undefined => {
  if (!label) return undefined;
  for (const n of nodes) {
    if (n.label === label) return n.id;
    if (n.children?.length) {
      const hit = findDeptIdByLabel(n.children as DeptTreeVO[], label);
      if (hit != null) return hit;
    }
  }
  return undefined;
};

const onDeptSelect = (id: string | number | undefined) => {
  selectedDeptId.value = id;
  form.value.deptName = id != null && id !== '' ? findDeptLabelById(deptOptions.value, id) : undefined;
};

/** 按项目承担部门带入部门（可再改） */
const applyDeptFromProject = (projectId: string | number | undefined, force = false) => {
  if (projectId == null || projectId === '') return;
  if (!force && form.value.deptName) return;
  const p = projectRows.value.find((row) => String(row.projectId) === String(projectId));
  if (!p) return;
  if (p.undertakingDeptId != null && p.undertakingDeptId !== '') {
    selectedDeptId.value = p.undertakingDeptId;
    form.value.deptName = p.undertakingDeptName || findDeptLabelById(deptOptions.value, p.undertakingDeptId);
    return;
  }
  if (p.undertakingDeptName) {
    form.value.deptName = p.undertakingDeptName;
    selectedDeptId.value = findDeptIdByLabel(deptOptions.value, p.undertakingDeptName);
  }
};

const syncDeptSelectFromName = () => {
  selectedDeptId.value = findDeptIdByLabel(deptOptions.value, form.value.deptName);
};

const loadDeptTree = async () => {
  const res = await deptTreeSelect();
  deptOptions.value = res.data || [];
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 300,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_IN_RESEARCH_MODULES
  } as ProjectQuery);
  projectRows.value = res.rows || [];
  projectOptions.value = projectRows.value.map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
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
    if (queryParams.subjectCode) {
      params.subjectCode = queryParams.subjectCode;
    }
    const res = await listInvoice(params);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  getList();
};

const onFormProjectChange = () => {
  formOssIds.value = '';
  form.value.ossId = undefined;
  applyDeptFromProject(form.value.projectId, true);
};

const onSubjectChange = (code: string) => {
  const tpl = DEFAULT_APPLY_BUDGET_TEMPLATE.find((x) => x.subjectCode === code);
  if (tpl) {
    form.value.subjectName = String(tpl.subjectName || '').replace(/^[　\s]+/, '');
    return;
  }
  const hit = subjectOptions.value.find((o) => o.value === code);
  form.value.subjectName = hit?.label?.replace(/^[A-Z0-9_]+\s+/, '') || hit?.label;
};

const handleSelectionChange = (selection: InvoiceRecordVO[]) => {
  ids.value = selection.map((r) => r.invoiceId!);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { ...initForm, projectId: queryParams.projectId };
  formOssIds.value = '';
  selectedDeptId.value = undefined;
  paymentMethodOther.value = '';
  extraExpanded.value = false;
  formRef.value?.resetFields();
};

const handleAdd = () => {
  resetForm();
  applyDeptFromProject(effectiveProjectId.value, true);
  dialog.visible = true;
  dialog.title = t('rpmInvoice.dialogAdd');
};

const handleUpdate = async (row?: InvoiceRecordVO) => {
  resetForm();
  const id = row?.invoiceId ?? ids.value[0];
  const res = await getInvoice(id);
  Object.assign(form.value, res.data);
  // 「其他:自定义」拼装值回显：下拉归位「其他」，自定义部分进补充框
  const pm = form.value.paymentMethod;
  if (pm && pm.startsWith(PAYMENT_OTHER_PREFIX)) {
    paymentMethodOther.value = pm.slice(PAYMENT_OTHER_PREFIX.length);
    form.value.paymentMethod = PAYMENT_OTHER_VALUE;
  }
  formOssIds.value = form.value.ossId != null ? String(form.value.ossId) : '';
  syncDeptSelectFromName();
  if (!form.value.deptName) {
    applyDeptFromProject(form.value.projectId, true);
  }
  extraExpanded.value = shouldExpandExtra(form.value);
  dialog.visible = true;
  dialog.title = t('rpmInvoice.dialogEdit');
};

const handleParseFill = async () => {
  const pid = effectiveProjectId.value;
  const ossId = form.value.ossId;
  if (!pid || !ossId) {
    proxy?.$modal.msgWarning(t('rpmInvoice.uploadFirst'));
    return;
  }
  parseLoading.value = true;
  try {
    const res = await parseInvoice({ projectId: pid, ossIds: [ossId] });
    const row = ((res.data as InvoiceRecordVO[]) || [])[0];
    if (!row) {
      proxy?.$modal.msgWarning(t('rpmInvoice.parseEmpty'));
      return;
    }
    form.value.invoiceType = row.invoiceType ?? form.value.invoiceType;
    form.value.invoiceCode = row.invoiceCode ?? form.value.invoiceCode;
    form.value.invoiceNumber = row.invoiceNumber ?? form.value.invoiceNumber;
    form.value.invoiceDate = row.invoiceDate ?? form.value.invoiceDate;
    form.value.checkCode = row.checkCode ?? form.value.checkCode;
    form.value.taxAmount = row.taxAmount ?? form.value.taxAmount;
    form.value.amountWithTax = row.amountWithTax ?? form.value.amountWithTax;
    form.value.buyerName = row.buyerName ?? form.value.buyerName;
    form.value.sellerName = row.sellerName ?? form.value.sellerName;
    form.value.collectMethod = row.collectMethod ?? form.value.collectMethod;
    form.value.parseStatus = row.parseStatus ?? form.value.parseStatus;
    form.value.parseMessage = row.parseMessage;
    form.value.rawText = row.rawText;
    extraExpanded.value = shouldExpandExtra(form.value);
    proxy?.$modal.msgSuccess(t('rpmInvoice.parseDone'));
  } finally {
    parseLoading.value = false;
  }
};

const submitForm = async () => {
  const effectivePid = queryParams.projectId ?? form.value.projectId;
  if (effectivePid === undefined || effectivePid === null || effectivePid === '') {
    proxy?.$modal.msgWarning(t('rpmCommon.validationProjectRequired'));
    return;
  }
  if (form.value.subjectCode) {
    onSubjectChange(form.value.subjectCode);
  }
  buttonLoading.value = true;
  try {
    form.value.projectId = effectivePid;
    if (!form.value.currency) {
      form.value.currency = 'CNY';
    }
    form.value.ossId = formOssIds.value
      ? String(formOssIds.value)
          .split(',')
          .map((s) => s.trim())
          .filter(Boolean)[0]
      : undefined;
    // 「其他」支付方式附带自定义内容：拼接为「其他:自定义」存储
    if (form.value.paymentMethod === PAYMENT_OTHER_VALUE) {
      const extra = paymentMethodOther.value.trim();
      form.value.paymentMethod = extra ? `${PAYMENT_OTHER_PREFIX}${extra}` : PAYMENT_OTHER_VALUE;
    }
    if (form.value.invoiceId) {
      await updateInvoice(form.value);
      proxy?.$modal.msgSuccess(t('rpmMilestone.updateSuccess'));
    } else {
      await addInvoice(form.value);
      proxy?.$modal.msgSuccess(t('rpmMilestone.addSuccess'));
    }
    dialog.visible = false;
    await getList();
  } finally {
    buttonLoading.value = false;
  }
};

const handleDelete = async (row?: InvoiceRecordVO) => {
  const _ids = row?.invoiceId ?? ids.value;
  await proxy?.$modal.confirm(t('rpmMilestone.deleteConfirm'));
  await delInvoice(_ids);
  proxy?.$modal.msgSuccess(t('rpmMilestone.deleteSuccess'));
  await getList();
};

const postBudgetLabel = (b: ProjectBudgetVO) =>
  `V${b.versionNo ?? '-'} ${b.budgetName || ''}`.trim() + (b.totalAmount != null ? ` (${b.totalAmount} ${t('rpmBudgetItem.yuan')})` : '');

const postItemLabel = (it: ProjectBudgetItemVO) => {
  const name = it.subjectName || it.subjectCode || t('rpmBudgetExecution.detailFallback');
  return `${name}${it.amount != null ? ` · ${it.amount} ${t('rpmBudgetItem.yuan')}` : ''}`;
};

const onPostBudgetChange = async (budgetId: string | number | undefined | null) => {
  postBudgetItemId.value = undefined;
  postBudgetItemOptions.value = [];
  if (budgetId === undefined || budgetId === null || budgetId === '') {
    postBudgetId.value = undefined;
    return;
  }
  postBudgetId.value = budgetId;
  const res = await listProjectBudgetItem({ budgetId, pageNum: 1, pageSize: 500 });
  postBudgetItemOptions.value = (res.rows || []).filter((it) => isExecutableBudgetItemSubjectCode(it.subjectCode));
};

const handleToExecution = async () => {
  if (!ids.value.length) return;
  const selected = dataList.value.filter((r) => ids.value.some((id) => String(id) === String(r.invoiceId)));
  const missingAmount = selected.some((r) => r.amountWithTax == null || Number(r.amountWithTax) <= 0);
  if (missingAmount) {
    proxy?.$modal.msgWarning(t('rpmInvoice.amountRequiredForPost'));
    return;
  }
  postBudgetItemId.value = undefined;
  postBudgetId.value = undefined;
  postBudgetItemOptions.value = [];
  postBudgetOptions.value = [];
  const pid = queryParams.projectId ?? selected[0]?.projectId;
  if (pid != null && pid !== '') {
    const res = await listProjectBudget({ projectId: pid, pageNum: 1, pageSize: 100 });
    postBudgetOptions.value = res.rows || [];
    const locked = postBudgetOptions.value.find((b) => String(b.budgetStatus) === '2');
    const pick = locked || postBudgetOptions.value[0];
    if (pick?.budgetId != null) {
      await onPostBudgetChange(pick.budgetId);
      const codes = [...new Set(selected.map((r) => r.subjectCode).filter((c): c is string => !!c))];
      if (codes.length === 1) {
        const major = codes[0];
        const matches = postBudgetItemOptions.value.filter(
          (it) => it.subjectCode === major || String(it.subjectCode || '').startsWith(major)
        );
        if (matches.length === 1) {
          postBudgetItemId.value = matches[0].itemId;
        }
      }
    }
  }
  postDialog.visible = true;
};

const confirmToExecution = async () => {
  await proxy?.$modal.confirm(t('rpmInvoice.toExecutionConfirm'));
  execLoading.value = true;
  try {
    const res = await invoiceToExecution({
      invoiceIds: ids.value,
      executionType: 'DAILY',
      budgetItemId: postBudgetItemId.value
    });
    proxy?.$modal.msgSuccess(t('rpmInvoice.toExecutionDone', { n: res.data ?? 0 }));
    postDialog.visible = false;
    await getList();
  } finally {
    execLoading.value = false;
  }
};

const handleExport = () => {
  const params: Record<string, unknown> = {};
  if (queryParams.projectId != null && queryParams.projectId !== '') {
    params.projectId = queryParams.projectId;
  }
  if (queryParams.subjectCode) {
    params.subjectCode = queryParams.subjectCode;
  }
  proxy?.download('rpm/project/invoice/export', params, `rpm_bill_${new Date().getTime()}.xlsx`);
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
  await Promise.all([loadProjectOptions(), loadDeptTree()]);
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
