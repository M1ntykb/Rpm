<template>
  <div class="page-container">
    <el-card shadow="hover">
      <template #header>
        <div class="flex flex-wrap items-center gap-3">
          <span>{{ pageTitle }}</span>
          <el-select
            v-model="queryParams.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.filterProjectOptional')"
            style="width: 360px"
            @change="handleProjectChange"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </div>
      </template>

      <feature-hint v-if="!queryParams.projectId" storage-key="rpm-changeRequest-portfolio" :title="t('rpmChangeRequest.portfolioOverviewHint')" />
      <feature-hint storage-key="rpm-changeRequest" :title="pageAlert" />

      <div v-if="!queryParams.projectId" class="mb-3 flex flex-wrap gap-2">
        <el-button v-hasPermi="['rpm:project:list']" type="primary" plain @click="goProjectManage">{{ t('rpmChangeRequest.goProjectManage') }}</el-button>
        <el-button v-hasPermi="['rpm:processRecord:query']" type="primary" plain @click="goProcessTrace">{{ t('rpmChangeRequest.goProcessTrace') }}</el-button>
      </div>

      <el-row :gutter="10" class="mb8">
        <el-col :span="1.5">
          <el-button v-hasPermi="['rpm:changeReq:add']" type="primary" plain icon="Plus" @click="openSubmit">{{
            t('rpmChangeRequest.submitApply')
          }}</el-button>
        </el-col>
      </el-row>

      <el-table v-if="!isMobile" v-loading="loading" border :data="displayList">
        <el-table-column :label="t('projectManage.tableColumns.projectNo')" prop="projectNo" min-width="120" show-overflow-tooltip />
        <el-table-column :label="t('projectManage.tableColumns.projectName')" prop="projectName" min-width="160" show-overflow-tooltip />
        <el-table-column :label="t('rpmChangeRequest.changeTitle')" prop="changeTitle" min-width="220" show-overflow-tooltip />
        <el-table-column :label="t('rpmChangeRequest.changedFields')" min-width="180" show-overflow-tooltip>
          <template #default="scope">
            {{ changedFieldSummary(scope.row) }}
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmChangeRequest.applyReason')" prop="changeContent" min-width="180" show-overflow-tooltip />
        <el-table-column :label="t('rpmChangeRequest.requestStatus')" prop="changeStatus" width="110">
          <template #default="scope">
            <el-tag v-if="scope.row.changeStatus === 'APPROVING'" type="warning">{{ t('rpmChangeRequest.statusApproving') }}</el-tag>
            <el-tag v-else-if="scope.row.changeStatus === 'APPROVED'" type="success">{{ t('rpmChangeRequest.statusApproved') }}</el-tag>
            <el-tag v-else-if="scope.row.changeStatus === 'REJECTED'" type="danger">{{ t('rpmChangeRequest.statusRejected') }}</el-tag>
            <span v-else>{{ scope.row.changeStatus }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('rpmChangeRequest.submitTime')" prop="applyTime" width="170" />
        <el-table-column :label="t('workflowTaskWait.actions')" width="200" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['rpm:changeReq:query']" link type="primary" @click="openDetail(scope.row)">{{
              t('rpmApproval.table.detail')
            }}</el-button>
            <el-button
              v-if="scope.row.changeStatus === 'APPROVING'"
              v-hasPermi="['rpm:changeReq:approve']"
              link
              type="primary"
              @click="openApprove(scope.row)"
              >{{ t('workflowTaskWait.approve') }}</el-button
            >
          </template>
        </el-table-column>
      </el-table>

      <div v-else v-loading="loading" class="mobile-card-list">
        <MobileDataCard
          v-for="row in displayList"
          :key="row.changeId"
          :title="row.changeTitle || row.projectName"
          :subtitle="row.projectNo"
          :fields="[
            { label: t('projectManage.tableColumns.projectName'), value: row.projectName },
            { label: t('rpmChangeRequest.changedFields'), value: changedFieldSummary(row) },
            { label: t('rpmChangeRequest.applyReason'), value: row.changeContent },
            { label: t('rpmChangeRequest.submitTime'), value: row.applyTime }
          ]"
        >
          <template #status>
            <el-tag v-if="row.changeStatus === 'APPROVING'" type="warning" size="small">{{ t('rpmChangeRequest.statusApproving') }}</el-tag>
            <el-tag v-else-if="row.changeStatus === 'APPROVED'" type="success" size="small">{{ t('rpmChangeRequest.statusApproved') }}</el-tag>
            <el-tag v-else-if="row.changeStatus === 'REJECTED'" type="danger" size="small">{{ t('rpmChangeRequest.statusRejected') }}</el-tag>
            <span v-else>{{ row.changeStatus }}</span>
          </template>
          <template #actions>
            <el-button v-hasPermi="['rpm:changeReq:query']" link type="primary" size="small" @click="openDetail(row)">
              {{ t('rpmApproval.table.detail') }}
            </el-button>
            <el-button
              v-if="row.changeStatus === 'APPROVING'"
              v-hasPermi="['rpm:changeReq:approve']"
              link
              type="primary"
              size="small"
              @click="openApprove(row)"
            >
              {{ t('workflowTaskWait.approve') }}
            </el-button>
          </template>
        </MobileDataCard>
        <el-empty v-if="!loading && !displayList.length" :description="$t('common.empty')" />
      </div>

      <pagination v-show="total > 0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" @pagination="getList" />
    </el-card>

    <el-dialog v-model="submitDialog.visible" :title="t('rpmChangeRequest.submitDialogTitle')" width="680px" append-to-body destroy-on-close>
      <el-form ref="submitRef" :model="submitForm" :rules="submitRules" label-width="130px">
        <el-form-item v-if="!queryParams.projectId" :label="t('rpmCommon.ownerProject')" prop="projectId">
          <el-select
            v-model="submitForm.projectId"
            filterable
            clearable
            :placeholder="t('rpmCommon.validationProjectRequired')"
            style="width: 100%"
          >
            <el-option v-for="opt in projectOptions" :key="opt.value" :label="opt.label" :value="opt.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('rpmChangeRequest.applyReason')" prop="changeContent">
          <el-input v-model="submitForm.changeContent" type="textarea" :rows="3" maxlength="2000" show-word-limit />
        </el-form-item>
        <el-form-item v-if="!memberFocus" :label="t('rpmChangeRequest.changeScope')" prop="changeScopes">
          <el-checkbox-group v-model="changeScopes">
            <el-checkbox value="leader">{{ t('rpmChangeRequest.scopeLeader') }}</el-checkbox>
            <el-checkbox value="dept">{{ t('rpmChangeRequest.scopeDept') }}</el-checkbox>
            <el-checkbox value="planEnd">{{ t('rpmChangeRequest.scopePlanEnd') }}</el-checkbox>
            <el-checkbox value="progress">{{ t('rpmChangeRequest.scopeProgress') }}</el-checkbox>
            <el-checkbox value="members">{{ t('rpmChangeRequest.scopeMembers') }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item v-if="!memberFocus && changeScopes.includes('leader')" :label="t('rpmChangeRequest.targetLeaderUserId')">
          <div class="w-full">
            <el-select
              v-model="submitForm.targetLeaderUserId"
              clearable
              filterable
              :placeholder="t('projectApply.form.leaderUserId.placeholder')"
              style="width: 100%"
              @change="handleLeaderChange"
            >
              <el-option v-for="u in leaderOptions" :key="u.userId" :label="u.nickName" :value="u.userId" />
            </el-select>
            <div class="mt-1 flex items-center gap-2">
              <el-button link type="primary" @click="openLeaderUserSelect">{{ t('rpmChangeRequest.selectLeaderBtn') }}</el-button>
              <span v-if="selectedLeaderName" class="text-xs text-gray-500">{{ selectedLeaderName }}</span>
            </div>
          </div>
        </el-form-item>
        <el-form-item v-if="!memberFocus && changeScopes.includes('dept')" :label="t('rpmChangeRequest.targetUndertakingDeptId')">
          <div class="w-full">
            <el-select
              v-model="submitForm.targetUndertakingDeptId"
              clearable
              filterable
              :placeholder="t('projectApply.form.undertakingDept.placeholder')"
              style="width: 100%"
              @change="handleTargetDeptChange"
            >
              <el-option
                v-for="d in membershipDeptOptions"
                :key="d.deptId"
                :label="d.deptName"
                :value="d.deptId"
              />
            </el-select>
            <div v-if="recentDeptItems.length" class="mt-1 flex flex-wrap items-center gap-2">
              <span class="text-xs text-gray-500">{{ t('rpmChangeRequest.recentDepts') }}</span>
              <el-button v-for="dept in recentDeptItems" :key="String(dept.id)" link type="primary" @click="pickRecentDept(dept)">
                {{ dept.label }}
              </el-button>
            </div>
          </div>
        </el-form-item>
        <el-form-item v-if="!memberFocus && changeScopes.includes('planEnd')" :label="t('rpmChangeRequest.targetPlanEndDate')">
          <el-date-picker v-model="submitForm.targetPlanEndDate" type="date" value-format="YYYY-MM-DD" style="width: 220px" />
        </el-form-item>
        <el-form-item v-if="!memberFocus" :label="t('rpmChangeRequest.targetTotalBudgetAmount')">
          <el-alert type="info" :closable="false" show-icon :title="t('rpmChangeRequest.budgetUseVersionFlowHint')" />
        </el-form-item>
        <el-form-item v-if="!memberFocus && changeScopes.includes('progress')" :label="t('rpmChangeRequest.targetProgressPlan')">
          <el-input v-model="submitForm.targetProgressPlan" type="textarea" :rows="3" maxlength="4000" show-word-limit />
        </el-form-item>
        <el-form-item v-if="memberFocus || changeScopes.includes('members')" :label="t('rpmChangeRequest.targetMemberList')">
          <ApplyFormMembersSection
            v-model:member-list="submitMemberList"
            :dept-options="deptOptions"
            :default-dept-id="submitForm.targetUndertakingDeptId || currentUndertakingDeptId"
          />
          <div class="text-xs text-gray-500 mt-1">{{ t('rpmChangeRequest.targetMemberListHint') }}</div>
        </el-form-item>
        <el-form-item v-if="showOverdueFields" :label="t('rpmChangeRequest.isOverdueExtension')">
          <el-checkbox v-model="submitForm.isOverdueExtension">{{ t('rpmChangeRequest.isOverdueExtensionLabel') }}</el-checkbox>
        </el-form-item>
        <el-form-item v-if="showOverdueFields && submitForm.isOverdueExtension" :label="t('rpmChangeRequest.overdueReason')" prop="overdueReason">
          <el-input v-model="submitForm.overdueReason" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button :loading="submitLoading" type="primary" @click="doSubmit">{{ t('workflowTaskWait.submit') }}</el-button>
        <el-button @click="submitDialog.visible = false">{{ t('workflowProcessDefinition.dialogCancel') }}</el-button>
      </template>
    </el-dialog>

    <rpm-approve-dialog
      v-model="approveDialog.visible"
      :title="t('rpmChangeRequest.approveDialogTitle')"
      v-model:approved="approveForm.approved"
      v-model:remark="approveForm.approveRemark"
      :loading="approveLoading"
      @confirm="doApprove"
    />

    <el-dialog v-model="detailDialog.visible" :title="t('rpmChangeRequest.detailDialogTitle')" width="760px" append-to-body destroy-on-close>
      <el-descriptions v-if="detailRow" :column="1" border size="small">
        <el-descriptions-item :label="t('rpmChangeRequest.changeTitle')">{{
          detailRow.changeTitle || t('rpmWorkflowHandle.empty')
        }}</el-descriptions-item>
        <el-descriptions-item :label="t('rpmChangeRequest.applyReason')">{{
          detailRow.changeContent || t('rpmWorkflowHandle.empty')
        }}</el-descriptions-item>
        <el-descriptions-item v-if="detailDiffRows.length" :label="t('rpmWorkflowHandle.sections.changeDiffTitle')">
          <el-table :data="detailDiffRows" border size="small">
            <el-table-column :label="t('rpmWorkflowHandle.labels.diffField')" prop="field" min-width="180" show-overflow-tooltip />
            <el-table-column :label="t('rpmWorkflowHandle.labels.diffBefore')" prop="before" min-width="160" show-overflow-tooltip />
            <el-table-column :label="t('rpmWorkflowHandle.labels.diffAfter')" prop="after" min-width="160" show-overflow-tooltip />
          </el-table>
        </el-descriptions-item>
        <el-descriptions-item :label="t('rpmChangeRequest.beforeSnapshot')">
          <pre class="snapshot-pre">{{ detailRow.beforeSnapshot || t('rpmWorkflowHandle.empty') }}</pre>
        </el-descriptions-item>
        <el-descriptions-item :label="t('rpmChangeRequest.afterSnapshot')">
          <pre class="snapshot-pre">{{ detailRow.afterSnapshot || t('rpmWorkflowHandle.empty') }}</pre>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button @click="detailDialog.visible = false">{{ t('rpmChangeRequest.close') }}</el-button>
      </template>
    </el-dialog>

    <UserSelect ref="leaderUserSelectRef" :multiple="false" :data="submitForm.targetLeaderUserId" @confirm-call-back="handleLeaderPicked" />
  </div>
</template>

<script setup name="RpmProjectChangeRequest" lang="ts">
import { useI18n } from 'vue-i18n';
import { listProject } from '@/api/rpm/project';
import { RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL } from '@/api/rpm/project/projectStatusFilters';
import { ProjectQuery, ProjectVO } from '@/api/rpm/project/types';
import { deptTreeSelect, listUserByDeptId } from '@/api/system/user';
import { optionSelect as deptOptionSelect } from '@/api/system/dept';
import type { DeptTreeVO, DeptVO } from '@/api/system/dept/types';
import type { UserVO } from '@/api/system/user/types';
import { useUserStore } from '@/store/modules/user';
import UserSelect from '@/components/UserSelect/index.vue';
import {
  approveProjectChangeRequest,
  getProjectChangeRequest,
  listProjectChangeRequest,
  ProjectChangeApproveForm,
  ProjectChangeRequestForm,
  ProjectChangeRequestVO,
  ProjectMemberRow,
  submitProjectChangeRequest
} from '@/api/rpm/project/changeRequest';
import ApplyFormMembersSection from '@/views/rpm/project/components/ApplyFormMembersSection.vue';
import RpmApproveDialog from '@/views/rpm/project/components/RpmApproveDialog.vue';
import { getProject } from '@/api/rpm/project';
import MobileDataCard from '@/components/Page/MobileDataCard.vue';
import { useMobileListView } from '@/composables/useMobileListView';
import { applyRouteProjectIdToQuery } from '@/utils/rpm/resolveRouteQueryId';

const props = withDefaults(
  defineProps<{
    memberFocus?: boolean;
  }>(),
  { memberFocus: false }
);

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const { t } = useI18n();
const route = useRoute();
const router = useRouter();

const { isMobile } = useMobileListView({ collapseSearchOnMobile: false });

const memberFocus = computed(
  () => props.memberFocus || route.path.includes('memberChange') || route.query.memberFocus === '1'
);

const pageTitle = computed(() =>
  memberFocus.value ? t('rpmMemberChange.title') : t('rpmChangeRequest.title')
);

const pageAlert = computed(() =>
  memberFocus.value ? t('rpmMemberChange.alert') : t('rpmChangeRequest.alert')
);

const isMemberChangeRow = (row: ProjectChangeRequestVO) => {
  const diffs = row.snapshotDiffs || [];
  if (diffs.some((d) => (d.fieldKey || '').toLowerCase().includes('member'))) {
    return true;
  }
  const title = row.changeTitle || '';
  return title.includes('成员') || title.toLowerCase().includes('member');
};

const displayList = computed(() =>
  memberFocus.value ? dataList.value.filter(isMemberChangeRow) : dataList.value
);
const RECENT_DEPT_KEY = 'rpm_change_recent_depts';
const RECENT_DEPT_LIMIT = 5;
const projectOptions = ref<{ label: string; value: string | number }[]>([]);
const deptOptions = ref<DeptTreeVO[]>([]);
const membershipDeptOptions = ref<DeptVO[]>([]);
const userStore = useUserStore();
const leaderOptions = ref<UserVO[]>([]);
const recentDeptItems = ref<Array<{ id: string; label: string }>>([]);
const dataList = ref<ProjectChangeRequestVO[]>([]);
const loading = ref(false);
const total = ref(0);
const submitLoading = ref(false);
const approveLoading = ref(false);
const submitRef = ref<ElFormInstance>();
const leaderUserSelectRef = ref<InstanceType<typeof UserSelect>>();
const PROJECT_OPTION_PAGE_SIZE = 200;
const PROJECT_OPTION_MAX_PAGES = 50;

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  projectId: undefined as string | number | undefined
});

