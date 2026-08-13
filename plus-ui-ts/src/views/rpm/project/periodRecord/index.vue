<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmPeriodRecord.title') }}</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.filterProjectOptional')"
            style="width: 380px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <feature-hint v-if="!queryParams.projectId" storage-key="rpm-periodRecord-portfolio" :title="t('rpmPeriodRecord.portfolioOverviewHint')" />
      <feature-hint storage-key="rpm-periodRecord" :title="t('rpmPeriodRecord.alert')" />

      <div v-if="!queryParams.projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:milestone:list']" type="primary" plain @click="goMilestone">{{ t('rpmPeriodRecord.goMilestone') }}</el-button>
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{
          t('rpmPeriodRecord.goProjectManage')
        }}</el-button>
      </div>

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:periodRecord:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
            t('rpmPeriodRecord.addRecord')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:periodRecord:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
            t('workflowProcessDefinition.edit')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:periodRecord:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
            t('workflowProcessDefinition.delete')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button
            v-hasPermi="['rpm:periodRecord:add']"
            type="warning"
            plain
            icon="Document"
            :disabled="!queryParams.projectId"
            @click="openGenerateStage"
            >{{ t('rpmPeriodRecord.generateStage') }}</el-button
          >
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmPeriodRecord.type')" prop="recordMode" width="100">
          <template #default="scope">
            <dict-tag :options="rpm_period_record_mode" :value="scope.row.recordMode" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmPeriodRecord.bizYearMonth')" prop="bizYearMonth" width="110" />
        <el-table-column :label="t('rpmPeriodRecord.phaseName')" prop="phaseName" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('rpmPeriodRecord.reportDate')" prop="reportDate" width="120" />
        <el-table-column :label="t('rpmPeriodRecord.progressSummary')" prop="progressSummary" min-width="200" show-overflow-tooltip />
        <el-table-column :label="t('rpmPeriodRecord.createTime')" prop="createTime" width="165" />
        <el-table-column :label="t('workflowTaskWait.actions')" width="140" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['rpm:periodRecord:edit']" link type="primary" @click="handleUpdate(scope.row)">{{
              t('workflowProcessDefinition.edit')
            }}</el-button>
            <el-button v-hasPermi="['rpm:periodRecord:remove']" link type="danger" @click="handleDelete(scope.row)">{{
              t('workflowProcessDefinition.delete')
            }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.recordId"
          :title="row.projectName"
          :subtitle="row.projectNo"
          :fields="[
            { label: t('rpmPeriodRecord.bizYearMonth'), value: row.bizYearMonth },
            { label: t('rpmPeriodRecord.phaseName'), value: row.phaseName },
            { label: t('rpmPeriodRecord.reportDate'), value: row.reportDate },
            { label: t('rpmPeriodRecord.progressSummary'), value: row.progressSummary }
          ]"
        >
          <template #status>
            <dict-tag :options="rpm_period_record_mode" :value="row.recordMode" />
          </template>
          <template #actions>
            <el-button v-hasPermi="['rpm:periodRecord:edit']" link type="primary" size="small" @click="handleUpdate(row)">
              {{ t('workflowProcessDefinition.edit') }}
            </el-button>
            <el-button v-hasPermi="['rpm:periodRecord:remove']" link type="danger" size="small" @click="handleDelete(row)">
              {{ t('workflowProcessDefinition.delete') }}
            </el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="860px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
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
        <el-form-item :label="t('rpmPeriodRecord.recordMode')" prop="recordMode">
          <el-select v-model="form.recordMode" :placeholder="t('workflowProcessComponents.selectPh')" style="width: 100%" @change="onModeChange">
            <el-option v-for="d in rpm_period_record_mode" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.recordMode === 'MONTHLY'" :label="t('rpmPeriodRecord.bizYearMonth')" prop="bizYearMonth">
          <el-date-picker
            v-model="form.bizYearMonth"
            type="month"
            value-format="YYYY-MM"
            :placeholder="t('rpmPeriodRecord.bizYearMonthPlaceholder')"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item v-if="form.recordMode === 'PHASE'" :label="t('rpmPeriodRecord.phaseName')" prop="phaseName">
          <div class="w-full">
            <el-input v-model="form.phaseName" maxlength="200" show-word-limit :placeholder="t('rpmPeriodRecord.phaseNamePlaceholder')" />
            <el-button class="mt-1" link type="primary" @click="fillPhaseFromMilestone">{{
              t('rpmPeriodRecord.fillPhaseFromMilestone')
            }}</el-button>
          </div>
        </el-form-item>
        <el-form-item :label="t('rpmPeriodRecord.reportDate')" prop="reportDate">
          <el-date-picker
            v-model="form.reportDate"
            type="date"
            value-format="YYYY-MM-DD"
            :placeholder="t('rpmPeriodRecord.optional')"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('rpmPeriodRecord.progressAndIssues')" prop="progressSummary">
          <div class="w-full">
            <el-input
              v-model="form.progressSummary"
              type="textarea"
              :rows="4"
              maxlength="4000"
              show-word-limit
              :placeholder="t('rpmPeriodRecord.progressPlaceholder')"
            />
            <el-button class="mt-1" link type="primary" @click="goAchievementRegister">{{
              t('rpmPeriodRecord.goAchievementRegister')
            }}</el-button>
          </div>
        </el-form-item>
        <el-form-item :label="t('rpmPeriodRecord.detailTabPersonnel')">
          <div class="w-full">
            <el-button type="primary" plain icon="Plus" class="mb-2" @click="addPersonnelLine">{{ t('rpmPeriodRecord.addPersonnelLine') }}</el-button>
            <el-table :data="personnelLines" border size="small">
              <el-table-column :label="t('rpmPeriodRecord.personName')" min-width="100">
                <template #default="scope">
                  <el-input v-model="scope.row.personName" maxlength="64" />
                </template>
              </el-table-column>
              <el-table-column :label="t('rpmPeriodRecord.roleTitle')" min-width="100">
                <template #default="scope">
                  <el-input v-model="scope.row.roleTitle" maxlength="64" />
                </template>
              </el-table-column>
              <el-table-column :label="t('rpmPeriodRecord.workHours')" width="110">
                <template #default="scope">
                  <el-input-number v-model="scope.row.workHours" :min="0.01" :precision="2" :controls="false" class="w-full" />
                </template>
              </el-table-column>
              <el-table-column :label="t('rpmPeriodRecord.workContent')" min-width="140">
                <template #default="scope">
                  <el-input v-model="scope.row.workContent" maxlength="500" />
                </template>
              </el-table-column>
              <el-table-column :label="t('rpmPeriodRecord.lineActions')" width="70" align="center">
                <template #default="scope">
                  <el-button link type="danger" @click="removePersonnelLine(scope.$index)">{{ t('workflowProcessDefinition.delete') }}</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-form-item>
        <el-form-item :label="t('rpmPeriodRecord.detailTabEquipment')">
          <div class="w-full">
            <el-button type="primary" plain icon="Plus" class="mb-2" @click="addEquipmentLine">{{ t('rpmPeriodRecord.addEquipmentLine') }}</el-button>
            <el-table :data="equipmentLines" border size="small">
              <el-table-column :label="t('rpmPeriodRecord.equipmentName')" min-width="120">
                <template #default="scope">
                  <el-input v-model="scope.row.equipmentName" maxlength="128" />
                </template>
              </el-table-column>
              <el-table-column :label="t('rpmPeriodRecord.usageHours')" width="110">
                <template #default="scope">
                  <el-input-number v-model="scope.row.usageHours" :min="0" :precision="2" :controls="false" class="w-full" />
                </template>
              </el-table-column>
              <el-table-column :label="t('rpmPeriodRecord.usageDesc')" min-width="160">
                <template #default="scope">
                  <el-input v-model="scope.row.usageDesc" maxlength="500" />
                </template>
              </el-table-column>
              <el-table-column :label="t('rpmPeriodRecord.lineActions')" width="70" align="center">
                <template #default="scope">
                  <el-button link type="danger" @click="removeEquipmentLine(scope.$index)">{{ t('workflowProcessDefinition.delete') }}</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-form-item>
        <el-form-item v-if="!hasPersonnelDetail" :label="t('rpmPeriodRecord.personnelNote')" prop="personnelNote">
          <el-input v-model="form.personnelNote" type="textarea" :rows="2" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item v-if="!hasEquipmentDetail" :label="t('rpmPeriodRecord.equipmentUsage')" prop="equipmentUsage">
          <el-input v-model="form.equipmentUsage" type="textarea" :rows="2" maxlength="2000" show-word-limit />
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

    <el-dialog v-model="generateDialog.visible" :title="t('rpmPeriodRecord.generateStageTitle')" width="480px" append-to-body destroy-on-close>
      <el-form ref="generateFormRef" :model="generateForm" :rules="generateRules" label-width="110px">
        <el-form-item :label="t('rpmPeriodRecord.phaseName')" prop="phaseName">
          <el-input v-model="generateForm.phaseName" maxlength="200" show-word-limit :placeholder="t('rpmPeriodRecord.phaseNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('rpmPeriodRecord.bizYearMonth')" prop="bizYearMonth">
          <el-date-picker
            v-model="generateForm.bizYearMonth"
            type="month"
            value-format="YYYY-MM"
            :placeholder="t('rpmPeriodRecord.bizYearMonthPlaceholder')"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="generateLoading" type="primary" @click="submitGenerateStage">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="generateDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmPeriodRecord" lang="ts">
