<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmContract.title') }}</span>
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
        </div>
      </template>

      <feature-hint v-if="!isMobile" storage-key="rpm-contract" :title="t('rpmContract.alert')" />

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:contract:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
            t('workflowProcessDefinition.add')
          }}</el-button>
        </el-col>
        <el-col v-if="!isMobile" :span="1.5">
          <el-button v-hasPermi="['rpm:contract:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
            t('workflowProcessDefinition.edit')
          }}</el-button>
        </el-col>
        <el-col v-if="!isMobile" :span="1.5">
          <el-button v-hasPermi="['rpm:contract:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
            t('workflowProcessDefinition.delete')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:contract:export']" type="warning" plain icon="Download" @click="handleExport">{{
            t('rpmAchievement.exportCollection')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="110" show-overflow-tooltip />
        <el-table-column :label="t('rpmContract.contractNo')" prop="contractNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('rpmContract.contractName')" prop="contractName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmContract.contractType')" prop="contractType" width="110">
          <template #default="scope">
            <dict-tag :options="rpm_contract_type" :value="scope.row.contractType" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmContract.contractStatus')" prop="contractStatus" width="100">
          <template #default="scope">
            <dict-tag :options="rpm_contract_status" :value="scope.row.contractStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmContract.partyA')" prop="partyA" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('rpmContract.amountInclTax')" prop="amountInclTax" width="120" />
        <el-table-column :label="t('rpmContract.signDate')" prop="signDate" width="120" />
        <el-table-column :label="t('workflowTaskWait.actions')" width="140" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['rpm:contract:edit']" link type="primary" @click="handleUpdate(scope.row)">{{
              t('workflowProcessDefinition.edit')
            }}</el-button>
            <el-button v-hasPermi="['rpm:contract:remove']" link type="danger" @click="handleDelete(scope.row)">{{
              t('workflowProcessDefinition.delete')
            }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.contractId"
          :title="row.contractName"
          :subtitle="row.contractNo || row.projectNo"
          :fields="[
            { label: t('rpmContract.partyA'), value: row.partyA },
            { label: t('rpmContract.amountInclTax'), value: row.amountInclTax },
            { label: t('rpmContract.signDate'), value: row.signDate }
          ]"
        >
          <template #status>
            <dict-tag :options="rpm_contract_status" :value="row.contractStatus" />
          </template>
          <template #actions>
            <el-button v-hasPermi="['rpm:contract:edit']" link type="primary" size="small" @click="handleUpdate(row)">
              {{ t('workflowProcessDefinition.edit') }}
            </el-button>
            <el-button v-hasPermi="['rpm:contract:remove']" link type="danger" size="small" @click="handleDelete(row)">
              {{ t('workflowProcessDefinition.delete') }}
            </el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" :width="isMobile ? '92%' : '820px'" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" :label-width="isMobile ? 'auto' : '120px'" :label-position="isMobile ? 'top' : 'right'">
        <el-divider content-position="left">{{ t('rpmContract.sectionBasic') }}</el-divider>
        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select v-model="form.projectId" filterable clearable style="width: 100%" @change="onFormProjectChange">
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.applicantName')" prop="applicantName">
              <el-input v-model="form.applicantName" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.applyDate')" prop="applyDate">
              <el-date-picker v-model="form.applyDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.contractNo')" prop="contractNo">
              <el-input v-model="form.contractNo" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.applyDeptName')" prop="applyDeptName">
              <el-input v-model="form.applyDeptName" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.contractName')" prop="contractName">
              <el-input v-model="form.contractName" maxlength="200" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.legalEntity')" prop="legalEntity">
              <el-input v-model="form.legalEntity" maxlength="200" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">{{ t('rpmContract.sectionContract') }}</el-divider>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.partyA')" prop="partyA">
              <el-input v-model="form.partyA" maxlength="200" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.partyB')" prop="partyB">
              <el-input v-model="form.partyB" maxlength="200" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('rpmContract.amountExclTax')" prop="amountExclTax">
              <el-input-number v-model="form.amountExclTax" :min="0" :precision="2" style="width: 100%" @change="recalcAmount" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('rpmContract.taxRate')" prop="taxRate">
              <el-input-number v-model="form.taxRate" :min="0" :max="100" :precision="2" style="width: 100%" @change="recalcAmount" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('rpmContract.amountInclTax')" prop="amountInclTax">
              <el-input-number v-model="form.amountInclTax" :min="0" :precision="2" disabled style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('rpmContract.currency')" prop="currency">
              <el-select v-model="form.currency" style="width: 100%" @change="onCurrencyChange">
                <el-option label="CNY" value="CNY" />
                <el-option label="USD" value="USD" />
                <el-option label="EUR" value="EUR" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('rpmContract.exchangeRate')" prop="exchangeRate">
              <el-input-number
                v-model="form.exchangeRate"
                :min="0"
                :precision="6"
                :disabled="form.currency === 'CNY'"
                style="width: 100%"
                @change="recalcCny"
              />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('rpmContract.amountCny')" prop="amountCny">
              <el-input-number v-model="form.amountCny" :min="0" :precision="2" disabled style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <div class="text-xs text-[var(--el-text-color-secondary)] mb-3">{{ t('rpmContract.amountAutoHint') }}</div>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.contractType')" prop="contractType">
              <el-select v-model="form.contractType" style="width: 100%">
                <el-option v-for="d in rpm_contract_type" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.contractStatus')" prop="contractStatus">
              <el-select v-model="form.contractStatus" style="width: 100%">
                <el-option v-for="d in rpm_contract_status" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('rpmContract.startDate')" prop="startDate">
              <el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('rpmContract.endDate')" prop="endDate">
              <el-date-picker v-model="form.endDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="t('rpmContract.signDate')" prop="signDate">
              <el-date-picker v-model="form.signDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.copies')" prop="copies">
              <el-input-number v-model="form.copies" :min="1" :max="99" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="t('rpmContract.stampedUploaded')" prop="stampedUploaded">
              <el-radio-group v-model="form.stampedUploaded">
                <el-radio label="0">{{ t('rpmContract.stampedNo') }}</el-radio>
                <el-radio label="1">{{ t('rpmContract.stampedYes') }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item :label="t('rpmContract.mainClauses')" prop="mainClauses">
          <el-input
            v-model="form.mainClauses"
            type="textarea"
            :rows="3"
            maxlength="2000"
            show-word-limit
            :placeholder="t('rpmContract.mainClausesPh')"
          />
        </el-form-item>
        <el-collapse v-model="extraSections" class="mb-3">
          <el-collapse-item :title="t('rpmContract.sectionContacts')" name="contacts">
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item :label="t('rpmContract.partyAContact')" prop="partyAContact">
                  <el-input v-model="form.partyAContact" maxlength="64" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item :label="t('rpmContract.partyAPhone')" prop="partyAPhone">
                  <el-input v-model="form.partyAPhone" maxlength="64" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-collapse-item>
          <el-collapse-item :title="t('rpmContract.sectionRisk')" name="risk">
            <el-form-item :label="t('rpmContract.riskAssessment')" prop="riskAssessment">
              <el-input v-model="form.riskAssessment" type="textarea" :rows="2" maxlength="2000" show-word-limit />
            </el-form-item>
          </el-collapse-item>
          <el-collapse-item :title="t('rpmContract.sectionReview')" name="review">
            <el-form-item :label="t('rpmContract.reviewOpinionFollowup')" prop="reviewOpinionFollowup">
              <el-input v-model="form.reviewOpinionFollowup" type="textarea" :rows="2" maxlength="2000" show-word-limit />
            </el-form-item>
          </el-collapse-item>
        </el-collapse>
        <div class="text-xs text-[var(--el-text-color-secondary)] mb-3">{{ t('rpmContract.extraCollapsedHint') }}</div>
        <el-form-item :label="t('workflowProcessComponents.attachment')" prop="attachmentOssIds">
          <div v-if="!effectiveProjectId" class="mb-2 text-xs text-[var(--el-color-warning)]">
            {{ t('rpmContract.needProjectForUpload') }}
          </div>
          <FileUpload
            v-model="form.attachmentOssIds"
            :upload-url="rpmOssUploadUrl"
            :data="rpmOssData"
            :limit="10"
            :file-size="30"
            :file-type="['pdf', 'doc', 'docx']"
          />
          <div class="mt-2 flex flex-wrap items-center gap-2">
            <el-button
              v-hasPermi="['rpm:contract:add']"
              type="primary"
              plain
              :loading="parseLoading"
              :disabled="!form.attachmentOssIds || !effectiveProjectId"
              @click="handleParseFill"
            >
              {{ t('rpmContract.parseFill') }}
            </el-button>
            <span class="text-xs text-[var(--el-text-color-secondary)]">{{ t('rpmContract.parseHint') }}</span>
          </div>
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

<script setup name="RpmProjectContract" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  addContract,
  delContract,
  getContract,
  listContract,
  parseContractAttachment,
  ProjectContractForm,
  ProjectContractVO,
  updateContract
} from '@/api/rpm/project/contract';
import FileUpload from '@/components/FileUpload/index.vue';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_contract_type, rpm_contract_status } = toRefs<any>(proxy?.useDict('rpm_contract_type', 'rpm_contract_status'));
const route = useRoute();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<ProjectContractVO[]>([]);
const loading = ref(false);
const parseLoading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const extraSections = ref<string[]>([]);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const initForm: ProjectContractForm = {
  contractId: undefined,
  projectId: undefined,
  applicantName: undefined,
  applyDate: undefined,
  contractNo: undefined,
  applyDeptName: undefined,
  contractName: undefined,
  legalEntity: undefined,
  partyA: undefined,
  partyB: undefined,
  amountExclTax: undefined,
  taxRate: undefined,
  amountInclTax: undefined,
  currency: 'CNY',
  exchangeRate: 1,
  amountCny: undefined,
  contractType: 'RESEARCH_COOP',
  contractStatus: 'DRAFT',
  startDate: undefined,
  endDate: undefined,
  signDate: undefined,
  partyAContact: undefined,
  partyAPhone: undefined,
  copies: 2,
  mainClauses: undefined,
  riskAssessment: undefined,
  reviewOpinionFollowup: undefined,
  stampedUploaded: '0',
  attachmentOssIds: undefined,
  remark: undefined
};
const form = ref<ProjectContractForm>({ ...initForm });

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
  contractName: [{ required: true, message: t('rpmContract.validationName'), trigger: 'blur' }]
}));