const submitDialog = reactive({ visible: false });
const approveDialog = reactive({ visible: false });
const detailDialog = reactive({ visible: false });
const detailRow = ref<ProjectChangeRequestVO>();
const selectedLeaderName = ref('');
const detailDiffRows = computed(() => {
  const fromServer = (detailRow.value?.snapshotDiffs || []).map((item) => ({
    field: resolveDiffFieldLabel(item.fieldKey || ''),
    before: item.beforeValue || t('rpmWorkflowHandle.empty'),
    after: item.afterValue || t('rpmWorkflowHandle.empty')
  }));
  if (fromServer.length) {
    return fromServer;
  }
  return buildDiffRows(detailRow.value?.beforeSnapshot, detailRow.value?.afterSnapshot);
});

const submitMemberList = ref<ProjectMemberRow[]>([]);
const currentPlanEndDate = ref<string | undefined>();
const currentUndertakingDeptId = ref<string | number | undefined>();

type ChangeScopeKey = 'leader' | 'dept' | 'planEnd' | 'progress' | 'members';
const changeScopes = ref<ChangeScopeKey[]>([]);

const submitForm = reactive<ProjectChangeRequestForm>({
  projectId: undefined,
  changeContent: undefined,
  targetLeaderUserId: undefined,
  targetUndertakingDeptId: undefined,
  targetPlanEndDate: undefined,
  targetTotalBudgetAmount: undefined,
  targetProgressPlan: undefined,
  isOverdueExtension: false,
  overdueReason: undefined
});

