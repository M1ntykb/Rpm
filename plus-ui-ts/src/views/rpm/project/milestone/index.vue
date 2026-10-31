<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ t('rpmMilestone.title') }}</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.filterProjectOptional')"
            style="width: 320px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
          <el-button type="primary" link :disabled="!queryParams.projectId" @click="openProjectProgressDetail">{{
            t('rpmMilestone.detailPage')
          }}</el-button>
        </div>
      </template>

      <feature-hint v-if="!queryParams.projectId" storage-key="rpm-milestone-portfolio" :title="t('rpmMilestone.portfolioOverviewHint')" />
      <feature-hint storage-key="rpm-milestone" :title="t('rpmMilestone.alert')" />

      <div v-if="!queryParams.projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:periodRecord:list']" type="primary" plain @click="goPeriodRecord">{{
          t('rpmMilestone.goPeriodRecord')
        }}</el-button>
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{ t('rpmMilestone.goProjectManage') }}</el-button>
      </div>

      <el-descriptions
        v-if="queryParams.projectId && milestoneSummary"
        :title="t('rpmMilestone.overviewTitle')"
        :column="4"
        border
        size="small"
        class="mb-3"
      >
        <el-descriptions-item :label="t('rpmMilestone.totalNodes')">{{ milestoneSummary.totalCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmMilestone.completed')">{{ milestoneSummary.completedCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmMilestone.overdue')">{{ milestoneSummary.overdueCount ?? 0 }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmMilestone.finalClosureCompleted')">
          <el-tag :type="milestoneSummary.finalClosureCompleted ? 'success' : 'info'" size="small">
            {{ milestoneSummary.finalClosureCompleted ? t('rpmMilestone.yes') : t('rpmMilestone.no') }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>

      <div class="mb-2">
        <el-button v-if="isMobile" text type="primary" @click="filterCollapsed = !filterCollapsed">
          {{ filterCollapsed ? t('common.expandFilter') : t('common.collapseFilter') }}
        </el-button>
        <el-form v-show="!isMobile || !filterCollapsed" :inline="true" class="mb-2">
          <el-form-item :label="t('rpmMilestone.name')">
            <el-input
              v-model="filters.milestoneName"
              :placeholder="t('rpmMilestone.namePlaceholder')"
              clearable
              style="width: 160px"
              @keyup.enter="handleSearch"
            />
          </el-form-item>
          <el-form-item :label="t('rpmMilestone.nodeType')">
            <el-select v-model="filters.milestoneType" :placeholder="t('rpmApproval.search.all')" clearable style="width: 150px">
              <el-option v-for="d in rpm_milestone_type" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('rpmMilestone.status')">
            <el-select v-model="filters.milestoneStatus" :placeholder="t('rpmApproval.search.all')" clearable style="width: 120px">
              <el-option v-for="d in rpm_milestone_status" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item :label="t('rpmMilestone.reportPeriod')">
            <el-input
              v-model="filters.reportPeriod"
              :placeholder="t('rpmMilestone.reportPeriodPlaceholder')"
              clearable
              style="width: 130px"
              @keyup.enter="handleSearch"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleSearch">{{ t('workflowTaskWait.search') }}</el-button>
            <el-button icon="Refresh" @click="resetFilters">{{ t('workflowTaskWait.reset') }}</el-button>
          </el-form-item>
        </el-form>
      </div>

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:milestone:add']" type="primary" plain icon="Plus" @click="handleAdd">{{
            t('workflowProcessDefinition.add')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:milestone:edit']" type="success" plain icon="Edit" :disabled="single" @click="handleUpdate()">{{
            t('workflowProcessDefinition.edit')
          }}</el-button>
        </el-col>
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:milestone:remove']" type="danger" plain icon="Delete" :disabled="multiple" @click="handleDelete()">{{
            t('workflowProcessDefinition.delete')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmMilestone.nodeType')" prop="milestoneType" width="130">
          <template #default="scope">
            <dict-tag v-if="scope.row.milestoneType" :options="rpm_milestone_type" :value="scope.row.milestoneType" />
            <span v-else>{{ t('rpmWorkflowHandle.empty') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmMilestone.nameColumn')" prop="milestoneName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmMilestone.reportPeriod')" prop="reportPeriod" width="120" show-overflow-tooltip />
        <el-table-column :label="t('rpmMilestone.status')" prop="milestoneStatus" width="100">
          <template #default="scope">
            <dict-tag :options="rpm_milestone_status" :value="scope.row.milestoneStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmMilestone.planDate')" prop="planDate" width="110" />
        <el-table-column :label="t('rpmMilestone.actualDate')" prop="actualDate" width="110" />
        <el-table-column :label="t('rpmMilestone.material')" min-width="100">
          <template #default="scope">
            <el-link
              v-if="safeExternalHttpUrl(scope.row.documentUrl)"
              :href="safeExternalHttpUrl(scope.row.documentUrl)"
              target="_blank"
              rel="noopener noreferrer"
              type="primary"
              >{{ t('rpmMilestone.externalLink') }}</el-link
            >
            <el-tag v-if="scope.row.attachmentOssIds" size="small" class="ml-1" type="info">{{ t('workflowProcessComponents.attachment') }}</el-tag>
            <span v-if="!scope.row.documentUrl && !scope.row.attachmentOssIds">{{ t('rpmWorkflowHandle.empty') }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('workflowTaskWait.actions')" width="140" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['rpm:milestone:edit']" link type="primary" @click="handleUpdate(scope.row)">{{
              t('workflowProcessDefinition.edit')
            }}</el-button>
            <el-button v-hasPermi="['rpm:milestone:remove']" link type="danger" @click="handleDelete(scope.row)">{{
              t('workflowProcessDefinition.delete')
            }}</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.milestoneId"
          :title="row.milestoneName"
          :subtitle="row.projectNo || row.projectName"
          :fields="[
            { label: t('rpmMilestone.nodeType'), value: dictLabel(rpm_milestone_type, row.milestoneType) },
            { label: t('rpmMilestone.reportPeriod'), value: row.reportPeriod },
            { label: t('rpmMilestone.planDate'), value: row.planDate },
            { label: t('rpmMilestone.actualDate'), value: row.actualDate }
          ]"
        >
          <template #status>
            <dict-tag :options="rpm_milestone_status" :value="row.milestoneStatus" />
          </template>
          <template #actions>
            <el-button v-hasPermi="['rpm:milestone:edit']" link type="primary" size="small" @click="handleUpdate(row)">
              {{ t('workflowProcessDefinition.edit') }}
            </el-button>
            <el-button v-hasPermi="['rpm:milestone:remove']" link type="danger" size="small" @click="handleDelete(row)">
              {{ t('workflowProcessDefinition.delete') }}
            </el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="720px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px">
        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select
            v-model="form.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.validationProjectRequired')"
            style="width: 100%"
            @change="loadSameProjectMilestones(form.projectId)"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.nodeType')" prop="milestoneType">
          <el-select v-model="form.milestoneType" clearable :placeholder="t('rpmMilestone.nodeTypePlaceholder')" style="width: 100%">
            <el-option v-for="d in rpm_milestone_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.name')" prop="milestoneName">
          <el-input v-model="form.milestoneName" maxlength="200" show-word-limit :placeholder="t('rpmMilestone.nameInputPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.reportPeriodTerm')" prop="reportPeriod">
          <el-input v-model="form.reportPeriod" maxlength="64" show-word-limit :placeholder="t('rpmMilestone.reportPeriodInputPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.description')" prop="milestoneDesc">
          <el-input
            v-model="form.milestoneDesc"
            type="textarea"
            :rows="2"
            maxlength="1000"
            show-word-limit
            :placeholder="t('rpmMilestone.descriptionPlaceholder')"
          />
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.status')" prop="milestoneStatus">
          <el-select v-model="form.milestoneStatus" style="width: 100%">
            <el-option v-for="d in rpm_milestone_status" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.planDate')" prop="planDate">
          <el-date-picker
            v-model="form.planDate"
            type="date"
            value-format="YYYY-MM-DD"
            style="width: 100%"
            :placeholder="t('rpmMilestone.planDatePlaceholder')"
          />
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.actualDate')" prop="actualDate">
          <el-date-picker
            v-model="form.actualDate"
            type="date"
            value-format="YYYY-MM-DD"
            style="width: 100%"
            :placeholder="t('rpmMilestone.actualDatePlaceholder')"
          />
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.predecessor')" prop="predecessorId">
          <el-select v-model="form.predecessorId" clearable filterable :placeholder="t('rpmMilestone.predecessorPlaceholder')" style="width: 100%">
            <el-option v-for="opt in predecessorOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.remindDaysBefore')" prop="remindDaysBefore">
          <el-input v-model="form.remindDaysBefore" maxlength="50" :placeholder="t('rpmMilestone.remindDaysBeforePlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.completionNote')" prop="completionNote">
          <el-input v-model="form.completionNote" type="textarea" :rows="2" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.documentUrl')" prop="documentUrl">
          <el-input v-model="form.documentUrl" maxlength="500" show-word-limit :placeholder="t('rpmMilestone.documentUrlPlaceholder')" />
        </el-form-item>
        <el-form-item :label="t('workflowProcessComponents.attachment')" prop="attachmentOssIds">
          <FileUpload v-model="form.attachmentOssIds" :upload-url="rpmOssUploadUrl" :data="rpmOssData" :limit="5" :file-size="20" />
        </el-form-item>
        <el-form-item :label="t('rpmMilestone.sortOrder')" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" controls-position="right" style="width: 160px" />
        </el-form-item>
        <el-form-item :label="t('workflowSpel.remark')" prop="remark">
          <el-input v-model="form.remark" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item v-if="form.milestoneId" :label="t('rpmCommon.changeReason')" prop="changeReason">
          <el-input v-model="form.changeReason" maxlength="200" show-word-limit :placeholder="t('rpmCommon.changeReasonPlaceholder')" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="buttonLoading" type="primary" @click="submitForm">{{ t('workflowProcessDefinition.msgBoxConfirm') }}</el-button>
        <el-button @click="dialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="RpmProjectMilestone" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_IN_RESEARCH_MODULES } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import {
  addProjectMilestone,
  delProjectMilestone,
  getMilestoneSummary,
  getProjectMilestone,
  listProjectMilestone,
  ProjectMilestoneForm,
  ProjectMilestoneSummaryVO,
  ProjectMilestoneVO,
  updateProjectMilestone
} from '@/api/rpm/project/milestone';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';
import { safeExternalHttpUrl } from '@/utils/validate';