const effectiveProjectId = computed(() => queryParams.projectId ?? form.value.projectId);
const rpmOssUploadUrl = computed(() => (effectiveProjectId.value ? import.meta.env.VITE_APP_BASE_API + '/rpm/oss/upload' : ''));
const rpmOssData = computed(() => (effectiveProjectId.value ? { projectId: effectiveProjectId.value, category: 'OTHER' } : {}));

const recalcAmount = () => {
  const excl = Number(form.value.amountExclTax);
  if (Number.isFinite(excl)) {
    const rate = Number(form.value.taxRate);
    const tax = Number.isFinite(rate) ? rate : 0;
    form.value.amountInclTax = Number((excl * (1 + tax / 100)).toFixed(2));
  }
  recalcCny();
};

const recalcCny = () => {
  const incl = Number(form.value.amountInclTax);
  const fx = Number(form.value.exchangeRate ?? 1);
  if (!Number.isFinite(incl)) return;
  form.value.amountCny = Number((incl * (Number.isFinite(fx) ? fx : 1)).toFixed(2));
};

const onCurrencyChange = (val: string | number | boolean) => {
  if (val === 'CNY') {
    form.value.exchangeRate = 1;
  }
  recalcCny();
};

const syncExtraSections = () => {
  const open: string[] = [];
  if (form.value.partyAContact || form.value.partyAPhone) {
    open.push('contacts');
  }
  if (form.value.riskAssessment) {
    open.push('risk');
  }
  if (form.value.reviewOpinionFollowup) {
    open.push('review');
  }
  extraSections.value = open;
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
  loading.value = true;
  try {
    const params: Record<string, unknown> = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      params.projectId = queryParams.projectId;
    }
    const res = await listContract(params);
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
  // upload url depends on project
};