const showOverdueFields = computed(() => {
  if (!currentPlanEndDate.value || !submitForm.targetPlanEndDate) {
    return false;
  }
  const original = new Date(currentPlanEndDate.value);
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  return original < today && submitForm.targetPlanEndDate !== currentPlanEndDate.value;
});

const submitRules = computed(() => ({
  projectId: [
    {
      validator: (_r: unknown, _v: unknown, cb: (e?: Error) => void) => {
        if (!queryParams.projectId && (submitForm.projectId === undefined || submitForm.projectId === null || submitForm.projectId === '')) {
          cb(new Error(t('rpmCommon.validationProjectRequired')));
          return;
        }
        cb();
      },
      trigger: 'change'
    }
  ],
  changeContent: [{ required: true, message: t('rpmStatusRequest.validationApplyReason'), trigger: 'blur' }]
}));

const approveForm = reactive({
  changeId: undefined as string | number | undefined,
  approved: true,
  approveRemark: undefined
});

const loadProjectOptions = async () => {
  const options: { label: string; value: string | number }[] = [];
  for (let pageNum = 1; pageNum <= PROJECT_OPTION_MAX_PAGES; pageNum++) {
    const res = await listProject({
      pageNum,
      pageSize: PROJECT_OPTION_PAGE_SIZE,
      applyStatusEq: '2',
      projectStatusIn: RPM_PROJECT_STATUS_ACTIVE_NON_TERMINAL
    } as ProjectQuery);
    const rows = res.rows || [];
    options.push(
      ...rows.map((p: ProjectVO) => ({
        label: (p.projectNo ? p.projectNo + ' ' : '') + (p.projectName || ''),
        value: p.projectId as string | number
      }))
    );
    if (rows.length < PROJECT_OPTION_PAGE_SIZE) {
      break;
    }
  }
  projectOptions.value = options;
};