const route = useRoute();
const router = useRouter();
const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const { rpm_milestone_status, rpm_milestone_type } = toRefs<any>(proxy?.useDict('rpm_milestone_status', 'rpm_milestone_type'));

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });
const filterCollapsed = ref(true);

watch(
  isMobile,
  (mobile) => {
    if (mobile) {
      filterCollapsed.value = true;
    }
  },
  { immediate: true }
);

const dictLabel = (options: Array<{ label: string; value: string | number }> | undefined, value?: string | number | null) => {
  if (value === undefined || value === null || value === '') return undefined;
  const hit = (options || []).find((d) => String(d.value) === String(value));
  return hit?.label ?? String(value);
};

const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const milestoneSummary = ref<ProjectMilestoneSummaryVO | null>(null);
const dataList = ref<ProjectMilestoneVO[]>([]);
const loading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const ids = ref<Array<string | number>>([]);
const single = ref(true);
const multiple = ref(true);
const formRef = ref<ElFormInstance>();

const dialog = reactive<DialogOption>({ visible: false, title: '' });

const filters = reactive({
  milestoneName: '',
  milestoneType: '',
  milestoneStatus: '',
  reportPeriod: ''
});

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const initForm: ProjectMilestoneForm = {
  milestoneId: undefined,
  projectId: undefined,
  milestoneName: undefined,
  milestoneDesc: undefined,
  milestoneType: undefined,
  reportPeriod: undefined,
  milestoneStatus: '0',
  predecessorId: undefined,
  remindDaysBefore: undefined,
  planDate: undefined,
  actualDate: undefined,
  completionNote: undefined,
  documentUrl: undefined,
  attachmentOssIds: undefined,
  sortOrder: 0,
  remark: undefined,
  changeReason: undefined
};

