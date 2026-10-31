<template>
  <div :class="embedded ? 'project-period-workspace' : 'page-container'">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmPeriodRecord.title') }}</span>
          <el-select
            v-if="!hasFixedProject"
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
      <feature-hint v-if="!embedded" storage-key="rpm-periodRecord" :title="t('rpmPeriodRecord.alert')" />

      <div v-if="!queryParams.projectId && !embedded" class="mb-3 flex flex-wrap gap-2">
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
            >{{ t('rpmProjectExecution.previewReport') }}</el-button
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
        <el-table-column :label="t('rpmProjectExecution.reportPeriod')" min-width="170">
          <template #default="scope">{{ scope.row.reportFrom ? `${scope.row.reportFrom} — ${scope.row.reportTo}` : '—' }}</template>
        </el-table-column>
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
        <el-form-item v-if="!queryParams.projectId && !hasFixedProject" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select v-model="form.projectId" filterable clearable :placeholder="t('rpmCommon.validationProjectRequired')" style="width: 100%">
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmPeriodRecord.recordMode')" prop="recordMode">
          <el-select
            v-model="form.recordMode"
            :disabled="!!form.sourceSnapshot"
            :placeholder="t('workflowProcessComponents.selectPh')"
            style="width: 100%"
            @change="onModeChange"
          >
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
        <el-form-item v-if="form.recordMode === 'MONTHLY' && !form.recordId">
          <el-button :loading="reuseLoading" @click="openReusePrevious">{{ t('rpmProjectExecution.reusePrevious') }}</el-button>
        </el-form-item>
        <el-form-item v-if="form.recordMode === 'PHASE'" :label="t('rpmPeriodRecord.phaseName')" prop="phaseName">
          <div class="w-full">
            <el-input v-model="form.phaseName" maxlength="200" show-word-limit :placeholder="t('rpmPeriodRecord.phaseNamePlaceholder')" />
            <el-button class="mt-1" link type="primary" @click="fillPhaseFromMilestone">{{ t('rpmPeriodRecord.fillPhaseFromMilestone') }}</el-button>
          </div>
        </el-form-item>
        <el-form-item v-if="form.reportFrom" :label="t('rpmProjectExecution.reportPeriod')">
          {{ form.reportFrom }} — {{ form.reportTo }}
        </el-form-item>
        <el-form-item v-if="form.sourceSnapshot" :label="t('rpmProjectExecution.sourceSnapshot')">
          <div>
            <p>{{ t('rpmProjectExecution.sourceHint') }}</p>
            <el-button link type="primary" @click="sourceDialogVisible = true">{{ t('rpmProjectExecution.sourceShow') }}</el-button>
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
              show-word-limit
              :placeholder="t('rpmPeriodRecord.progressPlaceholder')"
            />
            <el-button class="mt-1" link type="primary" @click="goAchievementRegister">{{ t('rpmPeriodRecord.goAchievementRegister') }}</el-button>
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

    <el-dialog v-model="generateDialog.visible" :title="t('rpmProjectExecution.previewReport')" width="540px" append-to-body destroy-on-close>
      <el-alert :title="t('rpmProjectExecution.previewHint')" type="info" :closable="false" class="mb-4" />
      <el-form ref="generateFormRef" :model="generateForm" :rules="generateRules" label-width="110px">
        <el-form-item :label="t('rpmPeriodRecord.phaseName')" prop="phaseName">
          <el-input v-model="generateForm.phaseName" maxlength="200" show-word-limit :placeholder="t('rpmPeriodRecord.phaseNamePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('rpmProjectExecution.reportFrom')" prop="reportFrom">
          <el-date-picker
            v-model="generateForm.reportFrom"
            type="month"
            value-format="YYYY-MM"
            :placeholder="t('rpmPeriodRecord.bizYearMonthPlaceholder')"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item :label="t('rpmProjectExecution.reportTo')" prop="reportTo">
          <el-date-picker v-model="generateForm.reportTo" type="month" value-format="YYYY-MM" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="generateLoading" type="primary" @click="submitGenerateStage">{{ t('rpmProjectExecution.previewAction') }}</el-button>
        <el-button @click="generateDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="reuseDialog.visible" :title="t('rpmProjectExecution.reusePrevious')" width="620px" append-to-body>
      <el-alert :title="t('rpmProjectExecution.reuseHint')" type="info" :closable="false" />
      <p class="my-3">{{ t('rpmProjectExecution.previousMonth') }}：{{ previousRecord?.bizYearMonth }}</p>
      <div class="flex flex-wrap gap-4 mb-3">
        <el-checkbox v-model="reuseDialog.personnel">{{ t('rpmProjectExecution.reusePersonnel') }}</el-checkbox>
        <el-checkbox v-model="reuseDialog.equipment">{{ t('rpmProjectExecution.reuseEquipment') }}</el-checkbox>
        <el-checkbox v-model="reuseDialog.issues">{{ t('rpmProjectExecution.reuseIssues') }}</el-checkbox>
      </div>
      <p>{{ t('rpmProjectExecution.previousProgress') }}</p>
      <el-input v-model="reuseIssueText" type="textarea" :rows="6" />
      <template #footer>
        <el-button type="primary" @click="applyPrevious">{{ t('rpmProjectExecution.reuseApply') }}</el-button>
        <el-button @click="reuseDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>
    <el-dialog v-model="sourceDialogVisible" :title="t('rpmProjectExecution.sourceSnapshot')" width="720px" append-to-body>
      <el-descriptions v-if="sourceSummary" :column="2" border>
        <el-descriptions-item :label="t('rpmProjectExecution.sourceGeneratedAt')" :span="2">{{ sourceSummary.generatedAt }}</el-descriptions-item>
        <el-descriptions-item v-for="item in sourceSummary.groups" :key="item.key" :label="t(item.label)">{{ item.count }}</el-descriptions-item>
      </el-descriptions>
      <pre class="report-sources">{{ sourceDisplay }}</pre>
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
  delPeriodRecord,
  getPeriodRecord,
  listPeriodRecord,
  PeriodRecordEquipmentLine,
  PeriodRecordForm,
  PeriodRecordPersonnelLine,
  PeriodRecordQuery,
  PeriodRecordVO,
  previewPeriodReport,
  reusePreviousPeriod,
  savePeriodDraft
} from '@/api/rpm/project/periodRecord';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { resolveWorkspaceProjectId, type ProjectWorkspaceKey } from '@/utils/rpm/projectWorkspace';

