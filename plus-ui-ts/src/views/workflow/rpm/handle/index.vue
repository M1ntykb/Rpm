<template>
  <div class="p-2">
    <el-card shadow="never">
      <el-alert v-if="taskBanner" class="mb-3" type="info" show-icon :closable="false" :title="taskBanner.title">
        <template #default>
          <span class="task-banner-desc">{{ taskBanner.desc }}</span>
        </template>
      </el-alert>
      <approvalButton
        @submitForm="() => {}"
        @approvalVerifyOpen="approvalVerifyOpen"
        @handleApprovalRecord="handleApprovalRecord"
        :button-loading="buttonLoading"
        :id="workflowBizId"
        :status="approvalUiStatus"
        :page-type="pageTypeStr"
        :mode="false"
      />
    </el-card>
    <el-card shadow="never" class="mt-2 rpm-flow-card" v-loading="pageLoading">
      <el-empty v-if="loadError" :description="loadError" />
      <template v-else-if="projectDetail">
        <el-descriptions :title="cardTitle" :column="2" border>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.flowCode')">{{ resolvedFlowCode || dash }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.businessId')">{{ workflowBizId || dash }}</el-descriptions-item>
          <template v-if="statusRequestSummary">
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.statusFrom')">
              <dict-tag :options="rpm_project_status" :value="statusRequestSummary.fromProjectStatus" />
            </el-descriptions-item>
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.statusTo')">
              <dict-tag :options="rpm_project_status" :value="statusRequestSummary.toProjectStatus" />
            </el-descriptions-item>
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.applyReason')" :span="2">{{
              statusRequestSummary.applyReason || dash
            }}</el-descriptions-item>
          </template>
          <template v-if="changeRequestSummary">
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.changeTitle')" :span="2">{{
              changeRequestSummary.changeTitle || dash
            }}</el-descriptions-item>
            <el-descriptions-item :label="t('rpmWorkflowHandle.labels.changeContent')" :span="2">{{
              changeRequestSummary.changeContent || dash
            }}</el-descriptions-item>
          </template>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.projectNo')">{{ projectDetail.projectNo || dash }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.projectName')">{{ projectDetail.projectName || dash }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.applyStatus')">
            <dict-tag :options="rpm_apply_status" :value="projectDetail.applyStatus" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.lifecycle')">
            <dict-tag :options="rpm_project_status" :value="projectDetail.projectStatus" />
          </el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.leader')">{{ projectDetail.leaderNickName || dash }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.undertakingDept')">{{
            projectDetail.undertakingDeptName || dash
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.totalBudgetYuan')">{{
            projectDetail.totalBudgetAmount ?? dash
          }}</el-descriptions-item>
          <el-descriptions-item :label="t('rpmWorkflowHandle.labels.appliedBudgetYuan')">{{
            projectDetail.appliedBudgetAmount ?? dash
          }}</el-descriptions-item>
        </el-descriptions>

        <template v-if="resolvedFlowCode === FLOW_PROJECT_APPROVAL && showProjectExtraCollapse">
          <el-divider content-position="left">{{ t('rpmWorkflowHandle.sections.projectExtra') }}</el-divider>
          <el-collapse>
            <el-collapse-item :title="t('rpmWorkflowHandle.sections.projectExtraCollapse')" name="projExtra">
              <el-descriptions :column="1" border size="small">
                <el-descriptions-item :label="t('rpmWorkflowHandle.formLabels.researchSummary')">{{
                  projectDetail.researchSummary || dash
                }}</el-descriptions-item>
                <el-descriptions-item :label="t('rpmWorkflowHandle.formLabels.backgroundNecessity')">{{
                  projectDetail.backgroundNecessity || dash
                }}</el-descriptions-item>
                <el-descriptions-item :label="t('rpmWorkflowHandle.formLabels.expectedTarget')">{{
                  projectDetail.expectedTarget || dash
                }}</el-descriptions-item>
              </el-descriptions>
            </el-collapse-item>
          </el-collapse>
        </template>

        <template v-if="statusRequestAttachments.length > 0">
          <el-divider content-position="left">{{ t('rpmWorkflowHandle.sections.statusAttachments') }}</el-divider>
          <div class="oss-link-row">
            <el-link
              v-for="f in statusRequestAttachments"
              :key="String(f.ossId)"
              type="primary"
              class="mr-3 mb-1"
              @click="proxy?.$download.oss(f.ossId)"
            >
              {{ f.originalName || f.fileName || f.ossId }}
            </el-link>
          </div>
        </template>

        <template v-if="changeSnapshotBefore || changeSnapshotAfter">
          <el-divider content-position="left">{{ t('rpmWorkflowHandle.sections.changeSnapshots') }}</el-divider>
          <el-collapse>
            <el-collapse-item v-if="changeSnapshotBefore" :title="t('rpmWorkflowHandle.sections.snapshotBefore')" name="before">
              <pre class="snapshot-pre">{{ changeSnapshotBefore }}</pre>
            </el-collapse-item>
            <el-collapse-item v-if="changeSnapshotAfter" :title="t('rpmWorkflowHandle.sections.snapshotAfter')" name="after">
              <pre class="snapshot-pre">{{ changeSnapshotAfter }}</pre>
            </el-collapse-item>
          </el-collapse>
        </template>
      </template>
    </el-card>
    <submitVerify ref="submitVerifyRef" :task-variables="taskVariables" @submit-callback="submitCallback" />
    <approvalRecord ref="approvalRecordRef" />
  </div>