const loadDeptTree = async () => {
  const res = await deptTreeSelect();
  deptOptions.value = res.data || [];
  syncRecentDeptItems();
};

const loadMembershipDepts = async () => {
  try {
    await userStore.getInfo();
  } catch {
    /* ignore */
  }
  const ids = userStore.deptIds?.length
    ? userStore.deptIds
    : userStore.deptId != null && userStore.deptId !== ''
      ? [userStore.deptId]
      : [];
  if (!ids.length) {
    membershipDeptOptions.value = [];
    return;
  }
  const res = await deptOptionSelect(ids);
  membershipDeptOptions.value = res.data || [];
};

const loadLeaders = async (deptId?: string | number) => {
  leaderOptions.value = [];
  if (!deptId) return;
  const res = await listUserByDeptId(deptId);
  leaderOptions.value = res.data || [];
};

const getList = async () => {
  loading.value = true;
  try {
    const params: Record<string, unknown> = {
      pageNum: queryParams.pageNum,
      pageSize: queryParams.pageSize,
      changeKind: 'FIELD_CHANGE'
    };
    if (queryParams.projectId != null && queryParams.projectId !== '') {
      params.projectId = queryParams.projectId;
    }
    const res = await listProjectChangeRequest(params);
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

const goProjectManage = () => {
  router.push({ path: '/rpm/execution/projectManage' });
};

const goProcessTrace = () => {
  const query: Record<string, string> = {};
  const pid = queryParams.projectId;
  if (pid !== undefined && pid !== null && pid !== '') {
    query.projectId = String(pid);
  }
  router.push({ path: '/rpm/execution/processTrace', query });
};

const openSubmit = async () => {
  submitForm.projectId = queryParams.projectId ?? undefined;
  submitForm.changeContent = undefined;
  submitForm.targetLeaderUserId = undefined;
  submitForm.targetUndertakingDeptId = undefined;
  submitForm.targetPlanEndDate = undefined;
  submitForm.targetTotalBudgetAmount = undefined;
  submitForm.targetProgressPlan = undefined;
  submitForm.isOverdueExtension = false;
  submitForm.overdueReason = undefined;
  changeScopes.value = memberFocus.value ? ['members'] : [];
  submitMemberList.value = [];
  currentPlanEndDate.value = undefined;
  currentUndertakingDeptId.value = undefined;
  leaderOptions.value = [];
  selectedLeaderName.value = '';
  const pid = queryParams.projectId ?? submitForm.projectId;
  if (pid != null && pid !== '') {
    try {
      const res = await getProject(pid);
      const p = res.data;
      currentPlanEndDate.value = p?.planEndDate ? String(p.planEndDate).slice(0, 10) : undefined;
      currentUndertakingDeptId.value = p?.undertakingDeptId;
      submitMemberList.value = (p?.memberList || []).map((m) => ({ ...m }));
    } catch {
      /* ignore preload */
    }
  }
  submitDialog.visible = true;
  nextTick(() => submitRef.value?.resetFields());
};

const handleTargetDeptChange = (deptId?: string | number) => {
  const targetDeptId = deptId ?? submitForm.targetUndertakingDeptId;
  submitForm.targetLeaderUserId = undefined;
  selectedLeaderName.value = '';
  recordRecentDept(targetDeptId);
  void loadLeaders(targetDeptId);
};

const pickRecentDept = (dept: { id: string; label: string }) => {
  submitForm.targetUndertakingDeptId = dept.id;
  handleTargetDeptChange(dept.id);
};

const openLeaderUserSelect = () => {
  leaderUserSelectRef.value?.open();
};

const handleLeaderPicked = (users: UserVO[]) => {
  const picked = users?.[0];
  if (!picked) return;
  submitForm.targetLeaderUserId = picked.userId;
  selectedLeaderName.value = picked.nickName;
  if (!leaderOptions.value.some((u) => String(u.userId) === String(picked.userId))) {
    leaderOptions.value.push(picked);
  }
};

const handleLeaderChange = (val?: string | number) => {
  if (!val) {
    selectedLeaderName.value = '';
    return;
  }
  const found = leaderOptions.value.find((u) => String(u.userId) === String(val));
  selectedLeaderName.value = found?.nickName || '';
};

const doSubmit = () => {
  submitRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    const pid = queryParams.projectId ?? submitForm.projectId;
    if (pid === undefined || pid === null || pid === '') {
      proxy?.$modal.msgWarning(t('rpmCommon.validationProjectRequired'));
      return;
    }
    const scopes: ChangeScopeKey[] = memberFocus.value ? ['members'] : changeScopes.value;
    if (!scopes.length) {
      proxy?.$modal.msgWarning(t('rpmChangeRequest.validationScopeRequired'));
      return;
    }
    if (scopes.includes('members')) {
      const rowsWithContent = submitMemberList.value.filter(
        (m) =>
          String(m.name || '').trim() ||
          m.gender ||
          m.age ||
          m.education ||
          m.major ||
          m.title ||
          m.position ||
          m.projectRole
      );
      if (rowsWithContent.some((m) => !String(m.name || '').trim())) {
        proxy?.$modal.msgWarning(t('rpmChangeRequest.validationMemberNameRequired'));
        return;
      }
    }
    submitLoading.value = true;
    try {
      submitForm.projectId = pid;
      submitForm.targetLeaderUserId = scopes.includes('leader') ? submitForm.targetLeaderUserId : undefined;
      submitForm.targetUndertakingDeptId = scopes.includes('dept') ? submitForm.targetUndertakingDeptId : undefined;
      submitForm.targetPlanEndDate = scopes.includes('planEnd') ? submitForm.targetPlanEndDate : undefined;
      if (!scopes.includes('planEnd')) {
        submitForm.isOverdueExtension = false;
        submitForm.overdueReason = undefined;
      }
      submitForm.targetProgressPlan = scopes.includes('progress') ? submitForm.targetProgressPlan : undefined;
      if (scopes.includes('members')) {
        submitForm.targetMemberList = submitMemberList.value.filter((m) => String(m.name || '').trim());
      } else {
        submitForm.targetMemberList = undefined;
      }
      await submitProjectChangeRequest(submitForm);
      proxy?.$modal.msgSuccess(t('rpmStatusRequest.submitSuccess'));
      submitDialog.visible = false;
      await getList();
    } finally {
      submitLoading.value = false;
    }
  });
};

