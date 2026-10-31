<template>
  <page-container :title="t('rpmApproval.pageTitle')" :subtitle="t('rpmApproval.pageSubtitle')">
    <search-panel
      v-show="showSearch"
      ref="searchPanelRef"
      :model="queryParams"
      :collapsible="false"
      :search-text="t('rpmApproval.search.search')"
      :reset-text="t('rpmApproval.search.reset')"
      @search="handleQuery"
      @reset="resetQuery"
    >
      <el-form-item :label="t('rpmApproval.search.projectName')" prop="projectName">
        <el-input v-model="queryParams.projectName" :placeholder="t('rpmApproval.search.fuzzy')" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item :label="t('rpmApproval.search.applyStatus')" prop="applyStatusEq">
        <el-select v-model="queryParams.applyStatusEq" :placeholder="t('rpmApproval.search.all')" clearable>
          <el-option v-for="d in rpm_apply_status" :key="d.value" :label="d.label" :value="d.value" />
        </el-select>
      </el-form-item>
      <el-form-item :label="t('rpmApproval.search.approveStatus')" prop="approveStatusEq">
        <el-select v-model="queryParams.approveStatusEq" :placeholder="t('rpmApproval.search.all')" clearable>
          <el-option v-for="d in approveStatusOptions" :key="d.value" :label="d.label" :value="d.value" />
        </el-select>
      </el-form-item>
    </search-panel>

    <feature-hint storage-key="rpm-approval-pageGuide" :title="t('rpmApproval.pageGuide.title')">
      <p>{{ t('rpmApproval.pageGuide.ledgerOnly') }}</p>
      <p>{{ t('rpmApproval.pageGuide.line1') }}</p>
      <p>{{ t('rpmApproval.pageGuide.line2') }}</p>
      <div class="mt-2">
        <el-link v-hasPermi="['workflow:task:list']" type="primary" :underline="false" @click="goFormalApprovalTodo">
          {{ t('rpmApproval.pageGuide.linkTodo') }}
        </el-link>
      </div>
    </feature-hint>

    <el-card shadow="never">
      <template #header>
        <action-bar>
          <span class="list-section-title">{{ t('rpmApproval.listTitle') }}</span>
          <el-button v-hasPermi="['rpm:approval:approve']" type="primary" :disabled="approvableSelections.length === 0" @click="handleBatchPass"
            >{{ t('rpmApproval.batch.pass')
            }}<span v-if="approvableSelections.length"
              >（{{ t('rpmApproval.batch.selectedPrefix') }} {{ approvableSelections.length }} {{ t('rpmApproval.batch.selectedSuffix') }}）</span
            ></el-button
          >
          <el-button v-hasPermi="['rpm:approval:approve']" :disabled="approvableSelections.length === 0" @click="handleOpenBatchReject">{{
            t('rpmApproval.batch.reject')
          }}</el-button>
          <template #right>
            <right-toolbar v-model:show-search="showSearch" @query-table="getList"></right-toolbar>
          </template>
        </action-bar>
      </template>

      <el-table v-if="!isMobile" v-loading="loading" border :data="dataList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" align="center" :selectable="canApprove" />
        <el-table-column :label="t('rpmApproval.table.projectNo')" align="center" prop="projectNo" min-width="140" show-overflow-tooltip />
        <el-table-column :label="t('rpmApproval.table.projectName')" align="center" prop="projectName" min-width="180" show-overflow-tooltip />
        <el-table-column :label="t('rpmApproval.table.applyStatus')" align="center" prop="applyStatus" width="100">
          <template #default="scope">
            <dict-tag :options="rpm_apply_status" :value="scope.row.applyStatus" />
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApproval.table.approveStatus')" align="center" prop="approveStatus" width="110">
          <template #default="scope">
            <el-tag :type="getApproveStatusTagType(scope.row.approveStatus)" effect="light">
              {{ getApproveStatusLabel(scope.row.approveStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApproval.table.flowStarted')" align="center" width="120">
          <template #default="scope">
            <el-tag v-if="isFormalFlowCenter(scope.row)" type="info" effect="plain">{{ t('rpmApproval.table.flowStartedYes') }}</el-tag>
            <el-tag v-else-if="isFormalApprovalPage(scope.row)" type="warning" effect="plain">{{ t('rpmApproval.table.flowNotStarted') }}</el-tag>
            <span v-else>{{ dash }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApproval.table.approvalChannel')" align="center" width="130" show-overflow-tooltip>
          <template #default="scope">
            <span>{{ formatFormalApprovalChannel(scope.row) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApproval.table.workflowLinked')" align="center" width="100">
          <template #default="scope">
            <el-tag v-if="scope.row.applyStatus === '2'" :type="scope.row.formalWorkflowLinked ? 'success' : 'warning'" effect="plain" size="small">
              {{ formatFormalWorkflowLinked(scope.row) }}
            </el-tag>
            <span v-else>{{ dash }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApproval.table.leader')" align="center" prop="leaderNickName" width="100" />
        <el-table-column
          :label="t('rpmApproval.table.undertakingDept')"
          align="center"
          prop="undertakingDeptName"
          width="130"
          show-overflow-tooltip
        />
        <el-table-column :label="t('rpmApproval.table.submitTime')" align="center" prop="formalApplyTime" width="170" />
        <el-table-column :label="t('rpmApproval.table.approvalTime')" align="center" prop="approvalTime" width="170" />
        <el-table-column :label="t('rpmApproval.table.actions')" align="center" min-width="240">
          <template #default="scope">
            <el-button v-if="isFormalFlowCenter(scope.row)" link type="primary" @click="handleGoTodo(scope.row)">{{
              t('rpmApproval.table.gotoTodo')
            }}</el-button>
            <el-button v-hasPermi="['rpm:approval:query']" link type="primary" @click="handleOpenDetail(scope.row)">{{
              t('rpmApproval.table.detail')
            }}</el-button>
            <el-button v-hasPermi="['rpm:approval:query']" link type="primary" @click="handleOpenHistory(scope.row)">{{
              t('rpmApproval.table.history')
            }}</el-button>
            <el-button v-if="canApprove(scope.row)" v-hasPermi="['rpm:approval:approve']" link type="primary" @click="handleOpenApprove(scope.row)">
              {{ t('rpmApproval.table.approve') }}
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
          :more-visible="isFormalFlowCenter(row) || canApprove(row)"
          :fields="[
            { label: t('rpmApproval.table.leader'), value: row.leaderNickName },
            { label: t('rpmApproval.table.undertakingDept'), value: row.undertakingDeptName },
            { label: t('rpmApproval.table.submitTime'), value: row.formalApplyTime },
            { label: t('rpmApproval.table.approvalChannel'), value: formatFormalApprovalChannel(row) }
          ]"
        >
          <template #status>
            <el-tag :type="getApproveStatusTagType(row.approveStatus)" effect="light" size="small">
              {{ getApproveStatusLabel(row.approveStatus) }}
            </el-tag>
          </template>
          <template #actions>
            <el-button v-hasPermi="['rpm:approval:query']" link type="primary" size="small" @click="handleOpenDetail(row)">
              {{ t('rpmApproval.table.detail') }}
            </el-button>
            <el-button v-hasPermi="['rpm:approval:query']" link type="info" size="small" @click="handleOpenHistory(row)">
              {{ t('rpmApproval.table.history') }}
            </el-button>
          </template>
          <template #more>
            <el-dropdown-item v-if="isFormalFlowCenter(row)" @click="handleGoTodo(row)">
              {{ t('rpmApproval.table.gotoTodo') }}
            </el-dropdown-item>
            <el-dropdown-item v-if="canApprove(row)" v-hasPermi="['rpm:approval:approve']" @click="handleOpenApprove(row)">
              {{ t('rpmApproval.table.approve') }}
            </el-dropdown-item>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !dataList.length" :description="$t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-drawer v-model="detailVisible" :title="t('rpmApproval.drawer.detailTitle')" size="50%" destroy-on-close>
      <el-alert
        v-if="detailData && isFormalFlowCenter(detailData) && !isSuperAdmin"
        type="warning"
        show-icon
        :closable="false"
        class="mb-3"
        :title="t('rpmApproval.alerts.gotoTodo')"
      />
      <el-alert
        v-if="detailData && isFormalFlowCenter(detailData) && isSuperAdmin"
        type="info"
        show-icon
        :closable="false"
        class="mb-3"
        :title="t('rpmApproval.alerts.adminFallback')"
      />
      <el-alert
        v-if="detailData && isFormalApprovalPage(detailData)"
        type="success"
        show-icon
        :closable="false"
        class="mb-3"
        :title="t('rpmApproval.alerts.manualFormalNoFlow')"
      />
      <el-descriptions v-if="detailData" :column="2" border>
        <el-descriptions-item :label="t('rpmApproval.detail.projectNo')">{{ detailData.projectNo || dash }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.projectName')">{{ detailData.projectName || dash }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.applyStatus')">
          <dict-tag :options="rpm_apply_status" :value="detailData.applyStatus" />
        </el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.projectStatus')">{{ detailData.projectStatus || dash }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.approveStatus')">{{
          getApproveStatusLabel(detailData.approveStatus)
        }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.flowInstanceId')">{{ detailData.flowInstanceId || dash }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.formalFlowCode')">{{ t('rpmApproval.formalFlowCodeValue') }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.formalApprovalChannel')">{{
          formatFormalApprovalChannel(detailData)
        }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.formalWorkflowLinked')">{{
          formatFormalWorkflowLinked(detailData)
        }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.leader')">{{ detailData.leaderNickName || dash }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmApproval.detail.undertakingDept')">{{ detailData.undertakingDeptName || dash }}</el-descriptions-item>
        <el-descriptions-item :span="2" :label="t('rpmApproval.detail.opinion')">{{ detailData.approvalOpinion || dash }}</el-descriptions-item>
        <el-descriptions-item :span="2" :label="t('rpmApproval.detail.unitOpinion')">{{ detailData.unitOpinion || dash }}</el-descriptions-item>
        <el-descriptions-item :span="2" :label="t('rpmApproval.detail.committeeOpinion')">{{
          detailData.committeeOpinion || dash
        }}</el-descriptions-item>
        <el-descriptions-item :span="2" :label="t('rpmApproval.detail.committeeDirectorOpinion')">{{
          detailData.committeeDirectorOpinion || dash
        }}</el-descriptions-item>
        <el-descriptions-item :span="2" :label="t('rpmApproval.detail.remark')">{{ detailData.remark || dash }}</el-descriptions-item>
      </el-descriptions>
    </el-drawer>

    <el-dialog v-model="approveDialog.visible" :title="approveDialogTitle" width="760px" append-to-body destroy-on-close>
      <el-form ref="approveFormRef" :model="approveForm" :rules="approveRules" :label-width="approveFormLabelWidth">
        <el-form-item :label="t('rpmApproval.form.approveResult')" prop="approveResult">
          <el-radio-group v-model="approveForm.approveResult" @change="approveFormRef?.clearValidate('remark')">
            <el-radio label="PASS">{{ t('rpmApproval.form.pass') }}</el-radio>
            <el-radio label="REJECT">{{ t('rpmApproval.form.reject') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item :label="t('rpmApproval.form.unitOpinion')" prop="unitOpinion">
          <el-input v-model="approveForm.unitOpinion" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('rpmApproval.form.committeeOpinion')" prop="committeeOpinion">
          <el-input v-model="approveForm.committeeOpinion" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('rpmApproval.form.committeeDirectorOpinion')" prop="committeeDirectorOpinion">
          <el-input v-model="approveForm.committeeDirectorOpinion" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item :label="t('rpmApproval.form.generalRemark')" prop="remark">
          <el-input
            v-model="approveForm.remark"
            type="textarea"
            :rows="3"
            maxlength="1000"
            show-word-limit
            :placeholder="approveForm.approveResult === 'REJECT' ? t('rpmApproval.validation.rejectRemarkRequired') : ''"
          />
        </el-form-item>
        <ProjectCorrectionEditor v-if="approveForm.approveResult === 'REJECT'" ref="correctionEditorRef" v-model="correctionItems" />
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :loading="buttonLoading" type="primary" @click="submitApprove">{{ t('rpmApproval.form.confirm') }}</el-button>
          <el-button @click="approveDialog.visible = false">{{ t('rpmApproval.form.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="batchRejectVisible" :title="t('rpmApproval.batch.rejectTitle')" width="560px" append-to-body destroy-on-close>
      <el-alert
        type="warning"
        show-icon
        :closable="false"
        class="mb-3"
        :title="t('rpmApproval.batch.selectedPrefix') + ' ' + approvableSelections.length + ' ' + t('rpmApproval.batch.selectedSuffix')"
      />
      <el-form label-width="100px">
        <el-form-item :label="t('rpmApproval.batch.rejectReasonLabel')" required>
          <el-input
            v-model="batchRejectRemark"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            :placeholder="t('rpmApproval.batch.rejectReasonPlaceholder')"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button :loading="batchLoading" type="danger" @click="submitBatchReject">{{ t('rpmApproval.form.confirm') }}</el-button>
          <el-button @click="batchRejectVisible = false">{{ t('rpmApproval.form.cancel') }}</el-button>
        </div>
      </template>
    </el-dialog>

    <el-drawer v-model="historyVisible" :title="t('rpmApproval.drawer.historyTitle')" size="55%" destroy-on-close>
      <ProjectCorrectionHistory :project-id="historyProjectId" :can-locate="false" class="mb-4" />
      <el-table v-loading="historyLoading" border :data="historyList" max-height="520">
        <el-table-column :label="t('rpmApproval.table.historyTime')" prop="approvalTime" width="170" />
        <el-table-column :label="t('rpmApproval.table.historyStage')" prop="approvalStage" width="120">
          <template #default="scope">
            {{ formatApprovalStage(scope.row.approvalStage) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApproval.table.historyResult')" prop="approvalResult" width="90">
          <template #default="scope">
            {{ formatApprovalResult(scope.row.approvalResult) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmApproval.table.historyOperator')" prop="approverNickName" width="100" />
        <el-table-column :label="t('rpmApproval.table.historyOpinion')" prop="approvalOpinion" min-width="200" show-overflow-tooltip />
      </el-table>
    </el-drawer>
  </page-container>
</template>

<script setup name="RpmApprovalManage" lang="ts">
import { useI18n } from 'vue-i18n';
import { batchSubmitApproval, getApprovalManageDetail, listApprovalHistory, listApprovalManage, submitApproval } from '@/api/rpm/approval/manage';
import ProjectCorrectionEditor from '@/components/rpm/ProjectCorrectionEditor.vue';
import ProjectCorrectionHistory from '@/components/rpm/ProjectCorrectionHistory.vue';
import type { ProjectCorrectionItem } from '@/api/rpm/project/correction';
import type { ApprovalForm, ApprovalManageQuery, ApprovalManageVO, ProjectApprovalHistoryVO } from '@/api/rpm/approval/manage/types';
import { useUserStore } from '@/store/modules/user';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';

/** 与后端立项工作流编码一致（审批管理列表 VO 未单独下发 flowCode） */
const FORMAL_PROJECT_APPROVAL_FLOW_CODE = 'rpm_project_approval';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t, locale } = useI18n();
const { rpm_apply_status } = toRefs<any>(proxy?.useDict('rpm_apply_status') ?? { rpm_apply_status: [] });
const router = useRouter();
const { isMobile, showSearch } = useMobileListView();

const approveFormLabelWidth = computed(() => (isMobile.value ? '100px' : '220px'));

const dash = computed(() => t('rpmApproval.dash'));

const loading = ref(false);
const buttonLoading = ref(false);
const total = ref(0);
const dataList = ref<ApprovalManageVO[]>([]);
const detailVisible = ref(false);
const detailData = ref<ApprovalManageVO>();
const historyVisible = ref(false);
const historyLoading = ref(false);
const historyList = ref<ProjectApprovalHistoryVO[]>([]);

const isSuperAdmin = computed(() => (useUserStore().roles || []).includes('admin'));
const searchPanelRef = ref<{ resetFields: () => void }>();
const approveFormRef = ref<ElFormInstance>();

const approveStatusOptions = computed(() => [
  { label: t('rpmApproval.approveStatus.pending'), value: 'PENDING' },
  { label: t('rpmApproval.approveStatus.approved'), value: 'APPROVED' },
  { label: t('rpmApproval.approveStatus.rejected'), value: 'REJECTED' }
]);

const approveDialog = reactive<DialogOption>({
  visible: false,
  title: ''
});

const approveDialogTitle = computed(() => {
  locale.value;
  return approveDialog.title || t('rpmApproval.dialog.approveTitle');
});

const initApprovalForm: ApprovalForm = {
  projectId: undefined,
  approveResult: 'PASS',
  unitOpinion: undefined,
  committeeOpinion: undefined,
  committeeDirectorOpinion: undefined,
  remark: undefined
};

const approveForm = ref<ApprovalForm>({ ...initApprovalForm });
const correctionItems = ref<ProjectCorrectionItem[]>([]);
const correctionEditorRef = ref<InstanceType<typeof ProjectCorrectionEditor>>();
const historyProjectId = ref<string | number>();

const approveRules = computed(() => ({
  approveResult: [{ required: true, message: t('rpmApproval.validation.approveResultRequired'), trigger: 'change' }],
  remark:
    approveForm.value.approveResult === 'REJECT'
      ? [{ required: true, message: t('rpmApproval.validation.rejectRemarkRequired'), trigger: 'blur' }]
      : []
}));

// 批量审批（仅可审批行可选；逐条容错由后端保证）
const selectedRows = ref<ApprovalManageVO[]>([]);
const approvableSelections = computed(() => selectedRows.value.filter((row) => canApprove(row)));
const batchRejectVisible = ref(false);
const batchRejectRemark = ref('');
const batchLoading = ref(false);

const handleSelectionChange = (rows: ApprovalManageVO[]) => {
  selectedRows.value = rows;
};

const runBatchApprove = async (approveResult: 'PASS' | 'REJECT', remark?: string) => {
  batchLoading.value = true;
  try {
    const res = await batchSubmitApproval({
      projectIds: approvableSelections.value.map((row) => row.projectId as string | number),
      approveResult,
      remark
    });
    const data = res.data;
    if (data && data.failCount > 0) {
      const detail = data.failures.map((f) => `${f.id}: ${f.reason}`).join('\n');
      proxy?.$modal.msgWarning(
        `${t('rpmApproval.batch.resultSummary', { ok: data.successCount, fail: data.failCount })}\n${t('rpmApproval.batch.failDetail')}:\n${detail}`
      );
    } else {
      proxy?.$modal.msgSuccess(t('rpmApproval.batch.resultSummary', { ok: data?.successCount ?? 0, fail: 0 }));
    }
    batchRejectVisible.value = false;
    batchRejectRemark.value = '';
    await getList();
  } finally {
    batchLoading.value = false;
  }
};

const handleBatchPass = () => {
  proxy?.$modal
    .confirm(t('rpmApproval.batch.confirmPass', { n: approvableSelections.value.length }))
    .then(() => runBatchApprove('PASS'))
    .catch(() => {});
};

const handleOpenBatchReject = () => {
  batchRejectRemark.value = '';
  batchRejectVisible.value = true;
};

const submitBatchReject = () => {
  const remark = batchRejectRemark.value.trim();
  if (!remark) {
    proxy?.$modal.msgWarning(t('rpmApproval.validation.rejectRemarkRequired'));
    return;
  }
  runBatchApprove('REJECT', remark);
};

const getDefaultApplyStatusByRole = (): string | undefined => {
  const roles = useUserStore().roles || [];
  if (roles.includes('rpm_admin')) return '2';
  if (roles.includes('rpm_manager')) return '1';
  return undefined;
};

const queryParams = reactive<ApprovalManageQuery>({
  pageNum: 1,
  pageSize: 10,
  projectName: undefined,
  applyStatusEq: getDefaultApplyStatusByRole(),
  approveStatusEq: undefined
});

const getApproveStatusLabel = (status?: string) => {
  locale.value;
  if (status === 'APPROVED') return t('rpmApproval.approveStatus.approved');
  if (status === 'REJECTED') return t('rpmApproval.approveStatus.rejected');
  return t('rpmApproval.approveStatus.pending');
};

const getApproveStatusTagType = (status?: string) => {
  if (status === 'APPROVED') return 'success';
  if (status === 'REJECTED') return 'danger';
  return 'warning';
};

/** 与后端 formalApprovalChannel 对齐；旧接口无该字段时回退到 flowInstanceId */
const isFormalFlowCenter = (row: ApprovalManageVO) =>
  row.formalApprovalChannel === 'FLOW_CENTER' ||
  (row.formalApprovalChannel == null && row.applyStatus === '2' && row.flowInstanceId != null && row.flowInstanceId !== '');

const isFormalApprovalPage = (row: ApprovalManageVO) =>
  row.formalApprovalChannel === 'APPROVAL_PAGE' ||
  (row.formalApprovalChannel == null && row.applyStatus === '2' && (row.flowInstanceId == null || row.flowInstanceId === ''));

const formatFormalApprovalChannel = (row: ApprovalManageVO) => {
  locale.value;
  if (row.applyStatus !== '2') return dash.value;
  const ch = row.formalApprovalChannel;
  if (ch === 'FLOW_CENTER' || isFormalFlowCenter(row)) return t('rpmApproval.channel.flowCenter');
  if (ch === 'APPROVAL_PAGE' || isFormalApprovalPage(row)) return t('rpmApproval.channel.approvalPage');
  if (ch === 'NA') return t('rpmApproval.channel.na');
  return dash.value;
};

const formatFormalWorkflowLinked = (row: ApprovalManageVO) => {
  locale.value;
  if (row.applyStatus !== '2') return dash.value;
  if (row.formalWorkflowLinked === true || isFormalFlowCenter(row)) return t('rpmApproval.formalLinked.yes');
  if (row.formalWorkflowLinked === false || isFormalApprovalPage(row)) return t('rpmApproval.formalLinked.no');
  return dash.value;
};

const canApprove = (row: ApprovalManageVO) => {
  if (row.approveStatus === 'APPROVED' || row.approveStatus === 'REJECTED') return false;
  if (isFormalFlowCenter(row) && !isSuperAdmin.value) return false;
  return true;
};

const formatApprovalStage = (stage?: string) => {
  locale.value;
  if (stage === 'PRE_APPLY') return t('rpmApproval.stage.preApply');
  if (stage === 'FORMAL_APPLY') return t('rpmApproval.stage.formalApply');
  return stage || dash.value;
};

const formatApprovalResult = (r?: string) => {
  locale.value;
  if (r === '1') return t('rpmApproval.result.pass');
  if (r === '2') return t('rpmApproval.result.reject');
  if (r === '0') return t('rpmApproval.result.pending');
  return r || dash.value;
};

const getList = async () => {
  loading.value = true;
  try {
    const res = await listApprovalManage(queryParams);
    dataList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetQuery = () => {
  searchPanelRef.value?.resetFields();
  queryParams.applyStatusEq = getDefaultApplyStatusByRole();
  handleQuery();
};

const handleOpenDetail = async (row: ApprovalManageVO) => {
  const res = await getApprovalManageDetail(row.projectId as string | number);
  detailData.value = res.data;
  detailVisible.value = true;
};

const handleOpenHistory = async (row: ApprovalManageVO) => {
  historyProjectId.value = row.projectId;
  historyVisible.value = true;
  historyLoading.value = true;
  historyList.value = [];
  try {
    const res = await listApprovalHistory(row.projectId as string | number);
    historyList.value = res.data || [];
  } finally {
    historyLoading.value = false;
  }
};

const handleOpenApprove = (row: ApprovalManageVO) => {
  correctionItems.value = [];
  approveForm.value = {
    ...initApprovalForm,
    projectId: row.projectId
  };
  approveDialog.visible = true;
  approveDialog.title = t('rpmApproval.dialog.approveTitleWithProject', { name: row.projectName || dash.value });
};

const goFormalApprovalTodo = () => {
  router.push({
    path: '/task/taskWaiting',
    query: {
      flowCode: FORMAL_PROJECT_APPROVAL_FLOW_CODE
    }
  });
};

const handleGoTodo = (_row: ApprovalManageVO) => {
  goFormalApprovalTodo();
};

const submitApprove = () => {
  approveFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    if (approveForm.value.approveResult === 'REJECT' && !correctionEditorRef.value?.validate()) return;
    buttonLoading.value = true;
    try {
      await submitApproval({ ...approveForm.value, correctionItems: approveForm.value.approveResult === 'REJECT' ? correctionItems.value : [] });
      proxy?.$modal.msgSuccess(t('rpmApproval.msg.submitSuccess'));
      approveDialog.visible = false;
      await getList();
    } finally {
      buttonLoading.value = false;
    }
  });
};

onMounted(() => {
  getList();
});
</script>