</template>

<script setup lang="ts" name="RpmWorkflowHandle">
import { useI18n } from 'vue-i18n';
import { useRoute } from 'vue-router';
import { getProject } from '@/api/rpm/project';
import type { ProjectVO } from '@/api/rpm/project/types';
import { getProjectChangeRequest } from '@/api/rpm/project/changeRequest';
import type { ProjectChangeRequestVO } from '@/api/rpm/project/changeRequest';
import { getStatusRequest } from '@/api/rpm/project/statusRequest';
import type { StatusRequestVO } from '@/api/rpm/project/statusRequest';
import { listByIds } from '@/api/system/oss';
import type { OssVO } from '@/api/system/oss/types';
import { getTask } from '@/api/workflow/task';
import type { FlowTaskVO } from '@/api/workflow/task/types';
import SubmitVerify from '@/components/Process/submitVerify.vue';
import ApprovalRecord from '@/components/Process/approvalRecord.vue';
import ApprovalButton from '@/components/Process/approvalButton.vue';

const FLOW_PROJECT_APPROVAL = 'rpm_project_approval';
const FLOW_STATUS_REQUEST = 'rpm_project_status_request';
const FLOW_PROJECT_CHANGE = 'rpm_project_change';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const { t, locale } = useI18n();
const { rpm_apply_status, rpm_project_status } = toRefs<any>(proxy?.useDict('rpm_apply_status', 'rpm_project_status'));

const dash = computed(() => t('rpmWorkflowHandle.empty'));

const buttonLoading = ref(false);
const pageLoading = ref(true);
const loadError = ref('');
const workflowBizId = ref('');
const resolvedFlowCode = ref('');
const pageTypeStr = ref('');
const projectDetail = ref<ProjectVO | null>(null);
const statusRequestSummary = ref<StatusRequestVO | null>(null);
const changeRequestSummary = ref<ProjectChangeRequestVO | null>(null);
const taskVariables = ref<Record<string, unknown>>({});
const taskBanner = ref<{ title: string; desc: string } | null>(null);
const statusRequestAttachments = ref<OssVO[]>([]);

const submitVerifyRef = ref<InstanceType<typeof SubmitVerify>>();
const approvalRecordRef = ref<InstanceType<typeof ApprovalRecord>>();

/** 与 approvalButton 约定：待办审批显示「审批」；查看显示「流程进度」 */
const approvalUiStatus = computed(() => {
  if (pageTypeStr.value === 'approval') {
    return 'waiting';
  }
  if (pageTypeStr.value === 'view' || pageTypeStr.value === 'update') {
    return 'finish';
  }
  return '';
});

const cardTitle = computed(() => {
  locale.value;
  if (resolvedFlowCode.value === FLOW_PROJECT_APPROVAL) {
    return t('rpmWorkflowHandle.titles.projectApproval');
  }
  if (resolvedFlowCode.value === FLOW_STATUS_REQUEST) {
    return t('rpmWorkflowHandle.titles.statusRequest');
  }
  if (resolvedFlowCode.value === FLOW_PROJECT_CHANGE) {
    return t('rpmWorkflowHandle.titles.projectChange');
  }
  return t('rpmWorkflowHandle.titles.generic');
});

const showProjectExtraCollapse = computed(() => {
  const p = projectDetail.value;
  if (!p) {
    return false;
  }
  return !!(p.researchSummary || p.backgroundNecessity || p.expectedTarget);
});

const changeSnapshotBefore = computed(() => formatMaybeJson(changeRequestSummary.value?.beforeSnapshot));
const changeSnapshotAfter = computed(() => formatMaybeJson(changeRequestSummary.value?.afterSnapshot));

function formatMaybeJson(raw?: string): string {
  const txt = raw?.trim();
  if (!txt) {
    return '';
  }
  try {
    return JSON.stringify(JSON.parse(txt), null, 2);
  } catch {
    return txt;
  }
}