import { useI18n } from 'vue-i18n';
import { getProject, listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { listProjectMilestone } from '@/api/rpm/project/milestone';
import {
  addPeriodRecord,
  delPeriodRecord,
  generateStageReport,
  getPeriodRecord,
  listPeriodRecord,
  PeriodRecordEquipmentLine,
  PeriodRecordForm,
  PeriodRecordPersonnelLine,
  PeriodRecordQuery,
  PeriodRecordVO,
  savePeriodRecordEquipment,
  savePeriodRecordPersonnel,
  updatePeriodRecord
} from '@/api/rpm/project/periodRecord';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();
const router = useRouter();
const { rpm_period_record_mode } = toRefs<any>(proxy?.useDict('rpm_period_record_mode'));

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const dataList = ref<PeriodRecordVO[]>([]);
const loading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const formRef = ref<ElFormInstance>();
const dialog = reactive<DialogOption>({ visible: false, title: '' });
const generateDialog = reactive({ visible: false });
const generateLoading = ref(false);
const generateFormRef = ref<ElFormInstance>();
const generateForm = reactive({
  phaseName: '',
  bizYearMonth: undefined as string | undefined
});
const generateRules = computed(() => ({
  phaseName: [{ required: true, message: t('rpmPeriodRecord.validationPhaseNameRequired'), trigger: 'blur' }],
  bizYearMonth: [{ required: true, message: t('rpmPeriodRecord.validationBizYearMonthRequired'), trigger: 'change' }]
}));

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const initForm: PeriodRecordForm = {
  recordId: undefined,
  projectId: undefined,
  recordMode: 'MONTHLY',
  bizYearMonth: undefined,
  phaseName: undefined,
  reportDate: undefined,
  progressSummary: undefined,
  equipmentUsage: undefined,
  personnelNote: undefined,
  remark: undefined
};

const form = ref<PeriodRecordForm>({ ...initForm });
const personnelLines = ref<PeriodRecordPersonnelLine[]>([]);
const equipmentLines = ref<PeriodRecordEquipmentLine[]>([]);

const hasPersonnelDetail = computed(() => personnelLines.value.some((line) => !!line.personName?.trim()));
const hasEquipmentDetail = computed(() => equipmentLines.value.some((line) => !!line.equipmentName?.trim()));

const summarizePersonnelNote = () =>
  personnelLines.value
    .filter((line) => line.personName?.trim())
    .map((line) => `${line.personName?.trim()}${line.workHours != null ? ` ${line.workHours}h` : ''}${line.workContent?.trim() ? ` ${line.workContent.trim()}` : ''}`)
    .join('；');

const summarizeEquipmentUsage = () =>
  equipmentLines.value
    .filter((line) => line.equipmentName?.trim())
    .map((line) => `${line.equipmentName?.trim()}${line.usageHours != null ? ` ${line.usageHours}h` : ''}${line.usageDesc?.trim() ? ` ${line.usageDesc.trim()}` : ''}`)
    .join('；');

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
  recordMode: [{ required: true, message: t('rpmPeriodRecord.validationRecordModeRequired'), trigger: 'change' }],
  bizYearMonth: [
    {
      validator: (_r: unknown, _v: unknown, cb: (e?: Error) => void) => {
        if (form.value.recordMode === 'MONTHLY' && !form.value.bizYearMonth) {
          cb(new Error(t('rpmPeriodRecord.validationBizYearMonthRequired')));
          return;
        }
        cb();
      },
      trigger: 'change'
    }
  ],
  phaseName: [
    {
      validator: (_r: unknown, _v: unknown, cb: (e?: Error) => void) => {
        if (form.value.recordMode === 'PHASE' && !form.value.phaseName?.trim()) {
          cb(new Error(t('rpmPeriodRecord.validationPhaseNameRequired')));
          return;
        }
        cb();
      },
      trigger: 'blur'
    }
  ]
}));