const openApprove = (row: ProjectChangeRequestVO) => {
  approveForm.changeId = row.changeId!;
  approveForm.approved = true;
  approveForm.approveRemark = undefined;
  approveDialog.visible = true;
};

const doApprove = async () => {
  if (!approveForm.changeId) return;
  approveLoading.value = true;
  try {
    await approveProjectChangeRequest({
      changeId: approveForm.changeId as string | number,
      approved: approveForm.approved,
      approveRemark: approveForm.approveRemark
    });
    proxy?.$modal.msgSuccess(t('rpmStatusRequest.approveSuccess'));
    approveDialog.visible = false;
    await getList();
  } finally {
    approveLoading.value = false;
  }
};

const openDetail = async (row: ProjectChangeRequestVO) => {
  const res = await getProjectChangeRequest(row.changeId!);
  detailRow.value = res.data;
  detailDialog.visible = true;
};

const changedFieldSummary = (row: ProjectChangeRequestVO) => {
  const items = (row.snapshotDiffs || []).map((item) => resolveDiffFieldLabel(item.fieldKey || '')).filter(Boolean);
  return items.length ? items.join(' / ') : t('rpmWorkflowHandle.empty');
};

function resolveDiffFieldLabel(fieldKey: string): string {
  const maybeTranslated = t(`rpmWorkflowHandle.diffFields.${fieldKey}`);
  return maybeTranslated === `rpmWorkflowHandle.diffFields.${fieldKey}` ? fieldKey : maybeTranslated;
}