const form = ref<ProjectMilestoneForm>({ ...initForm });

const effectiveProjectId = computed(() => queryParams.projectId ?? form.value.projectId);

/** 前置里程碑候选：同项目其他里程碑（排除自身） */
const sameProjectMilestones = ref<ProjectMilestoneVO[]>([]);
const predecessorOptions = computed(() =>
  sameProjectMilestones.value
    .filter((m) => String(m.milestoneId) !== String(form.value.milestoneId ?? ''))
    .map((m) => ({
      label: (m.milestoneName || '') + (m.planDate ? `（${m.planDate}）` : ''),
      value: m.milestoneId as string | number
    }))
);

const loadSameProjectMilestones = async (projectId?: string | number) => {
  if (!projectId) {
    sameProjectMilestones.value = [];
    return;
  }
  try {
    const res = await listProjectMilestone({ projectId, pageNum: 1, pageSize: 200 });
    sameProjectMilestones.value = res.rows || [];
  } catch {
    sameProjectMilestones.value = [];
  }
};
const rpmOssUploadUrl = computed(() => (effectiveProjectId.value ? import.meta.env.VITE_APP_BASE_API + '/rpm/oss/upload' : ''));
const rpmOssData = computed(() => (effectiveProjectId.value ? { projectId: effectiveProjectId.value, category: 'MILESTONE' } : {}));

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
  milestoneName: [{ required: true, message: t('rpmMilestone.validationNameRequired'), trigger: 'blur' }],
  documentUrl: [
    { max: 500, message: t('rpmMilestone.validationUrlMax'), trigger: 'blur' },
    {
      validator: (_r: unknown, v: string, cb: (e?: Error) => void) => {
        if (v && !safeExternalHttpUrl(v)) {
          cb(new Error(t('rpmMilestone.validationUrlProtocol')));
          return;
        }
        cb();
      },
      trigger: 'blur'
    }
  ]
}));