const onModeChange = () => {
  if (form.value.recordMode === 'MONTHLY') {
    form.value.phaseName = undefined;
  } else {
    form.value.bizYearMonth = undefined;
  }
};

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 400,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const getList = async () => {
  loading.value = true;
  try {
    const q: PeriodRecordQuery = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      q.projectId = queryParams.projectId;
    }
    const res = (await listPeriodRecord(q)) as { rows?: PeriodRecordVO[]; total?: number };
    dataList.value = res.rows || [];
    total.value = res.total ?? 0;
  } finally {
    loading.value = false;
  }
};

const handleProjectChange = () => {
  queryParams.pageNum = 1;
  getList();
};

const handleSelectionChange = (selection: PeriodRecordVO[]) => {
  ids.value = selection.map((r) => r.recordId!);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { ...initForm, projectId: queryParams.projectId };
  personnelLines.value = [];
  equipmentLines.value = [];
  formRef.value?.resetFields();
};

const addPersonnelLine = () => {
  personnelLines.value.push({ personName: '', roleTitle: '', workHours: 8, workContent: '' });
};

const removePersonnelLine = (index: number) => {
  personnelLines.value.splice(index, 1);
};

const addEquipmentLine = () => {
  equipmentLines.value.push({ equipmentName: '', usageHours: undefined, usageDesc: '' });
};