async function loadTaskBanner(taskId?: string) {
  taskBanner.value = null;
  if (!taskId) {
    return;
  }
  try {
    const res = await getTask(String(taskId));
    const d = res.data as FlowTaskVO;
    const parts = [
      d.businessTitle && `${t('rpmWorkflowHandle.taskBanner.titlePrefix')}${d.businessTitle}`,
      d.businessCode && `${t('rpmWorkflowHandle.taskBanner.codePrefix')}${d.businessCode}`
    ].filter(Boolean) as string[];
    taskBanner.value = {
      title: `${d.flowName || t('rpmWorkflowHandle.taskBanner.flowFallback')} · ${d.nodeName || t('rpmWorkflowHandle.taskBanner.nodeFallback')}`,
      desc: parts.length ? parts.join('\u3000') : t('rpmWorkflowHandle.empty')
    };
  } catch {
    taskBanner.value = null;
  }
}

const resolveFlowCode = async (taskId: string | undefined, qFlow: string | undefined): Promise<string> => {
  if (qFlow) {
    return String(qFlow);
  }
  if (taskId) {
    try {
      const res = await getTask(String(taskId));
      return (res.data as { flowCode?: string })?.flowCode || '';
    } catch {
      return '';
    }
  }
  return '';
};

const loadPage = async () => {
  pageLoading.value = true;
  loadError.value = '';
  projectDetail.value = null;
  statusRequestSummary.value = null;
  changeRequestSummary.value = null;

  const q = proxy.$route.query as Record<string, string>;
  pageTypeStr.value = q.type || '';
  workflowBizId.value = q.id != null && q.id !== '' ? String(q.id) : '';
  statusRequestAttachments.value = [];
  void loadTaskBanner(q.taskId);

  if (!workflowBizId.value) {
    loadError.value = t('rpmWorkflowHandle.errors.missingBusinessId');
    pageLoading.value = false;
    return;
  }

  const fc = await resolveFlowCode(q.taskId, q.flowCode);
  resolvedFlowCode.value = fc;

  if (!fc) {
    loadError.value = t('rpmWorkflowHandle.errors.cannotResolveFlow');
    pageLoading.value = false;
    return;
  }

  try {
    if (fc === FLOW_PROJECT_APPROVAL) {
      const res = await getProject(workflowBizId.value);
      projectDetail.value = res.data;
    } else if (fc === FLOW_STATUS_REQUEST) {
      const sr = await getStatusRequest(workflowBizId.value);
      statusRequestSummary.value = sr.data;
      const ids = sr.data?.attachmentOssIds?.replace(/\s+/g, '').trim();
      if (ids) {
        try {
          const att = await listByIds(ids);
          statusRequestAttachments.value = att.data || [];
        } catch {
          statusRequestAttachments.value = [];
        }
      }
      const pid = sr.data?.projectId;
      if (!pid) {
        loadError.value = t('rpmWorkflowHandle.errors.statusRequestNoProject');
      } else {
        const pr = await getProject(pid);
        projectDetail.value = pr.data;
      }
    } else if (fc === FLOW_PROJECT_CHANGE) {
      const cr = await getProjectChangeRequest(workflowBizId.value);
      changeRequestSummary.value = cr.data;
      const pid = cr.data?.projectId;
      if (!pid) {
        loadError.value = t('rpmWorkflowHandle.errors.changeNoProject');
      } else {
        const pr = await getProject(pid);
        projectDetail.value = pr.data;
      }
    } else {
      loadError.value = t('rpmWorkflowHandle.errors.unsupportedFlow', { code: fc });
    }
  } catch (e: unknown) {
    loadError.value = (e as Error)?.message?.trim() || t('rpmWorkflowHandle.errors.loadFailed');
  } finally {
    pageLoading.value = false;
  }
};

const handleApprovalRecord = () => {
  approvalRecordRef.value?.init(workflowBizId.value);
};

const approvalVerifyOpen = () => {
  const taskId = (proxy.$route.query.taskId as string) || '';
  if (!taskId) {
    proxy?.$modal.msgError(t('rpmWorkflowHandle.errors.missingTaskId'));
    return;
  }
  submitVerifyRef.value?.openDialog(taskId);
};

const submitCallback = async () => {
  await proxy?.$tab.closePage(proxy.$route);
  proxy?.$router.go(-1);
};

watch(
  () => [route.query.id, route.query.taskId, route.query.type, route.query.flowCode].join('|'),
  () => {
    void loadPage();
  },
  { immediate: true }
);

watch(locale, () => {
  void loadPage();
});
</script>

<style scoped>
.rpm-flow-card {
  max-height: 78vh;
  overflow-y: auto;
}
.task-banner-desc {
  font-size: 13px;
  color: var(--el-text-color-regular);
}
.snapshot-pre {
  margin: 0;
  max-height: 42vh;
  overflow: auto;
  padding: 10px;
  font-size: 12px;
  line-height: 1.45;
  background: var(--el-fill-color-light);
  border-radius: 4px;
  white-space: pre-wrap;
  word-break: break-word;
}
.oss-link-row {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 0;
}
</style>
