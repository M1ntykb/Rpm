<template>
  <div class="page-container">
    <feature-hint storage-key="rpm-historicalArchive" :title="t('historicalArchive.guide.title')">
      <div>{{ t('historicalArchive.guide.body') }}</div>
    </feature-hint>

    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center justify-between gap-2">
          <el-radio-group v-model="archiveTab" size="small" @change="handleQuery">
            <el-radio-button label="draft">{{ t('historicalArchive.tabs.draft') }}</el-radio-button>
            <el-radio-button label="archived">{{ t('historicalArchive.tabs.archived') }}</el-radio-button>
          </el-radio-group>
          <div class="flex gap-2">
            <el-button v-hasPermi="['rpm:projectArchive:add']" type="primary" plain icon="Plus" @click="handleCreateDraft">
              {{ t('historicalArchive.actions.createDraft') }}
            </el-button>
            <el-button
              v-if="archiveTab === 'draft' && !isMobile"
              v-hasPermi="['rpm:projectArchive:remove']"
              type="danger"
              plain
              icon="Delete"
              :disabled="!canDeleteSelection"
              :loading="deleting"
              @click="handleDelete()"
            >
              {{ t('historicalArchive.actions.deleteDraft') }}
            </el-button>
          </div>
        </div>
      </template>

      <div class="mb-3">
        <el-button v-if="isMobile" text type="primary" @click="filterCollapsed = !filterCollapsed">
          {{ filterCollapsed ? t('common.expandFilter') : t('common.collapseFilter') }}
        </el-button>
        <el-form v-show="!isMobile || !filterCollapsed" :inline="true" :model="queryParams" class="mb-0">
          <el-form-item :label="t('projectApply.labels.projectName')">
            <el-input v-model="queryParams.projectName" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item :label="t('projectApply.labels.projectNo')">
            <el-input v-model="queryParams.projectNo" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">{{ t('projectApply.actions.search') }}</el-button>
            <el-button icon="Refresh" @click="resetQuery">{{ t('projectApply.actions.reset') }}</el-button>
          </el-form-item>
        </el-form>
      </div>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column v-if="archiveTab === 'draft'" type="selection" width="55" align="center" />
        <el-table-column :label="t('projectApply.tableColumns.projectNo')" prop="projectNo" min-width="130" show-overflow-tooltip />
        <el-table-column :label="t('projectApply.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('projectApply.tableColumns.category')" prop="projectCategory" width="90">
          <template #default="scope">
            <dict-tag :options="rpm_project_category" :value="scope.row.projectCategory" />
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.tableColumns.projectStatus')" prop="projectStatus" width="120">
          <template #default="scope">
            <project-status-tag :options="rpm_project_status" :value="scope.row.projectStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('historicalArchive.columns.entrySource')" prop="entrySource" width="110">
          <template #default="scope">
            <dict-tag :options="rpm_project_entry_source" :value="scope.row.entrySource || 'HISTORICAL'" />
          </template>
        </el-table-column>
        <el-table-column :label="t('projectApply.tableColumns.createTime')" prop="updateTime" width="165" />
        <el-table-column :label="t('projectApply.tableColumns.actions')" width="220" fixed="right">
          <template #default="scope">
            <el-button link type="primary" @click="openEditor(scope.row, archiveTab === 'archived' ? 'readonly' : 'draft')">{{
              t('historicalArchive.actions.edit')
            }}</el-button>
            <el-button
              v-if="archiveTab === 'draft'"
              v-hasPermi="['rpm:projectArchive:confirm']"
              link
              type="success"
              @click="handleConfirm(scope.row)"
            >
              {{ t('historicalArchive.actions.confirm') }}
            </el-button>
            <el-button v-if="canDeleteRow(scope.row)" link type="danger" :disabled="deleting" @click="handleDelete(scope.row)">
              {{ t('projectApply.actions.delete') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in dataList"
          :key="row.projectId"
          :title="row.projectName"
          :subtitle="row.projectNo"
          :more-visible="(archiveTab === 'draft' && canConfirmDraft) || canDeleteRow(row)"
          :fields="[
            { label: t('projectApply.tableColumns.category'), value: dictLabel(rpm_project_category, row.projectCategory) },
            { label: t('historicalArchive.columns.entrySource'), value: dictLabel(rpm_project_entry_source, row.entrySource || 'HISTORICAL') },
            { label: t('projectApply.tableColumns.createTime'), value: row.updateTime }
          ]"
        >
          <template #status>
            <project-status-tag :options="rpm_project_status" :value="row.projectStatus" />
          </template>
          <template #actions>
            <el-button link type="primary" size="small" @click="openEditor(row, archiveTab === 'archived' ? 'readonly' : 'draft')">
              {{ t('historicalArchive.actions.edit') }}
            </el-button>
          </template>
          <template #more>
            <el-dropdown-item v-if="archiveTab === 'draft' && canConfirmDraft" @click="handleConfirm(row)">
              {{ t('historicalArchive.actions.confirm') }}
            </el-dropdown-item>
            <el-dropdown-item v-if="canDeleteRow(row)" :disabled="deleting" @click="handleDelete(row)">
              {{ t('projectApply.actions.delete') }}
            </el-dropdown-item>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>
      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-drawer v-model="editor.visible" :title="editor.title" :size="editorDrawerSize" destroy-on-close append-to-body @closed="onEditorClosed">
      <el-tabs v-model="editor.activeTab">
        <el-tab-pane :label="t('historicalArchive.editor.tabs.basic')" name="basic">
          <el-form ref="formRef" :model="form" :rules="rules" :label-width="formLabelWidth" :disabled="editor.readonly">
            <el-row :gutter="16">
              <el-col :xs="24" :span="12">
                <el-form-item :label="t('projectApply.form.projectName.label')" prop="projectName">
                  <el-input v-model="form.projectName" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :span="12">
                <el-form-item :label="t('projectApply.labels.projectNo')">
                  <el-input v-model="form.projectNo" :placeholder="t('historicalArchive.form.projectNoHint')" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :span="8">
                <el-form-item :label="t('projectApply.form.projectCategory.label')" prop="projectCategory">
                  <el-select v-model="form.projectCategory" class="w-full">
                    <el-option v-for="d in rpm_project_category" :key="d.value" :label="d.label" :value="d.value" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :xs="24" :span="8">
                <el-form-item :label="t('projectApply.form.reportingUnit.label')">
                  <el-input v-model="form.reportingUnit" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :span="12">
                <el-form-item :label="t('projectApply.form.undertakingDept.label')" prop="undertakingDeptId">
                  <el-select
                    v-model="form.undertakingDeptId"
                    filterable
                    clearable
                    class="w-full"
                    :placeholder="t('projectApply.form.undertakingDept.placeholder')"
                    @change="loadLeaders"
                  >
                    <el-option v-for="d in membershipDeptOptions" :key="d.deptId" :label="d.deptName" :value="d.deptId" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :xs="24" :span="12">
                <el-form-item :label="t('projectApply.form.leaderUserId.label')" prop="leaderUserId">
                  <el-select v-model="form.leaderUserId" filterable class="w-full">
                    <el-option v-for="u in leaderOptions" :key="u.userId" :label="u.nickName" :value="u.userId" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :xs="24" :span="12">
                <el-form-item :label="t('projectApply.form.planStartDate.label')">
                  <el-date-picker v-model="form.planStartDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
                </el-form-item>
              </el-col>
              <el-col :xs="24" :span="12">
                <el-form-item :label="t('projectApply.form.planEndDate.label')">
                  <el-date-picker v-model="form.planEndDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
                </el-form-item>
              </el-col>
            </el-row>
          </el-form>
        </el-tab-pane>

        <el-tab-pane :label="t('historicalArchive.editor.tabs.members')" name="members">
          <apply-form-members-section
            v-model:member-list="form.memberList"
            :disabled="editor.readonly"
            :dept-options="deptOptions"
            :default-dept-id="form.undertakingDeptId"
          />
        </el-tab-pane>

        <el-tab-pane :label="t('historicalArchive.editor.tabs.body')" name="body">
          <el-form :model="form" :label-width="formLabelWidthWide" :disabled="editor.readonly">
            <el-form-item v-for="field in bodyFields" :key="field.key" :label="field.label">
              <el-input v-model="(form as any)[field.key]" type="textarea" :rows="4" />
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane :label="t('historicalArchive.editor.tabs.budget')" name="budget">
          <apply-form-budget-section
            ref="budgetSectionRef"
            v-model:lines="applyBudgetLines"
            v-model:total-budget-amount="form.totalBudgetAmount"
            v-model:applied-budget-amount="form.appliedBudgetAmount"
            :editable="!editor.readonly"
            :show-export="!!form.projectId"
            :project-id="form.projectId"
          />
        </el-tab-pane>

        <el-tab-pane :label="t('historicalArchive.editor.tabs.closure')" name="closure">
          <el-form :model="form" :label-width="formLabelWidth" :disabled="editor.readonly">
            <el-form-item :label="t('historicalArchive.form.closureSummary')">
              <el-input v-model="form.closureSummary" type="textarea" :rows="4" />
            </el-form-item>
            <el-form-item :label="t('historicalArchive.form.acceptanceResult')">
              <el-input v-model="form.acceptanceResult" type="textarea" :rows="3" />
            </el-form-item>
            <el-form-item :label="t('historicalArchive.form.acceptanceDate')">
              <el-date-picker v-model="form.acceptanceDate" type="date" value-format="YYYY-MM-DD" class="w-full" />
            </el-form-item>
            <el-form-item :label="t('historicalArchive.form.archiveBoxNo')">
              <el-input v-model="form.archiveBoxNo" />
            </el-form-item>
            <el-form-item :label="t('historicalArchive.form.archiveLocation')">
              <el-input v-model="form.archiveLocation" />
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane :label="t('historicalArchive.editor.tabs.attachment')" name="attachment">
          <el-form :label-width="formLabelWidth">
            <el-form-item :label="t('projectApply.form.applyAttachment.label')">
              <file-upload
                v-if="!editor.readonly"
                v-model="form.applyAttachmentOssIds"
                :upload-url="rpmOssUploadUrl"
                :data="rpmOssData"
                :limit="10"
              />
              <span v-else>{{ form.applyAttachmentOssIds || '-' }}</span>
            </el-form-item>
            <el-form-item v-if="!editor.readonly && form.projectId">
              <el-select
                v-model="parseOssId"
                :placeholder="t('historicalArchive.parse.selectAttachment')"
                clearable
                class="mr-2"
                style="width: 280px"
              >
                <el-option v-for="opt in parseAttachmentOptions" :key="String(opt.ossId)" :label="opt.label" :value="opt.ossId" />
              </el-select>
              <el-button type="primary" plain :loading="parseLoading" @click="runParse">{{ t('projectApply.form.parseFromAttachment') }}</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>

      <template #footer>
        <div class="flex justify-end gap-2">
          <el-button v-if="!editor.readonly && editor.mode === 'draft'" type="primary" :loading="saving" @click="saveDraft">
            {{ t('historicalArchive.actions.saveDraft') }}
          </el-button>
          <el-button v-if="!editor.readonly && editor.mode === 'draft'" type="success" :loading="saving" @click="saveAndConfirm">
            {{ t('historicalArchive.actions.saveAndConfirm') }}
          </el-button>
          <el-button v-if="!editor.readonly && editor.mode === 'supplement'" type="primary" :loading="saving" @click="saveSupplement">
            {{ t('historicalArchive.actions.saveSupplement') }}
          </el-button>
          <el-button v-if="!editor.readonly && editor.mode === 'supplement'" type="success" :loading="saving" @click="confirmSupplement">
            {{ t('historicalArchive.actions.confirmSupplement') }}
          </el-button>
          <el-button @click="editor.visible = false">{{ t('projectApply.dialog.cancel') }}</el-button>
        </div>
      </template>
    </el-drawer>

    <ApplyFormParsePreviewDialog
      v-model="parsePreview.visible"
      :result="parsePreview.result"
      :available-fields="parsePreview.availableFields"
      @apply="onParsePreviewApply"
    />

    <ApplyFormParseProgressDialog
      v-model="parseProgressDialog.visible"
      :task="parseProgressDialog.task"
      @cancel="onParseProgressCancel"
      @closed="parseTask.stop()"
    />
  </div>
</template>

<script setup name="RpmHistoricalArchive" lang="ts">
import {
  listHistoricalArchive,
  getHistoricalArchive,
  createHistoricalDraft,
  updateHistoricalDraft,
  confirmHistoricalArchive,
  deleteHistoricalDraft,
  openArchiveSupplement,
  saveArchiveSupplement,
  confirmArchiveSupplement
} from '@/api/rpm/project/historicalArchive';
import type { HistoricalArchiveDetailVO, HistoricalArchiveMode, HistoricalArchiveSaveForm } from '@/api/rpm/project/historicalArchive/types';
import { ProjectVO } from '@/api/rpm/project/types';
import { parseApplyFormFromAttachment, recordApplyFormParseApply, type ApplyFormParseVO } from '@/api/rpm/project/applyForm';
import { getApplyBudget, saveApplyBudget } from '@/api/rpm/project/applyBudget';
import {
  BUDGET_YUAN_PER_WAN,
  DEFAULT_APPLY_BUDGET_TEMPLATE,
  isApplyBudgetOtherFamilyCode,
  recomputeApplyBudgetParentAmountsWan,
  shouldDisplayOtherFamilyRow,
  type ApplyBudgetLine
} from '@/api/rpm/project/applyBudget/types';
import { listByIds as listOssByIds } from '@/api/system/oss';
import FileUpload from '@/components/FileUpload/index.vue';
import ProjectStatusTag from '@/views/rpm/project/components/ProjectStatusTag.vue';
import ApplyFormMembersSection from '@/views/rpm/project/components/ApplyFormMembersSection.vue';
import ApplyFormBudgetSection from '@/views/rpm/project/components/ApplyFormBudgetSection.vue';
import ApplyFormParsePreviewDialog from '@/components/rpm/ApplyFormParsePreviewDialog.vue';
import ApplyFormParseProgressDialog from '@/components/rpm/ApplyFormParseProgressDialog.vue';
import { useApplyFormParseTask } from '@/composables/rpm/useApplyFormParseTask';
import { APPLY_FORM_ASYNC_ENABLED, listActiveParseTasks, type ApplyFormParseTaskVO } from '@/api/rpm/project/applyFormParseTask';
import { buildApplyFormOcrValues, isOcrParseResult, listAvailableParseFields, shouldAutoApplyParseResult } from '@/utils/rpm/rpmApplyFormParse';
import { deptTreeSelect, listUserByDeptId } from '@/api/system/user';
import { optionSelect as deptOptionSelect } from '@/api/system/dept';
import { DeptTreeVO, DeptVO } from '@/api/system/dept/types';
import { UserVO } from '@/api/system/user/types';
import { useUserStore } from '@/store/modules/user';
import { useI18n } from 'vue-i18n';
import { useRoute } from 'vue-router';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { useProjectDeletion } from '@/composables/rpm/useProjectDeletion';
import { checkPermi } from '@/utils/permission';
import { getDeletableProjectIds } from '@/utils/rpm/projectDeletion';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();
const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });
const filterCollapsed = ref(true);
watch(
  isMobile,
  (mobile) => {
    if (mobile) filterCollapsed.value = true;
  },
  { immediate: true }
);
const editorDrawerSize = computed(() => (isMobile.value ? '100%' : '85%'));
const formLabelWidth = computed(() => (isMobile.value ? '96px' : '120px'));
const formLabelWidthWide = computed(() => (isMobile.value ? '96px' : '140px'));