const loadProjectOptions = async () => {
  const res = await listProject({
    pageNum: 1,
    pageSize: 200,
    applyStatusEq: '2',
    projectStatusIn: RPM_PROJECT_STATUS_IN_RESEARCH_MODULES
  } as ProjectQuery);
  projectOptions.value = (res.rows || []).map((p: ProjectVO) => ({
    label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
    value: p.projectId as string | number
  }));
};

const buildListQuery = () => {
  const q: Record<string, unknown> = {
    pageNum: queryParams.pageNum,
    pageSize: queryParams.pageSize
  };
  if (queryParams.projectId != null && queryParams.projectId !== '') {
    q.projectId = queryParams.projectId;
  }
  if (filters.milestoneName?.trim()) {
    q.milestoneName = filters.milestoneName.trim();
  }
  if (filters.milestoneType) {
    q.milestoneType = filters.milestoneType;
  }
  if (filters.milestoneStatus) {
    q.milestoneStatus = filters.milestoneStatus;
  }
  if (filters.reportPeriod?.trim()) {
    q.reportPeriod = filters.reportPeriod.trim();
  }
  return q;
};

const loadSummary = async () => {
  if (!queryParams.projectId) {
    milestoneSummary.value = null;
    return;
  }
  try {
    const res = await getMilestoneSummary(queryParams.projectId);
    milestoneSummary.value = res.data || null;
  } catch {
    milestoneSummary.value = null;
  }
};

const getList = async () => {
  loading.value = true;
  try {
    const res = await listProjectMilestone(buildListQuery());
    dataList.value = res.rows || [];
    total.value = res.total || 0;
    await loadSummary();
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetFilters = () => {
  filters.milestoneName = '';
  filters.milestoneType = '';
  filters.milestoneStatus = '';
  filters.reportPeriod = '';
  handleSearch();
};

const handleProjectChange = async () => {
  queryParams.pageNum = 1;
  if (!queryParams.projectId) {
    milestoneSummary.value = null;
  } else {
    filters.milestoneName = '';
    filters.milestoneType = '';
    filters.milestoneStatus = '';
    filters.reportPeriod = '';
  }
  await getList();
};

const handleSelectionChange = (selection: ProjectMilestoneVO[]) => {
  ids.value = selection.map((r) => r.milestoneId!);
  single.value = selection.length !== 1;
  multiple.value = !selection.length;
};

const resetForm = () => {
  form.value = { ...initForm, projectId: queryParams.projectId, milestoneStatus: '0', sortOrder: 0 };
  formRef.value?.resetFields();
};

const handleAdd = () => {
  resetForm();
  loadSameProjectMilestones(queryParams.projectId);
  dialog.visible = true;
  dialog.title = t('rpmMilestone.dialogAdd');
};

const handleUpdate = async (row?: ProjectMilestoneVO) => {
  resetForm();
  const id = row?.milestoneId ?? ids.value[0];
  const res = await getProjectMilestone(id);
  Object.assign(form.value, res.data);
  if (form.value.sortOrder === undefined || form.value.sortOrder === null) {
    form.value.sortOrder = 0;
  }
  loadSameProjectMilestones(form.value.projectId ?? queryParams.projectId);
  dialog.visible = true;
  dialog.title = t('rpmMilestone.dialogEdit');
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const effectivePid = queryParams.projectId ?? form.value.projectId;
    if (effectivePid === undefined || effectivePid === null || effectivePid === '') return;
    buttonLoading.value = true;
    try {
      form.value.projectId = effectivePid;
      if (form.value.milestoneId) {
        await updateProjectMilestone(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.updateSuccess'));
      } else {
        await addProjectMilestone(form.value);
        proxy?.$modal.msgSuccess(t('rpmMilestone.addSuccess'));
      }
      dialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

const handleDelete = async (row?: ProjectMilestoneVO) => {
  const _ids = row?.milestoneId ?? ids.value;
  await proxy?.$modal.confirm(t('rpmMilestone.deleteConfirm'));
  await delProjectMilestone(_ids);
  proxy?.$modal.msgSuccess(t('rpmMilestone.deleteSuccess'));
  await getList();
};

const openProjectProgressDetail = () => {
  if (!queryParams.projectId) return;
  router.push({ path: '/rpm/milestoneDetail', query: { projectId: String(queryParams.projectId) } });
};

const goPeriodRecord = () => {
  router.push({ path: '/rpm/execution/periodRecord' });
};

const goProjectManage = () => {
  router.push({ path: '/rpm/execution/projectManage' });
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
  if (applyProjectIdFromRoute()) {
    queryParams.pageNum = 1;
  }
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