const handleParseFill = async () => {
  const pid = effectiveProjectId.value;
  const firstOss = String(form.value.attachmentOssIds || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean)[0];
  if (!pid || !firstOss) {
    proxy?.$modal.msgWarning(t('rpmContract.parseNeedFile'));
    return;
  }
  parseLoading.value = true;
  try {
    const res = await parseContractAttachment({ projectId: pid, ossIds: [firstOss] });
    const row = res.data as ProjectContractVO | undefined;
    if (!row) {
      proxy?.$modal.msgWarning(t('rpmContract.parseEmpty'));
      return;
    }
    const keepAttach = form.value.attachmentOssIds;
    const keepId = form.value.contractId;
    const keepStatus = form.value.contractStatus;
    const keepType = form.value.contractType;
    Object.assign(form.value, {
      contractNo: row.contractNo ?? form.value.contractNo,
      contractName: row.contractName ?? form.value.contractName,
      legalEntity: row.legalEntity ?? form.value.legalEntity,
      partyA: row.partyA ?? form.value.partyA,
      partyB: row.partyB ?? form.value.partyB,
      amountExclTax: row.amountExclTax ?? form.value.amountExclTax,
      taxRate: row.taxRate ?? form.value.taxRate,
      amountInclTax: row.amountInclTax ?? form.value.amountInclTax,
      currency: row.currency ?? form.value.currency,
      startDate: row.startDate ?? form.value.startDate,
      endDate: row.endDate ?? form.value.endDate,
      signDate: row.signDate ?? form.value.signDate,
      partyAContact: row.partyAContact ?? form.value.partyAContact,
      partyAPhone: row.partyAPhone ?? form.value.partyAPhone,
      mainClauses: row.mainClauses ?? form.value.mainClauses,
      mainOssId: row.mainOssId ?? form.value.mainOssId
    });
    form.value.attachmentOssIds = keepAttach;
    form.value.contractId = keepId;
    form.value.contractStatus = keepStatus;
    form.value.contractType = keepType;
    if (form.value.amountExclTax != null) {
      recalcAmount();
    } else {
      recalcCny();
    }
    syncExtraSections();
    proxy?.$modal.msgSuccess(row.remark || t('rpmContract.parseDone'));
  } finally {
    parseLoading.value = false;
  }
};