const { rpm_project_category, rpm_project_status, rpm_project_entry_source } = toRefs<any>(
  proxy?.useDict('rpm_project_category', 'rpm_project_status', 'rpm_project_entry_source')
);

const dictLabel = (options: Array<{ label: string; value: string | number }> | undefined, value: string | number | undefined) => {
  if (value === undefined || value === null || value === '') return '—';
  const hit = (options || []).find((d) => String(d.value) === String(value));
  return hit?.label ?? String(value);
};

const archiveTab = ref<'draft' | 'archived'>('draft');
const loading = ref(false);
const saving = ref(false);
const dataList = ref<ProjectVO[]>([]);
const total = ref(0);
const selectedProjects = ref<ProjectVO[]>([]);
const canDeleteSelection = computed(() => getDeletableProjectIds(selectedProjects.value).length > 0);
const canConfirmDraft = computed(() => checkPermi(['rpm:projectArchive:confirm']));
const canDeleteRow = (row: ProjectVO) =>
  row.deletable === true && checkPermi([archiveTab.value === 'draft' ? 'rpm:projectArchive:remove' : 'rpm:project:remove']);
const { deleting, deleteProjects } = useProjectDeletion();
const deptOptions = ref<DeptTreeVO[]>([]);
const membershipDeptOptions = ref<DeptVO[]>([]);
const userStore = useUserStore();
const leaderOptions = ref<UserVO[]>([]);
const applyBudgetLines = ref<ApplyBudgetLine[]>([]);
const budgetSectionRef = ref<InstanceType<typeof ApplyFormBudgetSection>>();
const parseLoading = ref(false);
const parseOssId = ref<string | number>();
const parseAttachmentOptions = ref<Array<{ ossId: string | number; label: string }>>([]);
const parsePreview = reactive({
  visible: false,
  result: null as ApplyFormParseVO | null,
  availableFields: [] as string[]
});

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectName: '',
  projectNo: '',
  archiveTab: 'draft' as 'draft' | 'archived'
});