const props = withDefaults(defineProps<{ projectId?: string | number; embedded?: boolean }>(), { embedded: false });
const emit = defineEmits<{ changed: []; navigate: [workspace: ProjectWorkspaceKey] }>();
const hasFixedProject = computed(() => props.embedded || props.projectId != null);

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
  reportFrom: undefined as string | undefined,
  reportTo: undefined as string | undefined
});
const generateRules = computed(() => ({
  phaseName: [{ required: true, message: t('rpmPeriodRecord.validationPhaseNameRequired'), trigger: 'blur' }],
  reportFrom: [{ required: true, message: t('rpmProjectExecution.rangeRequired'), trigger: 'change' }],
  reportTo: [{ required: true, message: t('rpmProjectExecution.rangeRequired'), trigger: 'change' }]
}));

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: resolveWorkspaceProjectId(props.projectId, route.query.projectId, props.embedded) as string | number | undefined
});

const initForm: PeriodRecordForm = {
  recordId: undefined,
  projectId: undefined,
  recordMode: 'MONTHLY',
  bizYearMonth: undefined,
  phaseName: undefined,
  reportFrom: undefined,
  reportTo: undefined,
  sourceSnapshot: undefined,
  reportDate: undefined,
  progressSummary: undefined,
  equipmentUsage: undefined,
  personnelNote: undefined,
  remark: undefined
};