const handleSelectionChange = (selection: ProjectContractVO[]) => {
  ids.value = selection.map((r) => r.contractId!);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { ...initForm, projectId: queryParams.projectId };
  formRef.value?.resetFields();
};

const handleAdd = () => {
  resetForm();
  extraSections.value = [];
  dialog.visible = true;
  dialog.title = t('rpmContract.dialogAdd');
};

const handleUpdate = async (row?: ProjectContractVO) => {
  resetForm();
  const id = row?.contractId ?? ids.value[0];
  const res = await getContract(id);
  Object.assign(form.value, res.data);
  if (form.value.currency === 'CNY' && form.value.exchangeRate == null) {
    form.value.exchangeRate = 1;
  }
  if (form.value.amountExclTax != null) {
    recalcAmount();
  } else {
    recalcCny();
  }
  syncExtraSections();
  dialog.visible = true;
  dialog.title = t('rpmContract.dialogEdit');
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const effectivePid = queryParams.projectId ?? form.value.projectId;
    if (effectivePid === undefined || effectivePid === null || effectivePid === '') return;
    buttonLoading.value = true;
    try {
      form.value.projectId = effectivePid;
      if (form.value.contractId) {
        await updateContract(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.updateSuccess'));
      } else {
        await addContract(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.addSuccess'));
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: ProjectContractVO) => {
  const _ids = row?.contractId ?? ids.value;
  await proxy?.$modal.confirm(t('rpmMilestone.deleteConfirm'));
  await delContract(_ids);
  proxy?.$modal.msgSuccess(t('rpmMilestone.deleteSuccess'));
  await getList();
};

const handleExport = () => {
  const params: Record<string, unknown> = {};
  if (queryParams.projectId != null && queryParams.projectId !== '') {
    params.projectId = queryParams.projectId;
  }
  proxy?.download('rpm/project/contract/export', params, `rpm_contract_${new Date().getTime()}.xlsx`);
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