const editor = reactive({
  visible: false,
  title: '',
  activeTab: 'basic',
  mode: 'draft' as HistoricalArchiveMode,
  readonly: false
});

const initForm = (): HistoricalArchiveSaveForm => ({
  projectId: undefined,
  memberList: [],
  closureSummary: '',
  acceptanceResult: '',
  acceptanceDate: '',
  archiveBoxNo: '',
  archiveLocation: ''
});
const form = ref<HistoricalArchiveSaveForm>(initForm());
const formRef = ref<ElFormInstance>();

const rpmOssUploadUrl = computed(() => (form.value.projectId ? import.meta.env.VITE_APP_BASE_API + '/rpm/oss/upload' : ''));
const rpmOssData = computed(() => (form.value.projectId ? { projectId: form.value.projectId, category: 'APPLY_FORM', zone: 'rpm-archive' } : {}));

const rules = {
  projectName: [{ required: true, message: t('projectApply.validation.projectNameRequired'), trigger: 'blur' }],
  projectCategory: [{ required: true, message: t('projectApply.validation.projectCategoryRequired'), trigger: 'change' }],
  undertakingDeptId: [{ required: true, message: t('projectApply.validation.undertakingDeptRequired'), trigger: 'change' }],
  leaderUserId: [{ required: true, message: t('projectApply.validation.leaderRequired'), trigger: 'change' }]
};