const form = ref<PeriodRecordForm>({ ...initForm });
const personnelLines = ref<PeriodRecordPersonnelLine[]>([]);
const equipmentLines = ref<PeriodRecordEquipmentLine[]>([]);
const reuseLoading = ref(false);
const reuseDialog = reactive({ visible: false, personnel: true, equipment: true, issues: false });
const previousRecord = ref<PeriodRecordVO>();
const reuseIssueText = ref('');
const sourceDialogVisible = ref(false);
const sourceData = computed(() => {
  try {
    return form.value.sourceSnapshot ? (JSON.parse(form.value.sourceSnapshot) as Record<string, unknown>) : undefined;
  } catch {
    return undefined;
  }
});
const sourceSummary = computed(() =>
  sourceData.value
    ? {
        generatedAt: String(sourceData.value.generatedAt ?? ''),
        groups: [
          { key: 'monthlyRecords', label: 'rpmProjectExecution.sourceMonthly' },
          { key: 'milestones', label: 'rpmProjectExecution.sourceMilestone' },
          { key: 'achievements', label: 'rpmProjectExecution.sourceAchievement' },
          { key: 'budgetExecutions', label: 'rpmProjectExecution.sourceBudget' }
        ].map((item) => ({ ...item, count: Array.isArray(sourceData.value?.[item.key]) ? (sourceData.value?.[item.key] as unknown[]).length : 0 }))
      }
    : undefined
);
const sourceDisplay = computed(() => {
  if (!sourceData.value) return t('rpmProjectExecution.sourceUnknown');
  const groups = [
    { key: 'monthlyRecords', label: 'rpmProjectExecution.sourceMonthly', id: 'recordId', title: 'bizYearMonth', date: 'reportDate' },
    { key: 'milestones', label: 'rpmProjectExecution.sourceMilestone', id: 'milestoneId', title: 'milestoneName', date: 'actualDate' },
    { key: 'achievements', label: 'rpmProjectExecution.sourceAchievement', id: 'achievementId', title: 'achvTitle', date: 'publishDate' },
    { key: 'budgetExecutions', label: 'rpmProjectExecution.sourceBudget', id: 'executionId', title: 'voucherNo', date: 'occurDate' }
  ];
  return groups
    .map((group) => {
      const rows = sourceData.value?.[group.key];
      const entries = Array.isArray(rows) ? (rows as Record<string, unknown>[]) : [];
      return `${t(group.label)}\n${entries.map((row) => `#${String(row[group.id] ?? '')} ${String(row[group.title] ?? '')} ${String(row[group.date] ?? '').slice(0, 10)}${group.key === 'budgetExecutions' ? ` ${String(row.amount ?? 0)} 元` : ''}`).join('\n')}`;
    })
    .join('\n\n');
});

const hasPersonnelDetail = computed(() => personnelLines.value.some((line) => !!line.personName?.trim()));
const hasEquipmentDetail = computed(() => equipmentLines.value.some((line) => !!line.equipmentName?.trim()));

const summarizePersonnelNote = () =>
  personnelLines.value
    .filter((line) => line.personName?.trim())
    .map(
      (line) =>
        `${line.personName?.trim()}${line.workHours != null ? ` ${line.workHours}h` : ''}${line.workContent?.trim() ? ` ${line.workContent.trim()}` : ''}`
    )
    .join('；');

const summarizeEquipmentUsage = () =>
  equipmentLines.value
    .filter((line) => line.equipmentName?.trim())
    .map(
      (line) =>
        `${line.equipmentName?.trim()}${line.usageHours != null ? ` ${line.usageHours}h` : ''}${line.usageDesc?.trim() ? ` ${line.usageDesc.trim()}` : ''}`
    )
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
    form.value.reportFrom = undefined;
    form.value.reportTo = undefined;
    form.value.sourceSnapshot = undefined;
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
  if (hasFixedProject.value && !resolveWorkspaceProjectId(props.projectId, undefined, props.embedded)) {
    dataList.value = [];
    total.value = 0;
    return;
  }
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
  personnelLines.value.push({ personName: '', roleTitle: '', workHours: undefined, workContent: '' });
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

const openReusePrevious = async () => {
  const pid = queryParams.projectId ?? form.value.projectId;
  if (pid == null || pid === '' || !form.value.bizYearMonth) {
    proxy?.$modal.msgWarning(t('rpmProjectExecution.reuseMonthRequired'));
    return;
  }
  reuseLoading.value = true;
  try {
    const res = await reusePreviousPeriod(pid, form.value.bizYearMonth);
    previousRecord.value = res.data;
    reuseIssueText.value = res.data.progressSummary || '';
    Object.assign(reuseDialog, { visible: true, personnel: true, equipment: true, issues: false });
  } finally {
    reuseLoading.value = false;
  }
};

const applyPrevious = () => {
  if (reuseDialog.personnel)
    personnelLines.value = (previousRecord.value?.personnelLines || []).map((line) => ({
      personName: line.personName,
      roleTitle: line.roleTitle,
      workHours: undefined,
      workContent: ''
    }));
  if (reuseDialog.equipment)
    equipmentLines.value = (previousRecord.value?.equipmentLines || []).map((line) => ({
      equipmentName: line.equipmentName,
      usageHours: undefined,
      usageDesc: ''
    }));
  if (reuseDialog.issues && reuseIssueText.value.trim()) {
    form.value.progressSummary = [form.value.progressSummary, `${t('rpmProjectExecution.pendingIssuesPrefix')}\n${reuseIssueText.value.trim()}`]
      .filter(Boolean)
      .join('\n\n');
  }
  reuseDialog.visible = false;
  proxy?.$modal.msgSuccess(t('rpmProjectExecution.reused'));
};