function buildDiffRows(beforeRaw?: string, afterRaw?: string): Array<{ field: string; before: string; after: string }> {
  const beforeObj = parseJsonObject(beforeRaw);
  const afterObj = parseJsonObject(afterRaw);
  if (!beforeObj && !afterObj) {
    return [];
  }
  const beforeMap = flattenForDiff(beforeObj || {}, '');
  const afterMap = flattenForDiff(afterObj || {}, '');
  const allKeys = Array.from(new Set([...Object.keys(beforeMap), ...Object.keys(afterMap)])).sort();
  return allKeys
    .filter((k) => (beforeMap[k] ?? '') !== (afterMap[k] ?? ''))
    .map((k) => ({
      field: k,
      before: beforeMap[k] ?? t('rpmWorkflowHandle.empty'),
      after: afterMap[k] ?? t('rpmWorkflowHandle.empty')
    }));
}

function parseJsonObject(raw?: string): Record<string, unknown> | null {
  const txt = raw?.trim();
  if (!txt) return null;
  try {
    const parsed = JSON.parse(txt);
    return parsed && typeof parsed === 'object' ? (parsed as Record<string, unknown>) : null;
  } catch {
    return null;
  }
}

function flattenForDiff(input: unknown, prefix: string): Record<string, string> {
  const out: Record<string, string> = {};
  if (input === null || input === undefined) {
    if (prefix) out[prefix] = '';
    return out;
  }
  if (Array.isArray(input)) {
    out[prefix] = JSON.stringify(input);
    return out;
  }
  if (typeof input !== 'object') {
    out[prefix] = String(input);
    return out;
  }
  const obj = input as Record<string, unknown>;
  const keys = Object.keys(obj);
  if (!keys.length && prefix) {
    out[prefix] = '{}';
    return out;
  }
  for (const key of keys) {
    const next = prefix ? `${prefix}.${key}` : key;
    const value = obj[key];
    if (value !== null && typeof value === 'object' && !Array.isArray(value)) {
      Object.assign(out, flattenForDiff(value, next));
    } else if (Array.isArray(value)) {
      out[next] = JSON.stringify(value);
    } else if (value === null || value === undefined) {
      out[next] = '';
    } else {
      out[next] = String(value);
    }
  }
  return out;
}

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
  await Promise.all([loadProjectOptions(), loadDeptTree(), loadMembershipDepts()]);
  applyProjectIdFromRoute();
  await getList();
  if (memberFocus.value && route.query.autoSubmit === '1') {
    openSubmit();
  }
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