const bodyFields = computed(() => [
  { key: 'backgroundNecessity', label: t('projectApply.form.backgroundNecessity.label') },
  { key: 'researchFoundation', label: t('projectApply.form.researchFoundation.label') },
  { key: 'progressPlan', label: t('projectApply.form.progressPlan.label') },
  { key: 'expectedTarget', label: t('projectApply.form.expectedTarget.label') },
  { key: 'researchSummary', label: t('projectApply.form.researchSummary.label') },
  { key: 'innovationPoints', label: t('projectApply.form.innovationPoints.label') },
  { key: 'technicalRoute', label: t('projectApply.form.technicalRoute.label') },
  { key: 'expectedBenefits', label: t('projectApply.form.expectedBenefits.label') }
]);

const cloneDefaultBudgetLines = (): ApplyBudgetLine[] =>
  DEFAULT_APPLY_BUDGET_TEMPLATE.map((r) => ({
    subjectCode: r.subjectCode,
    subjectName: r.subjectName,
    amountWan: r.amountWan ?? 0,
    sortOrder: r.sortOrder,
    remark: r.remark
  }));

const mergeApplyBudgetFromApi = (items: (ApplyBudgetLine & { amount?: number })[]) => {
  const byCode = new Map<string, ApplyBudgetLine & { amount?: number }>();
  for (const r of items) {
    if (r.subjectCode) byCode.set(String(r.subjectCode), r);
  }
  const fixed = DEFAULT_APPLY_BUDGET_TEMPLATE.map((t) => {
    const db = byCode.get(t.subjectCode!);
    return {
      itemId: db?.itemId,
      subjectCode: t.subjectCode,
      subjectName: t.subjectName,
      amountWan: db?.amount != null ? Math.round((Number(db.amount) / BUDGET_YUAN_PER_WAN) * 1e6) / 1e6 : (t.amountWan ?? 0),
      sortOrder: db?.sortOrder ?? t.sortOrder,
      remark: db?.remark ?? ''
    };
  });
  const others: ApplyBudgetLine[] = [];
  for (const r of items) {
    const code = r.subjectCode != null ? String(r.subjectCode) : '';
    if (!isApplyBudgetOtherFamilyCode(code)) continue;
    const amountWan = r.amount != null ? Math.round((Number(r.amount) / BUDGET_YUAN_PER_WAN) * 1e6) / 1e6 : Number(r.amountWan ?? 0);
    const row: ApplyBudgetLine = {
      itemId: r.itemId,
      subjectCode: code,
      subjectName: r.subjectName ?? '',
      amountWan,
      sortOrder: r.sortOrder,
      remark: r.remark ?? ''
    };
    if (!shouldDisplayOtherFamilyRow(row)) continue;
    others.push(row);
  }
  others.sort((a, b) => Number(a.sortOrder ?? 0) - Number(b.sortOrder ?? 0));
  const base = [...fixed, ...others];
  recomputeApplyBudgetParentAmountsWan(base);
  return base;
};