const handleAdd = () => {
  resetForm();
  form.value.bizYearMonth = new Date().toLocaleDateString('sv-SE').slice(0, 7);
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
      await savePeriodDraft({
        ...form.value,
        personnelLines: personnelLines.value
          .filter((line) => line.personName?.trim())
          .map((line) => ({
            personName: line.personName?.trim(),
            roleTitle: line.roleTitle?.trim(),
            workHours: line.workHours,
            workContent: line.workContent?.trim()
          })),
        equipmentLines: equipmentLines.value
          .filter((line) => line.equipmentName?.trim())
          .map((line) => ({
            equipmentName: line.equipmentName?.trim(),
            usageHours: line.usageHours,
            usageDesc: line.usageDesc?.trim()
          }))
      });
      proxy?.$modal.msgSuccess(t('rpmBudgetItem.saveSuccess'));
      dialog.visible = false;
      await getList();
      emit('changed');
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
  emit('changed');
};

const openGenerateStage = () => {
  if (!queryParams.projectId) {
    proxy?.$modal.msgWarning(t('rpmPeriodRecord.generateStageNeedProject'));
    return;
  }
  generateForm.phaseName = '';
  generateForm.reportFrom = undefined;
  generateForm.reportTo = undefined;
  generateDialog.visible = true;
};

const submitGenerateStage = () => {
  generateFormRef.value?.validate(async (valid: boolean) => {
    if (!valid || !queryParams.projectId || !generateForm.reportFrom || !generateForm.reportTo) return;
    if (generateForm.reportFrom > generateForm.reportTo) {
      proxy?.$modal.msgWarning(t('rpmProjectExecution.rangeInvalid'));
      return;
    }
    generateLoading.value = true;
    try {
      const res = await previewPeriodReport({
        projectId: queryParams.projectId,
        phaseName: generateForm.phaseName.trim(),
        reportFrom: generateForm.reportFrom,
        reportTo: generateForm.reportTo
      });
      resetForm();
      Object.assign(form.value, res.data);
      generateDialog.visible = false;
      dialog.title = t('rpmProjectExecution.previewReport');
      dialog.visible = true;
    } finally {
      generateLoading.value = false;
    }
  });
};

const goMilestone = () => {
  if (props.embedded) {
    emit('navigate', 'overview');
    return;
  }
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
  if (props.embedded) {
    emit('navigate', 'achievement');
    return;
  }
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
  named.sort((a, b) => String(b.actualDate || b.planDate || '').localeCompare(String(a.actualDate || a.planDate || '')));
  const name = named[0]?.milestoneName?.trim();
  if (!name) {
    proxy?.$modal.msgWarning(t('rpmPeriodRecord.fillPhaseFromMilestoneEmpty'));
    return;
  }
  form.value.phaseName = name;
};

const applyRouteProjectFilter = async (): Promise<boolean> => {
  const id = resolveWorkspaceProjectId(props.projectId, route.query.projectId, props.embedded);
  if (id == null) {
    if (hasFixedProject.value) {
      queryParams.projectId = undefined;
      dataList.value = [];
      total.value = 0;
    }
    return false;
  }
  const unchanged = String(queryParams.projectId ?? '') === id;
  if (!unchanged) {
    const matched = projectOptions.value.find((o) => String(o.value) === id);
    queryParams.projectId = matched ? matched.value : id;
  }
  const inList = projectOptions.value.some((o) => String(o.value) === id);
  if (!inList && !hasFixedProject.value) {
    try {
      const res = await getProject(id);
      const p = res.data;
      if (p?.projectId) {
        projectOptions.value = [
          {
            label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || String(p.projectId)),
            value: p.projectId as string | number
          },
          ...projectOptions.value
        ];
        queryParams.projectId = p.projectId as string | number;
      }
    } catch {
      proxy?.$modal.msgWarning(t('rpmPeriodRecord.projectNotInScopeWarn'));
    }
  }
  return !unchanged;
};

onMounted(async () => {
  if (!hasFixedProject.value) await loadProjectOptions();
  await applyRouteProjectFilter();
  await getList();
});

watch(
  () => [props.projectId, hasFixedProject.value ? undefined : route.query.projectId],
  async () => {
    dialog.visible = false;
    generateDialog.visible = false;
    reuseDialog.visible = false;
    ids.value = [];
    single.value = true;
    multiple.value = true;
    const changed = await applyRouteProjectFilter();
    if (!changed) {
      return;
    }
    queryParams.pageNum = 1;
    await getList();
  }
);
</script>

<style scoped>
.report-sources {
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  max-height: 50vh;
  overflow: auto;
  margin-top: 16px;
  line-height: 1.8;
}
</style>