function getDeptIdLabelMap(nodes: DeptTreeVO[], map: Map<string, string> = new Map<string, string>()): Map<string, string> {
  for (const node of nodes || []) {
    if (node.id != null) {
      map.set(String(node.id), node.label || String(node.id));
    }
    if (node.children?.length) {
      getDeptIdLabelMap(node.children, map);
    }
  }
  return map;
}

function normalizeDeptId(id?: string | number): string {
  if (id === undefined || id === null || id === '') return '';
  return String(id);
}

function readRecentDeptIds(): string[] {
  if (typeof window === 'undefined') return [];
  try {
    const raw = localStorage.getItem(RECENT_DEPT_KEY);
    const parsed = raw ? (JSON.parse(raw) as string[]) : [];
    return Array.isArray(parsed) ? parsed.map((v) => String(v)).filter(Boolean) : [];
  } catch {
    return [];
  }
}

function saveRecentDeptIds(ids: string[]) {
  if (typeof window === 'undefined') return;
  localStorage.setItem(RECENT_DEPT_KEY, JSON.stringify(ids.slice(0, RECENT_DEPT_LIMIT)));
}

function recordRecentDept(deptId?: string | number) {
  const id = normalizeDeptId(deptId);
  if (!id) return;
  const merged = [id, ...readRecentDeptIds().filter((x) => x !== id)];
  saveRecentDeptIds(merged);
  syncRecentDeptItems();
}

function syncRecentDeptItems() {
  const deptMap = getDeptIdLabelMap(deptOptions.value || []);
  recentDeptItems.value = readRecentDeptIds()
    .filter((id) => deptMap.has(id))
    .slice(0, RECENT_DEPT_LIMIT)
    .map((id) => ({ id, label: deptMap.get(id)! }));
}
</script>

<style scoped>
.snapshot-pre {
  margin: 0;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