const syncBudgetTotals = () => budgetSectionRef.value?.syncTotalFromLines();

const getList = async () => {
  loading.value = true;
  try {
    queryParams.archiveTab = archiveTab.value;
    const res = await listHistoricalArchive(queryParams);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  selectedProjects.value = [];
  getList();
};

const resetQuery = () => {
  queryParams.projectName = '';
  queryParams.projectNo = '';
  handleQuery();
};

const handleSelectionChange = (selection: ProjectVO[]) => {
  selectedProjects.value = selection;
};

const loadLeaders = async (deptId?: string | number) => {
  if (!deptId) {
    leaderOptions.value = [];
    return;
  }
  const res = await listUserByDeptId(deptId);
  leaderOptions.value = res.data || [];
};

const refreshParseAttachmentOptions = async () => {
  const raw = form.value.applyAttachmentOssIds;
  if (!raw) {
    parseAttachmentOptions.value = [];
    return;
  }
  const ossIds = raw.split(',').filter(Boolean);
  const res = await listOssByIds(ossIds.join(','));
  parseAttachmentOptions.value = (res.data || []).map((o: any) => ({
    ossId: o.ossId,
    label: o.originalName || String(o.ossId)
  }));
};

const loadDetail = async (projectId: string | number) => {
  const res = await getHistoricalArchive(projectId);
  const data = res.data as HistoricalArchiveDetailVO;
  form.value = {
    ...initForm(),
    ...data,
    closureSummary: data.closure?.closureSummary ?? data.closureSummary,
    acceptanceResult: data.closure?.acceptanceResult ?? data.acceptanceResult,
    acceptanceDate: data.closure?.acceptanceDate ?? data.acceptanceDate,
    archiveBoxNo: data.closure?.archiveBoxNo ?? data.archiveBoxNo,
    archiveLocation: data.closure?.archiveLocation ?? data.archiveLocation
  };
  if (!form.value.memberList) form.value.memberList = [];
  await loadLeaders(form.value.undertakingDeptId);
  try {
    const budgetRes = await getApplyBudget(projectId);
    applyBudgetLines.value = mergeApplyBudgetFromApi(budgetRes.data?.items || []);
  } catch {
    applyBudgetLines.value = cloneDefaultBudgetLines();
  }
  nextTick(() => {
    budgetSectionRef.value?.syncMajorEnabledFromLines();
    budgetSectionRef.value?.syncTotalFromLines();
  });
  await refreshParseAttachmentOptions();
};

const openEditor = async (row: ProjectVO, mode: HistoricalArchiveMode = 'draft') => {
  editor.mode = mode;
  editor.readonly = mode === 'readonly';
  editor.activeTab = 'basic';
  editor.title =
    mode === 'supplement'
      ? t('historicalArchive.editor.titleSupplement', { name: row.projectName })
      : mode === 'readonly'
        ? t('historicalArchive.editor.titleReadonly', { name: row.projectName })
        : t('historicalArchive.editor.titleDraft', { name: row.projectName });
  if (mode === 'supplement') {
    await openArchiveSupplement(row.projectId!);
  }
  await loadDetail(row.projectId!);
  editor.visible = true;
};

const buildSavePayload = (): HistoricalArchiveSaveForm => ({ ...form.value, memberList: form.value.memberList || [] });

const persistBudget = async (projectId: string | number): Promise<boolean> => {
  syncBudgetTotals();
  if (!applyBudgetLines.value.length) return true;
  for (const r of applyBudgetLines.value) {
    if (!isApplyBudgetOtherFamilyCode(r.subjectCode)) continue;
    const name = (r.subjectName ?? '').trim();
    const amt = Number(r.amountWan ?? 0);
    if (amt > 0 && !name) {
      proxy?.$modal.msgError(t('projectApply.budget.customNameRequired'));
      return false;
    }
  }
  const payload = applyBudgetLines.value.filter((r) => {
    if (!isApplyBudgetOtherFamilyCode(r.subjectCode)) return true;
    const name = (r.subjectName ?? '').trim();
    const amt = Number(r.amountWan ?? 0);
    return name !== '' || amt !== 0;
  });
  if (payload.length) {
    await saveApplyBudget(projectId, payload);
    applyBudgetLines.value = payload;
  }
  return true;
};

const saveDraft = async (): Promise<boolean> => {
  await formRef.value?.validate();
  saving.value = true;
  try {
    for (const r of applyBudgetLines.value) {
      if (!isApplyBudgetOtherFamilyCode(r.subjectCode)) continue;
      const name = (r.subjectName ?? '').trim();
      const amt = Number(r.amountWan ?? 0);
      if (amt > 0 && !name) {
        proxy?.$modal.msgError(t('projectApply.budget.customNameRequired'));
        return false;
      }
    }
    await updateHistoricalDraft(buildSavePayload());
    const budgetOk = await persistBudget(form.value.projectId!);
    if (!budgetOk) return false;
    proxy?.$modal.msgSuccess(t('historicalArchive.msg.saveOk'));
    return true;
  } finally {
    saving.value = false;
  }
};

const saveAndConfirm = async () => {
  const ok = await saveDraft();
  if (!ok) return;
  await confirmHistoricalArchive(form.value.projectId!);
  proxy?.$modal.msgSuccess(t('historicalArchive.msg.confirmOk'));
  editor.visible = false;
  await getList();
};

const handleConfirm = async (row: ProjectVO) => {
  await proxy?.$modal.confirm(t('historicalArchive.confirmArchive'));
  await confirmHistoricalArchive(row.projectId!);
  proxy?.$modal.msgSuccess(t('historicalArchive.msg.confirmOk'));
  await getList();
};

const saveSupplement = async () => {
  saving.value = true;
  try {
    await saveArchiveSupplement(buildSavePayload());
    await persistBudget(form.value.projectId!);
    proxy?.$modal.msgSuccess(t('historicalArchive.msg.saveOk'));
  } finally {
    saving.value = false;
  }
};

const confirmSupplement = async () => {
  await saveSupplement();
  await confirmArchiveSupplement(form.value.projectId!);
  proxy?.$modal.msgSuccess(t('historicalArchive.msg.supplementConfirmOk'));
  editor.visible = false;
};

const handleCreateDraft = async () => {
  const res = await createHistoricalDraft();
  const id = res.data;
  editor.mode = 'draft';
  editor.readonly = false;
  editor.title = t('historicalArchive.editor.titleNew');
  editor.activeTab = 'basic';
  form.value = initForm();
  form.value.projectId = id;
  applyBudgetLines.value = cloneDefaultBudgetLines();
  await loadDetail(id);
  editor.visible = true;
};

const handleDelete = async (row?: ProjectVO) => {
  const rows = row ? [row] : selectedProjects.value;
  if (!rows.every(canDeleteRow)) return;
  const remove = archiveTab.value === 'draft' ? deleteHistoricalDraft : undefined;
  if (!(await deleteProjects(rows, remove))) return;
  selectedProjects.value = [];
  queryParams.pageNum = 1;
  await getList();
};

const applyParseToForm = (data: ApplyFormParseVO, options?: { selectedFields?: string[]; overwrite?: boolean }) => {
  const selected = options?.selectedFields ? new Set(options.selectedFields) : null;
  const overwrite = options?.overwrite ?? true;
  const shouldApply = (key: string) => !selected || selected.has(key);
  const assign = (key: keyof HistoricalArchiveSaveForm, val: unknown) => {
    if (!shouldApply(String(key))) return;
    if (val === undefined || val === null || val === '') return;
    if (!overwrite && (form.value as any)[key]) return;
    (form.value as any)[key] = val;
  };
  assign('projectName', data.projectName);
  assign('reportingUnit', data.reportingUnit);
  assign('applyFillDate', data.applyFillDate);
  assign('planStartDate', data.planStartDate);
  assign('planEndDate', data.planEndDate);
  assign('backgroundNecessity', data.backgroundNecessity);
  assign('researchFoundation', data.researchFoundation);
  assign('progressPlan', data.progressPlan);
  assign('expectedTarget', data.expectedTarget);
  assign('researchSummary', data.researchSummary);
  assign('innovationPoints', data.innovationPoints);
  assign('technicalRoute', data.technicalRoute);
  assign('expectedBenefits', data.expectedBenefits);
  if (shouldApply('memberList') && data.memberList?.length && (overwrite || !form.value.memberList?.length)) {
    form.value.memberList = data.memberList;
  }
  if (shouldApply('budgetLines') && data.budgetLines?.length) {
    const merged = cloneDefaultBudgetLines();
    for (const row of merged) {
      const hit = data.budgetLines.find((b) => b.subjectCode === row.subjectCode);
      if (hit?.amountWan != null) row.amountWan = Number(hit.amountWan);
    }
    applyBudgetLines.value = mergeApplyBudgetFromApi(merged.map((r) => ({ ...r, amount: Number(r.amountWan ?? 0) * BUDGET_YUAN_PER_WAN })));
    nextTick(() => {
      budgetSectionRef.value?.syncMajorEnabledFromLines();
      budgetSectionRef.value?.syncTotalFromLines();
    });
  }
  if (data.totalBudgetWan != null && shouldApply('totalBudgetWan') && (overwrite || !form.value.totalBudgetAmount)) {
    form.value.totalBudgetAmount = Number(data.totalBudgetWan) * BUDGET_YUAN_PER_WAN;
  }
  if (data.appliedBudgetWan != null && shouldApply('appliedBudgetWan') && (overwrite || !form.value.appliedBudgetAmount)) {
    form.value.appliedBudgetAmount = Number(data.appliedBudgetWan) * BUDGET_YUAN_PER_WAN;
  }
};

// ============ 异步解析（A 方案，灰度开关 APPLY_FORM_ASYNC_ENABLED） ============
const parseTask = useApplyFormParseTask();
const parseProgressDialog = reactive<{ visible: boolean; task: ApplyFormParseTaskVO | null }>({
  visible: false,
  task: null
});

const persistParseApplyAudit = (selectedFields: string[], result: ApplyFormParseVO) => {
  const projectId = form.value.projectId;
  if (!projectId || !selectedFields.length) {
    return;
  }
  void recordApplyFormParseApply({
    projectId,
    taskId: parseTask.task.value?.taskId,
    ossId: result.ossId,
    viaOcr: isOcrParseResult(result),
    selectedFields,
    ocrValues: buildApplyFormOcrValues(result, selectedFields)
  }).catch(() => {
    /* 留痕失败不阻断回填 */
  });
};

const onParsePreviewApply = (payload: { selectedFields: string[]; overwrite: boolean; result: ApplyFormParseVO }) => {
  applyParseToForm(payload.result, { selectedFields: payload.selectedFields, overwrite: payload.overwrite });
  persistParseApplyAudit(payload.selectedFields, payload.result);
  proxy?.$modal.msgSuccess(t('historicalArchive.parse.success'));
};

/**
 * 把解析结果按 historicalArchive 既有语义落地：
 * - 非 OCR（docx/文本层）：可自动应用（shouldAutoApplyParseResult）
 * - OCR 扫描件：必须打开 ApplyFormParsePreviewDialog，禁止静默全量覆盖
 * 与 index.vue 的差异：index.vue 始终打开预览对话框；这里对非 OCR 保留自动应用捷径。
 */
const applyParseResult = (data: ApplyFormParseVO) => {
  const available = listAvailableParseFields(data);
  if (!available.length) {
    proxy?.$modal.msgWarning(t('projectApply.parse.empty'));
    return;
  }
  if (shouldAutoApplyParseResult(data)) {
    applyParseToForm(data);
    persistParseApplyAudit(available, data);
    proxy?.$modal.msgSuccess(t('historicalArchive.parse.success'));
    return;
  }
  parsePreview.result = data;
  parsePreview.availableFields = available;
  parsePreview.visible = true;
};

const startAsyncParse = async (projectId: string | number, ossId: string | number) => {
  parseLoading.value = true;
  parseProgressDialog.task = null;
  parseProgressDialog.visible = true;
  await parseTask.start(projectId, ossId, {
    onProgress: (vo) => {
      parseProgressDialog.task = vo;
    },
    onSuccess: (resultVo) => {
      parseProgressDialog.visible = false;
      parseLoading.value = false;
      applyParseResult(resultVo);
    },
    onFail: (msg, code) => {
      parseProgressDialog.visible = false;
      parseLoading.value = false;
      if (code !== 'CANCELED') {
        proxy?.$modal.msgError(msg);
      } else {
        proxy?.$modal.msgInfo(msg);
      }
    }
  });
};

const onParseProgressCancel = async () => {
  await parseTask.cancel();
  parseProgressDialog.visible = false;
  parseLoading.value = false;
};

/**
 * 重新进入编辑器时按 project+oss 查活跃任务恢复进度（plan §6.4）。
 * 命中则打开进度对话框并接续轮询，避免重复提交（重复提交会被后端 409 拒绝）。
 */
const resumeActiveParseIfNeeded = async (projectId: string | number, ossId: string | number): Promise<boolean> => {
  try {
    const res = await listActiveParseTasks(projectId, ossId);
    const list = (res.data as ApplyFormParseTaskVO[]) || [];
    if (!list.length) return false;
    const active = list[0];
    parseLoading.value = true;
    parseProgressDialog.task = active;
    parseProgressDialog.visible = true;
    parseTask.resume(active.taskId, {
      onProgress: (vo) => {
        parseProgressDialog.task = vo;
      },
      onSuccess: (resultVo) => {
        parseProgressDialog.visible = false;
        parseLoading.value = false;
        applyParseResult(resultVo);
      },
      onFail: (msg, code) => {
        parseProgressDialog.visible = false;
        parseLoading.value = false;
        if (code !== 'CANCELED') proxy?.$modal.msgError(msg);
        else proxy?.$modal.msgInfo(msg);
      }
    });
    return true;
  } catch {
    return false;
  }
};

const runParse = async () => {
  if (!form.value.projectId || !parseOssId.value) return;
  const projectId = form.value.projectId;
  const ossId = parseOssId.value;
  if (APPLY_FORM_ASYNC_ENABLED) {
    const resumed = await resumeActiveParseIfNeeded(projectId, ossId);
    if (!resumed) {
      await startAsyncParse(projectId, ossId);
    }
    return;
  }
  parseLoading.value = true;
  try {
    const res = await parseApplyFormFromAttachment(projectId, ossId);
    const data = res.data as ApplyFormParseVO;
    applyParseResult(data);
  } finally {
    parseLoading.value = false;
  }
};

const onEditorClosed = () => {
  form.value = initForm();
  applyBudgetLines.value = [];
  budgetSectionRef.value = undefined;
};

const loadMembershipDepts = async () => {
  try {
    await userStore.getInfo();
  } catch {
    /* ignore */
  }
  const ids = userStore.deptIds?.length ? userStore.deptIds : userStore.deptId != null && userStore.deptId !== '' ? [userStore.deptId] : [];
  if (!ids.length) {
    membershipDeptOptions.value = [];
    return;
  }
  const res = await deptOptionSelect(ids);
  membershipDeptOptions.value = res.data || [];
};

onMounted(async () => {
  const tree = await deptTreeSelect();
  deptOptions.value = tree.data || [];
  await loadMembershipDepts();
  await getList();
  const qProjectId = route.query.projectId as string | undefined;
  const qMode = route.query.mode as HistoricalArchiveMode | undefined;
  if (qProjectId && qMode === 'supplement') {
    await openEditor({ projectId: qProjectId } as ProjectVO, 'supplement');
  }
});

watch(
  () => form.value.applyAttachmentOssIds,
  () => refreshParseAttachmentOptions()
);
</script>