const removeEquipmentLine = (index: number) => {
  equipmentLines.value.splice(index, 1);
};

const resolveRecordIdAfterSave = async (effectivePid: string | number): Promise<string | number | undefined> => {
  if (form.value.recordId) {
    return form.value.recordId;
  }
  const listRes = (await listPeriodRecord({ projectId: effectivePid, pageNum: 1, pageSize: 50 })) as {
    rows?: PeriodRecordVO[];
  };
  const rows = listRes.rows || [];
  return rows.find((r) => {
    if (r.recordMode !== form.value.recordMode) return false;
    if (form.value.recordMode === 'MONTHLY') {
      return r.bizYearMonth === form.value.bizYearMonth;
    }
    return r.phaseName === form.value.phaseName;
  })?.recordId;
};

const saveDetailLines = async (recordId: string | number) => {
  const personnelPayload = personnelLines.value
    .filter((line) => line.personName?.trim())
    .map((line) => ({
      personName: line.personName?.trim(),
      roleTitle: line.roleTitle?.trim(),
      workHours: line.workHours,
      workContent: line.workContent?.trim()
    }));
  const equipmentPayload = equipmentLines.value
    .filter((line) => line.equipmentName?.trim())
    .map((line) => ({
      equipmentName: line.equipmentName?.trim(),
      usageHours: line.usageHours,
      usageDesc: line.usageDesc?.trim()
    }));
  await savePeriodRecordPersonnel(recordId, personnelPayload);
  await savePeriodRecordEquipment(recordId, equipmentPayload);
};

const handleAdd = () => {
  resetForm();
  dialog.visible = true;
  dialog.title = t('rpmPeriodRecord.dialogAdd');
};

const handleUpdate = async (row?: PeriodRecordVO) => {
  resetForm();
  const id = row?.recordId ?? ids.value[0];
  const res = (await getPeriodRecord(id)) as { data?: PeriodRecordVO };
  Object.assign(form.value, res.data || {});
  personnelLines.value = (res.data?.personnelLines || []).map((line) => ({ ...line }));
  equipmentLines.value = (res.data?.equipmentLines || []).map((line) => ({ ...line }));
  dialog.visible = true;
  dialog.title = t('rpmPeriodRecord.dialogEdit');
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const effectivePid = queryParams.projectId ?? form.value.projectId;
    if (effectivePid === undefined || effectivePid === null || effectivePid === '') {
      proxy?.$modal.msgWarning(t('rpmCommon.validationProjectRequired'));
      return;
    }
    buttonLoading.value = true;
    try {
      form.value.projectId = effectivePid;
      if (form.value.recordMode === 'PHASE') {
        form.value.bizYearMonth = undefined;
      }
      if (form.value.recordMode === 'MONTHLY') {
        form.value.phaseName = undefined;
      }
      if (hasPersonnelDetail.value) {
        form.value.personnelNote = summarizePersonnelNote();
      }
      if (hasEquipmentDetail.value) {
        form.value.equipmentUsage = summarizeEquipmentUsage();
      }
      if (form.value.recordId) {
        await updatePeriodRecord(form.value);
        await saveDetailLines(form.value.recordId);
        proxy?.$modal.msgSuccess(t('rpmMilestone.updateSuccess'));
      } else {
        await addPeriodRecord(form.value);
        const newId = await resolveRecordIdAfterSave(effectivePid);
        if (newId) {
          await saveDetailLines(newId);
        }
        proxy?.$modal.msgSuccess(t('rpmBudgetItem.saveSuccess'));
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: PeriodRecordVO) => {
  const _ids = row?.recordId ?? ids.value;
  await proxy?.$modal.confirm(t('rpmPeriodRecord.deleteConfirm'));
  await delPeriodRecord(_ids);
  proxy?.$modal.msgSuccess(t('rpmMilestone.deleteSuccess'));
  await getList();
};

const openGenerateStage = () => {
  if (!queryParams.projectId) {
    proxy?.$modal.msgWarning(t('rpmPeriodRecord.generateStageNeedProject'));
    return;
  }
  generateForm.phaseName = '';
  generateForm.bizYearMonth = undefined;
  generateDialog.visible = true;
};

const submitGenerateStage = () => {
  generateFormRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId || !generateForm.bizYearMonth) return;
    generateLoading.value = true;
    try {
      await generateStageReport({
        projectId: queryParams.projectId,
        phaseName: generateForm.phaseName.trim(),
        bizYearMonth: generateForm.bizYearMonth
      });
      proxy?.$modal.msgSuccess(t('rpmPeriodRecord.generateStageSuccess'));
      generateDialog.visible = false;
      await getList();
    } finally {
      generateLoading.value = false;
    }
  });
};

const goMilestone = () => {
  router.push({
    path: '/rpm/execution/milestone',
    query: queryParams.projectId ? { projectId: String(queryParams.projectId) } : {}
  });
};

const goProjectManage = () => {
  router.push({ path: '/rpm/execution/projectManage' });
};

const effectiveDialogProjectId = () => queryParams.projectId ?? form.value.projectId;

const goAchievementRegister = () => {
  const pid = effectiveDialogProjectId();
  router.push({
    path: '/rpm/achv/achievement',
    query: pid !== undefined && pid !== null && pid !== '' ? { projectId: String(pid) } : {}
  });
};

const fillPhaseFromMilestone = async () => {
  const pid = effectiveDialogProjectId();
  if (pid === undefined || pid === null || pid === '') {
    proxy?.$modal.msgWarning(t('rpmCommon.validationProjectRequired'));
    return;
  }
  const res = await listProjectMilestone({ projectId: pid, pageNum: 1, pageSize: 100 });
  const named = (res.rows || []).filter((row) => row.milestoneName?.trim());
  named.sort((a, b) =>
    String(b.actualDate || b.planDate || '').localeCompare(String(a.actualDate || a.planDate || ''))
  );
  const name = named[0]?.milestoneName?.trim();
  if (!name) {
    proxy?.$modal.msgWarning(t('rpmPeriodRecord.fillPhaseFromMilestoneEmpty'));
    return;
  }
  form.value.phaseName = name;
};

const applyRouteProjectFilter = async () => {
  const q = route.query.projectId;
  if (!q) return;
  const id = Array.isArray(q) ? q[0] : q;
  if (id == null || String(id) === '') return;
  queryParams.projectId = id as string | number;
  const inList = projectOptions.value.some((o) => String(o.value) === String(id));
  if (inList) return;
  try {
    const res = await getProject(id as string | number);
    const p = res.data;
    if (p?.projectId) {
      projectOptions.value = [
        {
          label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || String(p.projectId)),
          value: p.projectId as string | number
        },
        ...projectOptions.value
      ];
    }
  } catch {
    proxy?.$modal.msgWarning(t('rpmPeriodRecord.projectNotInScopeWarn'));
  }
};

onMounted(async () => {
  await loadProjectOptions();
  await applyRouteProjectFilter();
  await getList();
});
</script>
